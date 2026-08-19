package mod.cdv.tnpc.entity.goal;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

public class SeekShelterFromTargetGoal<T extends PathfinderMob> extends Goal {
    int maxDistance;
    final Predicate<T> hidePredicate;
    T mob;

    public SeekShelterFromTargetGoal(T mob, int maxDistance, Predicate<T> hidePredicate) {
        this.maxDistance = maxDistance;
        this.hidePredicate = hidePredicate;
        this.mob = mob;

        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() != null && hidePredicate.test(this.mob);
    }

    @Override
    public void tick() {
        if(this.mob.getNavigation().isInProgress()) return;

        LivingEntity target = mob.getTarget();
        Level level = mob.level();
        @Nullable Vec3 randPos = LandRandomPos.getPosAway(this.mob, this.maxDistance, 7, target.getPosition(1f));
        if(randPos != null) {
            BlockPos random = BlockPos.containing(randPos);
            BlockHitResult hit = level.clip(new ClipContext(target.getEyePosition(), random.above(3).getBottomCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if(hit.getType() == HitResult.Type.MISS) {
                this.mob.getNavigation().moveTo(randPos.x, randPos.y, randPos.z, 1.2f);
                System.out.println("Found: " + randPos);
            }
        }
    }

    private static boolean isValidSpace(Level level, BlockPos pos) {
        BlockState floor = level.getBlockState(pos.below());
        BlockState body = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());

        return floor.isCollisionShapeFullBlock(level, pos.below()) && body.isAir() && head.isAir();
    }
}
