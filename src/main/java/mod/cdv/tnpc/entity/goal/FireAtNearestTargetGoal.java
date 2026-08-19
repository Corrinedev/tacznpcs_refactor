package mod.cdv.tnpc.entity.goal;

import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.item.ModernKineticGunItem;
import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.network.chat.Component;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class FireAtNearestTargetGoal<T extends AutoGunOperator> extends Goal {
    public static final UniformInt PATHFINDING_DELAY_RANGE = TimeUtil.rangeOfSeconds(1, 2);
    private final T mob;
    public GunState gunState;
    public ShootResult lastResult = ShootResult.NOT_GUN;
    public final double speedModifier;
    public final float attackRadiusSqr;
    public int seeTime;
    public int attackDelay;
    public int attackBurst;
    public int updatePathDelay;
    public Path panicPath;
    private boolean strafingBackwards;
    private boolean strafingClockwise;
    private int strafingTime;

    public FireAtNearestTargetGoal(T p_25814_, double p_25815_, float p_25816_) {
        this.gunState = GunState.EMPTY;
        this.mob = p_25814_;
        this.speedModifier = p_25815_;
        this.attackRadiusSqr = p_25816_ * p_25816_;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean canUse() {
        return this.isValidTarget() && this.isHoldingGun();
    }

    public boolean isHoldingGun() {
        return this.mob.isHolding((is) -> is.getItem() instanceof ModernKineticGunItem);
    }

    public boolean canContinueToUse() {
        return this.isValidTarget() && (this.canUse() || !this.mob.getNavigation().isDone()) && this.isHoldingGun();
    }

    private boolean isValidTarget() {
        return this.mob.getTarget() != null && this.mob.getTarget().isAlive();
    }

    public void stop() {
        super.stop();
        this.mob.setAggressive(false);
        this.mob.setTarget(null);
        this.seeTime = 0;
        this.mob.aim(false);
    }

    public boolean requiresUpdateEveryTick() {
        return true;
    }

    public void tick() {
        LivingEntity livingentity = this.mob.getTarget();
        if (livingentity != null) {
            this.panicPath = null;
            boolean flag = this.mob.getSensing().hasLineOfSight(livingentity);
            boolean flag1 = this.seeTime > 0;
            if (flag != flag1) {
                this.seeTime = 0;
            }

            if (flag) {
                ++this.seeTime;
            } else {
                --this.seeTime;
            }
            strafingTime++;
            if (this.strafingTime >= 80) {
                if ((double)this.mob.getRandom().nextFloat() < 0.3) {
                    this.strafingClockwise = !this.strafingClockwise;
                }

                if ((double)this.mob.getRandom().nextFloat() < 0.3) {
                    this.strafingBackwards = !this.strafingBackwards;
                }

                this.strafingTime = 0;
            }

            double d0 = this.mob.distanceToSqr(livingentity);
            if (d0 > (double)(this.attackRadiusSqr * 0.75F)) {
                this.strafingBackwards = false;
            } else if (d0 < (double)(this.attackRadiusSqr * 0.25F)) {
                this.strafingBackwards = true;
                //this.mob.getMoveControl().strafe((float) (-2f / d0), this.strafingClockwise ? 0.2f : -0.2f);
            }

            boolean flag2 = (d0 > (double)this.attackRadiusSqr || this.seeTime < 5) && this.attackDelay <= 0;
            if (flag2) {
                --this.updatePathDelay;
                if (this.updatePathDelay <= 0) {
                    this.mob.getNavigation().moveTo(livingentity, this.canRun() ? this.speedModifier : this.speedModifier * (double)0.8F);
                    this.updatePathDelay = PATHFINDING_DELAY_RANGE.sample(this.mob.getRandom());
                }
            } else {
                this.updatePathDelay = 0;
                this.mob.getNavigation().stop();
            }

            if(d0 <= 3 && this.mob.hasMelee()) {
                return;
            }

            this.mob.getLookControl().setLookAt(livingentity, 30.0F, 30.0F);
            if (this.gunState == GunState.EMPTY) {
                this.mob.reload();
                this.gunState = GunState.RELOADING;
            } else if (this.gunState == GunState.RELOADING) {
                if(this.mob.getDataHolder().reloadStateType == ReloadState.StateType.TACTICAL_RELOAD_FINISHING || this.mob.getDataHolder().reloadStateType == ReloadState.StateType.EMPTY_RELOAD_FINISHING || this.mob.getDataHolder().reloadStateType == ReloadState.StateType.NOT_RELOADING) {
                    this.gunState = GunState.LOADED;
                    attackDelay();
                }
            } else if (this.gunState == GunState.LOADED) {
                this.attackDelay--;
                if (this.attackDelay <= 0) {
                    this.gunState = GunState.READY_TO_ATTACK;
                    this.attackBurst = this.mob.getStateBurst();
                    this.mob.aim(this.mob.distanceToSqr(this.mob.getTarget()) > 10f);
                }
            } else if (this.gunState == GunState.READY_TO_ATTACK && flag) {
                lastResult = this.mob.shoot(()-> mob.getViewXRot(1f), ()-> mob.getViewYRot(1f));
                if(lastResult == ShootResult.NOT_DRAW) {
                    this.mob.draw(mob::getMainHandItem);
                    return;
                }
                if(lastResult == ShootResult.NO_AMMO) {
                    this.gunState = GunState.EMPTY;
                    return;
                }
                if(lastResult == ShootResult.NEED_BOLT) {
                    this.mob.bolt();
                    return;
                }
                if(lastResult == ShootResult.SUCCESS) {
                    this.attackBurst--;
                    if (this.attackBurst == 0) {
                        attackDelay();
                        this.gunState = GunState.LOADED;
                    }
                }
            }
        }
    }

    public void attackDelay() {
        this.attackDelay = (
                this.mob.getStateRangedCooldown() *
                        this.mob.getRandom().nextInt(6) +
                        (int) Math.min(this.mob.distanceToSqr(this.mob.getTarget()) / 12, 8)
        ) + 5;
    }

    private boolean canRun() {
        return this.gunState == GunState.EMPTY;
    }

    public enum GunState {
        EMPTY,
        RELOADING,
        LOADED,
        READY_TO_ATTACK
    }
}
