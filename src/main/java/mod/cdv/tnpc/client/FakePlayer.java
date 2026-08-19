package mod.cdv.tnpc.client;

import com.mojang.authlib.GameProfile;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class FakePlayer extends RemotePlayer implements IGunOperator {
    public final AutoGunOperator link;
    private PlayerSkin skin = null;

    public FakePlayer(ClientLevel p_252213_, GameProfile p_250471_, AutoGunOperator link) {
        super(p_252213_, p_250471_);
        this.link = link;
    }

    @Override
    public boolean isModelPartShown(PlayerModelPart p_36171_) {
        return true;
    }

    @Override
    public @NotNull PlayerSkin getSkin() {
        if(skin == null) {
            skin = new PlayerSkin(this.link.getPlayerSkin(), null, null, null, this.link.isSlim() ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, false);
        }
        return skin;
    }

    @Override
    public boolean shouldShowName() {
        return link.shouldShowName();
    }

    @Override
    public Component getDisplayName() {
        return link.getDisplayName();
    }

    @Override
    public Component getName() {
        return link.getDisplayName();
    }

    @Override
    public long getSynShootCoolDown() {
        return link.getSynShootCoolDown();
    }

    @Override
    public long getSynMeleeCoolDown() {
        return link.getSynMeleeCoolDown();
    }

    @Override
    public long getSynDrawCoolDown() {
        return link.getSynDrawCoolDown();
    }

    @Override
    public boolean getSynIsBolting() {
        return link.getSynIsBolting();
    }

    @Override
    public ReloadState getSynReloadState() {
        return link.getSynReloadState();
    }

    @Override
    public float getSynAimingProgress() {
        return link.getSynAimingProgress();
    }

    @Override
    public boolean getSynIsAiming() {
        return link.getSynIsAiming();
    }

    @Override
    public float getSynSprintTime() {
        return link.getSynSprintTime();
    }

    @Override
    public void initialData() {
    }

    @Override
    public void draw(Supplier<ItemStack> itemStackSupplier) {
    }

    @Override
    public void bolt() {
    }

    @Override
    public void reload() {

    }

    @Override
    public void cancelReload() {

    }

    @Override
    public void fireSelect() {

    }

    @Override
    public void zoom() {

    }

    @Override
    public void melee() {

    }

    @Override
    public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw) {
        return null;
    }

    @Override
    public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp) {
        return null;
    }

    @Override
    public boolean needCheckAmmo() {
        return link.needCheckAmmo();
    }

    @Override
    public boolean consumesAmmoOrNot() {
        return link.consumesAmmoOrNot();
    }

    @Override
    public boolean getProcessedSprintStatus(boolean sprint) {
        return link.getProcessedSprintStatus(sprint);
    }

    @Override
    public void aim(boolean isAim) {

    }

    @Override
    public void crawl(boolean isCrawl) {

    }

    @Override
    public void updateCacheProperty(AttachmentCacheProperty cacheProperty) {

    }

    @Override
    public @Nullable AttachmentCacheProperty getCacheProperty() {
        return link.getCacheProperty();
    }

    @Override
    public ShooterDataHolder getDataHolder() {
        return link.getDataHolder();
    }

    @Override
    public boolean nextBulletIsTracer(int tracerCountInterval) {
        return link.nextBulletIsTracer(tracerCountInterval);
    }
}
