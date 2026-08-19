package mod.cdv.tnpc.entity.goal;

import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class AlertEnemiesGoal extends TargetGoal {
    private final AutoGunOperator op;
    private final TargetingConditions attackTargeting = TargetingConditions.forCombat().range(64.0F);

    public AlertEnemiesGoal(AutoGunOperator op) {
        super(op, false, true);
        this.op = op;
    }

    public boolean canUse() {
        return true;
    }

    @Override
    public void tick() {
        if(this.op.getTemplate() == null) return;

        AABB aabb = this.op.getBoundingBox().inflate(24.0F, 8.0F, 24.0F);
        List<? extends PathfinderMob> list = this.op.level().getNearbyEntities(PathfinderMob.class, this.attackTargeting, this.op, aabb);
        for(PathfinderMob e : list) {
            if(e.getTarget() == null && e.distanceTo(this.op) < e.getAttributeValue(Attributes.FOLLOW_RANGE) && this.op.isOpposedTo(e)) {
                e.setTarget(this.op);
            }
        }
    }
}
