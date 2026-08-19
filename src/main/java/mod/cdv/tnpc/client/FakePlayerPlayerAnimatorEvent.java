package mod.cdv.tnpc.client;

import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import mod.cdv.tnpc.client.render.AutoGunOperatorRenderer;

public final class FakePlayerPlayerAnimatorEvent {
    public static void animateTick() {
        AutoGunOperatorRenderer.fakePlayerCache.entrySet().removeIf(entry -> entry.getKey().isRemoved());
        for (var set : AutoGunOperatorRenderer.fakePlayerCache.entrySet()) {
           var plr = set.getValue();
           double dx = plr.link.getX() - plr.link.xo;
           double dz = plr.link.getZ() - plr.link.zo;

           float movement =
                   (float)Math.sqrt(dx * dx + dz * dz) * 4.0F;

           movement = Math.min(movement, 1.0F);

           plr.walkAnimation.update(movement, 0.2F);
           PlayerAnimationAccess.getPlayerAnimLayer(plr).tick();
       }
    }
}
