package mod.cdv.tnpc.entity.goal;

import com.tacz.guns.item.ModernKineticGunItem;
import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class GunMeleeGoal<T extends AutoGunOperator> extends Goal {
    private final T mob;
    private final int minDistance;
    private int cooldown = 0;

    public GunMeleeGoal(T mob, int minDistance) {
        this.mob = mob;
        this.minDistance = minDistance;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.mob.getTarget() != null && this.isHoldingGun() && this.mob.distanceToSqr(this.mob.getTarget()) <= minDistance;
    }

    private boolean isHoldingGun() {
        return this.mob.isHolding((is) -> is.getItem() instanceof ModernKineticGunItem);
    }

    @Override
    public void tick() {
        this.mob.getLookControl().setLookAt(this.mob.getTarget(), 30.0F, 30.0F);
        if(this.mob.getSensing().hasLineOfSight(this.mob.getTarget())) {
            if (cooldown == 0) {
                this.mob.melee();
                this.cooldown = this.mob.getRandom().nextInt(80, 200);
            }
            cooldown--;
        }
    }
}
