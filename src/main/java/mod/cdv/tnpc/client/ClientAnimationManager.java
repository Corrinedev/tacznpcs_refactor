package mod.cdv.tnpc.client;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.compat.playeranimator.AnimationName;
import com.tacz.guns.compat.playeranimator.PlayerAnimatorCompat;
import mod.cdv.tnpc.client.render.AutoGunOperatorRenderer;
import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Pose;

import static com.tacz.guns.compat.playeranimator.animation.AnimationManager.playOnceAnimation;

public final class ClientAnimationManager {

    public static void reload(int entityId) {
        var plr = AutoGunOperatorRenderer.fakePlayerCache.get(Minecraft.getInstance().level.getEntity(entityId));
        if(plr != null) {
            TimelessAPI.getGunDisplay(plr.getMainHandItem()).ifPresent(index -> {
                if (!plr.isSwimming() && plr.getPose() == Pose.SWIMMING) {
                    playOnceAnimation(plr, index, PlayerAnimatorCompat.ONCE_UPPER_ANIMATION, AnimationName.LIE_RELOAD);
                } else {
                    playOnceAnimation(plr, index, PlayerAnimatorCompat.ONCE_UPPER_ANIMATION, AnimationName.RELOAD_UPPER);
                }
            });
        }
    }

    public static void melee(int entityId) {
        var plr = AutoGunOperatorRenderer.fakePlayerCache.get(Minecraft.getInstance().level.getEntity(entityId));
        if(plr != null) {
            TimelessAPI.getGunDisplay(plr.getMainHandItem()).ifPresent(index -> {
                int randomIndex = plr.getRandom().nextInt(3);
                String animationName = switch (randomIndex) {
                    case 0 -> AnimationName.MELEE_UPPER;
                    case 1 -> AnimationName.MELEE_2_UPPER;
                    default -> AnimationName.MELEE_3_UPPER;
                };
                playOnceAnimation(plr, index, PlayerAnimatorCompat.ONCE_UPPER_ANIMATION, animationName);
            });
        }
    }

    public static void die(int entityId) {
        var ent = Minecraft.getInstance().level.getEntity(entityId);
        if(ent instanceof AutoGunOperator au) {
            var plr = AutoGunOperatorRenderer.fakePlayerCache.get(ent);
            if(plr != null) {
            }
        }
    }
}
