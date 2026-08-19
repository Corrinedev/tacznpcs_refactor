package mod.cdv.tnpc.client.render;

import mod.cdv.tnpc.client.FakePlayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

public class FakeInternalPlayerRenderer extends PlayerRenderer {
    final AutoGunOperatorRenderer link;
    public FakeInternalPlayerRenderer(EntityRendererProvider.Context p_174557_, boolean p_174558_, AutoGunOperatorRenderer link) {
        super(p_174557_, p_174558_);
        this.link = link;
    }

    @Override
    protected boolean shouldShowName(AbstractClientPlayer p_115333_) {
        if(p_115333_ instanceof FakePlayer plr) {
            return link.shouldShowName(plr.link);
        }
        return false;
    }
}
