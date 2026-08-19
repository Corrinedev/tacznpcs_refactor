package mod.cdv.tnpc.entity.goal;

import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

public class AlertAlliesGoal extends TargetGoal {
    private final AutoGunOperator op;
    @Nullable
    private LivingEntity potentialTarget;
    private final TargetingConditions attackTargeting = TargetingConditions.forCombat().range(64.0F);

    public AlertAlliesGoal(AutoGunOperator op) {
        super(op, false, true);
        this.op = op;
        this.setFlags(EnumSet.of(Flag.TARGET));
    }

    public boolean canUse() {
        if(this.op.getTarget() != null) return false;
        if(this.op.getTemplate() == null) return false;

        AABB aabb = this.op.getBoundingBox().inflate(24.0F, 8.0F, 24.0F);
        List<? extends LivingEntity> list = this.op.level().getNearbyEntities(LivingEntity.class, this.attackTargeting, this.op, aabb).stream().filter(
                lv -> {
                    if (lv == this.op) return false;
                    return this.op.isAlliedTo(lv);
                }
        ).toList();
        for(LivingEntity livingentity : list) {
            if(livingentity.getLastHurtByMob() != null) {
                this.potentialTarget = livingentity.getLastHurtByMob();
            }
        }

        return this.potentialTarget != null && (!(this.potentialTarget instanceof Player) || !this.potentialTarget.isSpectator() && !((Player) this.potentialTarget).isCreative());
    }

    public void start() {
        this.op.setTarget(this.potentialTarget);
        super.start();
    }

    @Override
    public void stop() {

    }
}
