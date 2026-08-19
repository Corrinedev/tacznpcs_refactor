package mod.cdv.tnpc.client.render;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import mod.cdv.tnpc.client.FakePlayer;
import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;

public class AutoGunOperatorRenderer extends HumanoidMobRenderer<AutoGunOperator, AutoGunOperatorModel> {
    public static HashMap<AutoGunOperator, FakePlayer> fakePlayerCache = new HashMap<>();
    private final FakeInternalPlayerRenderer slimRenderer;
    private final FakeInternalPlayerRenderer wideRenderer;

    public AutoGunOperatorRenderer(EntityRendererProvider.Context context) {
        super(context, new AutoGunOperatorModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        wideRenderer = new FakeInternalPlayerRenderer(context, false, this);
        slimRenderer = new FakeInternalPlayerRenderer(context, true, this);
        this.addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)), new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        this.addLayer(new PlayerItemInHandLayer(this, context.getItemInHandRenderer()));
        this.addLayer(new ArrowLayer<>(context, this));
        this.addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
        this.addLayer(new ElytraLayer<>(this, context.getModelSet()));
        this.addLayer(new ParrotOnShoulderLayer(this, context.getModelSet()));
        this.addLayer(new BeeStingerLayer<>(this));
    }

    @Override
    public void render(@NotNull AutoGunOperator op, float i1, float i2, PoseStack poseStack, MultiBufferSource bufferSource, int i3) {
        var plr = fakePlayerCache.computeIfAbsent(op, e ->
                new FakePlayer(
                        Minecraft.getInstance().level,
                        new GameProfile(op.getUUID(), "npc"),
                        op
                )
        );
        plr.tickCount = op.tickCount;
        plr.setPos(
                op.getX(),
                op.getY(),
                op.getZ()
        );

        plr.xo = op.xo;
        plr.yo = op.yo;
        plr.zo = op.zo;

        plr.setDeltaMovement(op.getDeltaMovement());

        plr.setYRot(op.getYRot());
        plr.yRotO = op.yRotO;

        plr.setXRot(op.getXRot());
        plr.xRotO = op.xRotO;

        plr.yHeadRot = op.yHeadRot;
        plr.yHeadRotO = op.yHeadRotO;

        plr.yBodyRot = op.yBodyRot;
        plr.yBodyRotO = op.yBodyRotO;

        plr.setPose(op.getPose());

        plr.setSprinting(op.isSprinting());
        plr.setShiftKeyDown(op.isCrouching());

        plr.hurtTime = op.hurtTime;
        plr.deathTime = op.deathTime;

        plr.swinging = op.swinging;
        plr.swingingArm = op.swingingArm;
        plr.swingTime = op.swingTime;

        plr.setHealth(op.getHealth());
        for (EquipmentSlot value : EquipmentSlot.values()) {
            plr.setItemSlot(value, op.getItemBySlot(value));
        }

        if(plr.link.isSlim())
            slimRenderer.render(plr, i1, i2, poseStack, bufferSource, i3);
        else
            wideRenderer.render(plr, i1, i2, poseStack, bufferSource, i3);
    }

    @Override
    protected boolean shouldShowName(AutoGunOperator op) {
        return super.shouldShowName(op) && !op.getName().getString().isBlank();
    }

    @Override
    public ResourceLocation getTextureLocation(AutoGunOperator autoGunOperator) {
        return autoGunOperator.getPlayerSkin();
    }
}
