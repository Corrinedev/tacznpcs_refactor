package mod.cdv.tnpc.entity;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.GunTabType;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.entity.shooter.*;
import com.tacz.guns.entity.sync.ModSyncedEntityData;
import com.tacz.guns.item.ModernKineticGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.attachment.MeleeData;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunDefaultMeleeData;
import mod.cdv.tnpc.data.NPCTemplate;
import mod.cdv.tnpc.data.TemplateDataManager;
import mod.cdv.tnpc.entity.goal.AlertAlliesGoal;
import mod.cdv.tnpc.entity.goal.AlertEnemiesGoal;
import mod.cdv.tnpc.entity.goal.FireAtNearestTargetGoal;
import mod.cdv.tnpc.network.AnimationPacket;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

public class AutoGunOperator extends PathfinderMob implements IGunOperator {
    public static final EntityType<AutoGunOperator> NPC_TYPE =
            EntityType.Builder.of(
                    AutoGunOperator::new, MobCategory.MISC
            ).sized(0.75f, 1.85f).build("npc");
    public FireAtNearestTargetGoal<AutoGunOperator> fireAtNearestTargetGoal;
    private String templateId = "default";
    private boolean templateInitialized;
    private NPCTemplate template;
    private Set<EntityType<?>> hostileTypes;
    private int meleeCooldown;
    private static final EntityDataAccessor<CompoundTag> SYNCED_SKIN =
            SynchedEntityData.defineId(AutoGunOperator.class, EntityDataSerializers.COMPOUND_TAG);

    public AutoGunOperator(EntityType<? extends PathfinderMob> p_20966_, Level p_20967_) {
        super(p_20966_, p_20967_);
        setPathfindingMalus(PathType.WATER, 1.0f);
        setPathfindingMalus(PathType.WATER_BORDER, 1.0f);
        initialData();
        this.tacz$draw = new LivingEntityDrawGun(this.tacz$shooter, this.tacz$data);
        this.tacz$aim = new LivingEntityAim(this.tacz$shooter, this.tacz$data);
        this.tacz$crawl = new LivingEntityCrawl(this.tacz$shooter, this.tacz$data);
        this.tacz$ammoCheck = new LivingEntityAmmoCheck(this.tacz$shooter);
        this.tacz$fireSelect = new LivingEntityFireSelect(this.tacz$shooter, this.tacz$data);
        this.tacz$melee = new LivingEntityMelee(this.tacz$shooter, this.tacz$data, this.tacz$draw);
        this.tacz$shoot = new LivingEntityShoot(this.tacz$shooter, this.tacz$data, this.tacz$draw);
        this.tacz$bolt = new LivingEntityBolt(this.tacz$data, this.tacz$shooter, this.tacz$draw, this.tacz$shoot);
        this.tacz$reload = new LivingEntityReload(this.tacz$shooter, this.tacz$data, this.tacz$draw, this.tacz$shoot);
        this.tacz$speed = new LivingEntitySpeedModifier(this.tacz$shooter, this.tacz$data);
        this.tacz$sprint = new LivingEntitySprint(this.tacz$shooter, this.tacz$data);
    }

    public static AutoGunOperator create(Level level) {
        return new AutoGunOperator(NPC_TYPE, level);
    }

    public static AutoGunOperator create(Level level, String templateId) {
        CompoundTag tag = new CompoundTag();
        tag.putString("template", templateId);
        tag.putString("id", "tacznpcs:npc");
        return (AutoGunOperator) EntityType.create(tag, level).orElseThrow();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 48.0).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    @Override
    protected void registerGoals() {
        fireAtNearestTargetGoal = new FireAtNearestTargetGoal<>(this, 1.0, 8.0f);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, fireAtNearestTargetGoal);
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1f) {
            @Override
            public void start() {
                super.start();
                this.mob.setSprinting(true);
            }

            @Override
            public void stop() {
                super.stop();
                this.mob.setSprinting(false);
            }
        });
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 15.0F));
        this.targetSelector.addGoal(8, new AlertAlliesGoal(this));
        this.targetSelector.addGoal(8, new AlertEnemiesGoal(this));
        this.targetSelector.addGoal(8, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                LivingEntity lv = this.mob.getLastHurtByMob();
                if (lv == AutoGunOperator.this) return false;
                if(isAlliedTo(lv)) return false;
                return super.canUse();
            }
        });
        this.targetSelector.addGoal(3, new MeleeAttackGoal(this, 1.0f, false) {
            @Override
            public boolean canContinueToUse() {
                return super.canContinueToUse() && !fireAtNearestTargetGoal.isHoldingGun();
            }

            @Override
            protected boolean canPerformAttack(LivingEntity entity) {
                return super.canPerformAttack(entity) && !fireAtNearestTargetGoal.isHoldingGun();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true, lv -> {
            if(this.template == null) return false;
            return isOpposedTo(lv);
        }));
        this.targetSelector.addGoal(4, new AvoidWhileReloadingGoal(this, 12f, 1.25f));
    }

    public boolean isAlliedTo(LivingEntity other) {
        if(other == null) return false;
        for (var id : AutoGunOperator.this.getTemplate().aligned()) {
            if(isValidMobCategory(id)) {
                var category = MobCategory.valueOf(id.toUpperCase());
                if(other.getType().getCategory() == category) {
                    return true;
                }
            }
            var faction = TemplateDataManager.FACTIONS.getOrDefault(id, TemplateDataManager.EMPTY_ENTITY);
            if(other instanceof AutoGunOperator au) {
                if(au.getTemplate() != null && au.getTemplate().aligned().contains(id)) {
                    return true;
                }
            }
            if (faction.contains(other.getType())) {
                return true;
            }
        }
        return false;
    }

    public boolean isOpposedTo(LivingEntity other) {
        if(other == null) return false;
        if(other instanceof AutoGunOperator au) {
            if(au.template == null) return false;
            for (var str : template.opposed()) {
                if(au.template.aligned().contains(str)) {
                    return true;
                }
            }
        } else {
            for (var id : template.opposed()) {
                if(isValidMobCategory(id)) {
                    var category = MobCategory.valueOf(id.toUpperCase());
                    if(other.getType().getCategory() == category) {
                        return true;
                    }
                }
                var faction = TemplateDataManager.FACTIONS.getOrDefault(id, TemplateDataManager.EMPTY_ENTITY);
                if(faction.contains(other.getType())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isValidMobCategory(String category) {
        return switch (category.toUpperCase()) {
            case "MONSTER",
                 "CREATURE",
                 "AMBIENT",
                 "AXOLOTLS",
                 "UNDERGROUND_WATER_CREATURE",
                 "WATER_CREATURE",
                 "WATER_AMBIENT",
                 "MISC" -> true;
            default -> false;
        };
    }

    public boolean hasMelee() {
        if (!(getMainHandItem().getItem() instanceof IGun iGun)) {
            return false;
        }
        ResourceLocation gunId = iGun.getGunId(getMainHandItem());
        ResourceLocation muzzleId = iGun.getAttachmentId(getMainHandItem(), AttachmentType.MUZZLE);
        MeleeData muzzleMeleeData = getMeleeData(muzzleId);
        if (muzzleMeleeData != null) {
            return true;
        }

        ResourceLocation stockId = iGun.getAttachmentId(getMainHandItem(), AttachmentType.STOCK);
        MeleeData stockMeleeData = getMeleeData(stockId);
        if (stockMeleeData != null) {
            return true;
        }

        Optional<CommonGunIndex> index = TimelessAPI.getCommonGunIndex(gunId);
        if(index.isPresent()) {
            GunDefaultMeleeData defaultMeleeData = index.get().getGunData().getMeleeData().getDefaultMeleeData();
            return defaultMeleeData != null;
        }

        return false;
    }

    @Nullable
    private MeleeData getMeleeData(ResourceLocation attachmentId) {
        if (DefaultAssets.isEmptyAttachmentId(attachmentId)) {
            return null;
        }
        return TimelessAPI.getCommonAttachmentIndex(attachmentId).map(index -> index.getData().getMeleeData()).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        onTickServerSide();
        if(hasMelee()) {
            if(this.getTarget() != null && this.distanceToSqr(this.getTarget()) <= 4) {
                this.lookAt(this.getTarget(), 15f, 15f);
            }

            if (this.meleeCooldown > 0 && this.getTarget() != null) {
                this.getMoveControl().setWantedPosition(this.getTarget().getX(), this.getTarget().getY(), this.getTarget().getZ(), 1.2);
            }
            if (this.getMainHandItem().getItem() instanceof ModernKineticGunItem && tacz$melee.getMeleeCoolDown() == 0 && meleeCooldown == 0 && this.getTarget() != null && this.isWithinMeleeAttackRange(this.getTarget()) && this.getSensing().hasLineOfSight(this.getTarget())) {
                this.meleeCooldown = random.nextInt(15, 25);
                this.fireAtNearestTargetGoal.attackDelay = (int) (meleeCooldown * 1.3);
                if (this.getSynMeleeCoolDown() == 0 && this.isWithinMeleeAttackRange(this.getTarget()))
                    this.melee();
            }
            if (meleeCooldown != 0) meleeCooldown--;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        var tag = new CompoundTag();
        tag.putString("texture", NPCTemplate.DEFAULT_SKIN.texture());
        tag.putBoolean("slim", NPCTemplate.DEFAULT_SKIN.slim());
        builder.define(SYNCED_SKIN, tag);
    }

    public ResourceLocation getPlayerSkin() {
        return ResourceLocation.parse(this.entityData.get(SYNCED_SKIN).getString("texture"));
    }

    public boolean isSlim() {
        return this.entityData.get(SYNCED_SKIN).getBoolean("slim");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);

        tag.putString("template", this.templateId);
        if(this.templateInitialized) {
            tag.putBoolean("templateInitialized", true);
        }

        tag.put("skin", this.entityData.get(SYNCED_SKIN));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);

        String templateTag = tag.contains("template") ? tag.getString("template") : "default";

        this.template   = TemplateDataManager.TEMPLATES.get(templateTag);
        this.templateId = templateTag;
        this.templateInitialized = true;

        if(!(tag.contains("templateInitialized") && tag.getBoolean("templateInitialized")) && this.level() instanceof ServerLevel sv) {
            if(this.template.equipment() != null && this.level() instanceof ServerLevel svl) {
                this.equip(this.template.equipment(), new LootParams.Builder(svl).create(LootContextParamSet.builder().build()));
            }
            for (ItemStack itemStack : this.template.randomEquip(sv)) {
                this.equipItemIfPossible(itemStack);
            }
            if(!this.template.names().isEmpty())
                this.setCustomName(Component.literal(this.template.names().get(random.nextInt(this.template.names().size()))));
        }
        if(tag.contains("skin")) {
            this.entityData.set(SYNCED_SKIN, tag.getCompound("skin"));
        } else {
            CompoundTag skin = new CompoundTag();
            NPCTemplate.SkinTemplate texture = this.template.texture().get(random.nextInt(0, this.template.texture().size()));
            skin.putString("texture", texture.texture());
            skin.putBoolean("slim", texture.slim());

            this.entityData.set(SYNCED_SKIN, skin);
        }
    }

    @Override
    public int getMaxFallDistance() {
        return 3;
    }

    @Override
    public boolean wantsToPickUp(ItemStack p_21546_) {
        return p_21546_.getItem() instanceof ModernKineticGunItem || p_21546_.getItem() instanceof ArmorItem;
    }

    @Override
    public boolean canPickUpLoot() {
        return true;
    }

    public GunTabType heldGunType() {
        if(this.getMainHandItem().getItem() instanceof ModernKineticGunItem gun) {
            if(TimelessAPI.getCommonGunIndex(gun.getGunId(this.getMainHandItem())).isPresent()) {
                return switch (TimelessAPI.getCommonGunIndex(gun.getGunId(this.getMainHandItem())).get().getType()) {
                    case "pistol" -> GunTabType.PISTOL;
                    case "rifle" -> GunTabType.RIFLE;
                    case "sniper" -> GunTabType.SNIPER;
                    case "smg" -> GunTabType.SMG;
                    case "rpg" -> GunTabType.RPG;
                    case "shotgun" -> GunTabType.SHOTGUN;
                    case "mg" -> GunTabType.MG;
                    default ->
                            throw new IllegalStateException("Unexpected value: " + TimelessAPI.getCommonGunIndex(gun.getGunId(this.getMainHandItem())).get().getType());
                };
            }
        }
        return GunTabType.PISTOL;
    }
    public static @Nullable GunTabType heldGunType(ItemStack gunStack) {
        if(gunStack.getItem() instanceof ModernKineticGunItem gun) {
            switch (TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack)).get().getType()) {
                case "pistol" : return GunTabType.PISTOL;
                case "rifle" : return GunTabType.RIFLE;
                case "sniper" : return GunTabType.SNIPER;
                case "smg" : return GunTabType.SMG;
                case "rpg" : return GunTabType.RPG;
                case "shotgun" : return GunTabType.SHOTGUN;
                case "mg" : return GunTabType.MG;
            }
        }
        return null;
    }
    public int getStateRangedCooldown() {
        if(heldGunType() != null) {
            return switch (heldGunType()) {
                case RIFLE -> 2;
                case PISTOL -> 3;
                case SNIPER -> 8;
                case SHOTGUN -> 5;
                case SMG -> 2;
                case MG -> 4;
                case RPG -> 12;
                default -> 5;
            };
        }
        return 5;
    }
    public int getStateBurst() {
        if(heldGunType() != null) {
            return switch (heldGunType()) {
                case SNIPER, RPG, SHOTGUN -> 1;
                case RIFLE -> random.nextInt(1, 2);
                case PISTOL -> random.nextInt(1, 3);
                case SMG, MG -> random.nextInt(1, 4);
                default -> 1;
            };
        }
        return 1;
    }

    protected void reduceAmmo(ItemStack currentGunItem, ModernKineticGunItem gunitem) {
        Bolt boltType = TimelessAPI.getCommonGunIndex(gunitem.getGunId(currentGunItem)).map((index) -> index.getGunData().getBolt()).orElse(null);
        if (boltType != null) {
            if (boltType == Bolt.MANUAL_ACTION) {
                gunitem.setBulletInBarrel(currentGunItem, false);
            } else if (boltType == Bolt.CLOSED_BOLT) {
                if (gunitem.getCurrentAmmoCount(currentGunItem) > 0) {
                    gunitem.reduceCurrentAmmoCount(currentGunItem);
                } else {
                    gunitem.setBulletInBarrel(currentGunItem, false);
                }
            } else {
                gunitem.reduceCurrentAmmoCount(currentGunItem);
            }

        }
    }


    private final LivingEntity tacz$shooter = this;

    public final ShooterDataHolder tacz$data = new ShooterDataHolder();

    private final LivingEntityDrawGun tacz$draw;

    private final LivingEntityAim tacz$aim;

    private final LivingEntityCrawl tacz$crawl;

    private final LivingEntityAmmoCheck tacz$ammoCheck;

    private final LivingEntityFireSelect tacz$fireSelect;

    private final LivingEntityMelee tacz$melee;

    private final LivingEntityShoot tacz$shoot;

    private final LivingEntityBolt tacz$bolt;

    private final LivingEntityReload tacz$reload;

    private final LivingEntitySpeedModifier tacz$speed;

    private final LivingEntitySprint tacz$sprint;

    private boolean drawn = false;

    public void draw(Supplier<ItemStack> gunItemSupplier) {
        this.tacz$draw.draw(gunItemSupplier);
        this.drawn = true;
    }

    public void reload() {
        this.tacz$reload.reload();
        PacketDistributor.sendToPlayersTrackingEntity(this, new AnimationPacket(AnimationPacket.RELOAD, this.getId()));
        //this.isReloading = true;
    }

    public void aim(boolean isAim) {
        this.tacz$aim.aim(isAim);
    }

    public void crawl(boolean isCrawl) {
        this.tacz$crawl.crawl(isCrawl);
        PacketDistributor.sendToPlayersTrackingEntity(this, new AnimationPacket(AnimationPacket.DEATH, this.getId()));
    }

    public void updateCacheProperty(AttachmentCacheProperty cacheProperty) {
        this.tacz$data.cacheProperty = cacheProperty;
    }

    @Nullable
    public AttachmentCacheProperty getCacheProperty() {
        return this.tacz$data.cacheProperty;
    }


    public void fireSelect() {
        this.tacz$fireSelect.fireSelect();
    }


    public void zoom() {
        this.tacz$aim.zoom();
    }

    public long getSynShootCoolDown() {
        return ModSyncedEntityData.SHOOT_COOL_DOWN_KEY.getValue(this.tacz$shooter);
    }

    public long getSynMeleeCoolDown() {
        return ModSyncedEntityData.MELEE_COOL_DOWN_KEY.getValue(this.tacz$shooter);
    }

    public long getSynDrawCoolDown() {
        return ModSyncedEntityData.DRAW_COOL_DOWN_KEY.getValue(this.tacz$shooter);
    }

    public boolean getSynIsBolting() {
        return ModSyncedEntityData.IS_BOLTING_KEY.getValue(this.tacz$shooter);
    }

    public ReloadState getSynReloadState() {
        return ModSyncedEntityData.RELOAD_STATE_KEY.getValue(this.tacz$shooter);
    }

    public float getSynAimingProgress() {
        return ModSyncedEntityData.AIMING_PROGRESS_KEY.getValue(this.tacz$shooter);
    }

    public float getSynSprintTime() {
        return ModSyncedEntityData.SPRINT_TIME_KEY.getValue(this.tacz$shooter);
    }

    public boolean getSynIsAiming() {
        return ModSyncedEntityData.IS_AIMING_KEY.getValue(this.tacz$shooter);
    }

    public void initialData() {
        this.tacz$data.initialData();
        AttachmentPropertyManager.postChangeEvent(this.tacz$shooter, this.tacz$shooter.getMainHandItem());
    }

    public void bolt() {
        this.tacz$bolt.bolt();
    }

    public void cancelReload() {
        this.tacz$reload.cancelReload();
    }

    public void melee() {
        this.tacz$melee.melee();
        PacketDistributor.sendToPlayersTrackingEntity(this, new AnimationPacket(AnimationPacket.MELEE, this.getId()));
    }

    public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw) {
        return this.shoot(pitch, yaw, System.currentTimeMillis() - this.tacz$data.baseTimestamp);
    }

    public ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp) {
        return this.tacz$shoot.shoot(pitch, yaw, timestamp);
    }

    public boolean needCheckAmmo() {
        return false;
    }

    public boolean consumesAmmoOrNot() {
        return this.tacz$ammoCheck.consumesAmmoOrNot();
    }

    public boolean getProcessedSprintStatus(boolean sprint) {
        return this.tacz$sprint.getProcessedSprintStatus(sprint);
    }

    public ShooterDataHolder getDataHolder() {
        return this.tacz$data;
    }

    public boolean nextBulletIsTracer(int tracerCountInterval) {
        ++this.tacz$data.shootCount;
        if (tracerCountInterval == -1) {
            return false;
        } else {
            return this.tacz$data.shootCount % (tracerCountInterval + 1) == 0;
        }
    }
    private void onTickServerSide() {
        if (!this.level().isClientSide()) {
            if(this.getMainHandItem().getItem() instanceof ModernKineticGunItem gun) {
                if(!drawn) {
                    this.draw(this::getMainHandItem);
                }
                ItemStack gunItem = this.getMainHandItem();
                ResourceLocation gunId = gun.getGunId(gunItem);
                IGun iGun = IGun.getIGunOrNull(gunItem);
                LivingEntity shooter = this;
                if (iGun != null) {
                    Optional<CommonGunIndex> gunIndexOptional = TimelessAPI.getCommonGunIndex(gunId);
                    if (gunIndexOptional.isPresent()) {
                        CommonGunIndex gunIndex = gunIndexOptional.get();
                        BulletData bulletData = gunIndex.getBulletData();
                        GunData gunData = gunIndex.getGunData();
                        AttachmentCacheProperty property = new AttachmentCacheProperty();
                        property.eval(this.getMainHandItem(), gunData);
                        updateCacheProperty(property);
                    }
                }

            }
            this.bolt();
            ReloadState reloadState = this.tacz$reload.tickReloadState();
            this.tacz$aim.tickAimingProgress();
            this.tacz$aim.tickSprint();
            this.tacz$crawl.tickCrawling();
            this.tacz$bolt.tickBolt();
            this.tacz$melee.scheduleTickMelee();
            this.tacz$speed.updateSpeedModifier();
            this.tacz$shooter.setSprinting(this.getProcessedSprintStatus(this.tacz$shooter.isSprinting()));
            ModSyncedEntityData.SHOOT_COOL_DOWN_KEY.setValue(this.tacz$shooter, this.tacz$shoot.getShootCoolDown());
            ModSyncedEntityData.MELEE_COOL_DOWN_KEY.setValue(this.tacz$shooter, this.tacz$melee.getMeleeCoolDown());
            ModSyncedEntityData.DRAW_COOL_DOWN_KEY.setValue(this.tacz$shooter, this.tacz$draw.getDrawCoolDown());
            ModSyncedEntityData.IS_BOLTING_KEY.setValue(this.tacz$shooter, this.tacz$data.isBolting);
            ModSyncedEntityData.RELOAD_STATE_KEY.setValue(this.tacz$shooter, reloadState);
            ModSyncedEntityData.AIMING_PROGRESS_KEY.setValue(this.tacz$shooter, this.tacz$data.aimingProgress);
            ModSyncedEntityData.IS_AIMING_KEY.setValue(this.tacz$shooter, this.tacz$data.isAiming);
            ModSyncedEntityData.SPRINT_TIME_KEY.setValue(this.tacz$shooter, this.tacz$data.sprintTimeS);
        }
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    public NPCTemplate getTemplate() {
        return template;
    }

    public class AvoidWhileReloadingGoal extends AvoidEntityGoal<LivingEntity> {
        @Nullable public LivingEntity storedTarget = null;
        public final double speedModifier;
        public AvoidWhileReloadingGoal(AutoGunOperator mob, float maxDistance, double speedModifier) {
            super(mob, LivingEntity.class, maxDistance, speedModifier, speedModifier);
            this.speedModifier = speedModifier;
        }

        @Override
        public boolean canUse() {
            return super.canUse() && ( (storedTarget == null || AutoGunOperator.this.distanceToSqr(storedTarget) <= 4) && (AutoGunOperator.this.fireAtNearestTargetGoal.gunState == FireAtNearestTargetGoal.GunState.RELOADING || AutoGunOperator.this.fireAtNearestTargetGoal.lastResult == ShootResult.IS_BOLTING)
                    || (storedTarget != null && AutoGunOperator.this.distanceToSqr(storedTarget) <= 4 && !AutoGunOperator.this.hasMelee()) );
        }

        @Override
        public void start() {
            storedTarget = AutoGunOperator.this.getTarget();
            AutoGunOperator.this.setTarget(null);
            super.start();
        }

        @Override
        public void tick() {
            AutoGunOperator.this.setTarget(null);
            if (this.mob.distanceToSqr(this.toAvoid) < (double)49.0F) {
                this.mob.getNavigation().setSpeedModifier(this.speedModifier);
            } else {
                this.mob.getNavigation().setSpeedModifier(this.speedModifier);
            }
        }

        @Override
        public void stop() {
            super.stop();
            AutoGunOperator.this.setTarget(storedTarget);
        }
    }
}
