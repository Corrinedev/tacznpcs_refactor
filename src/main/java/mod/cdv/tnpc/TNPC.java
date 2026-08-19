package mod.cdv.tnpc;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import mod.cdv.tnpc.client.FakePlayerPlayerAnimatorEvent;
import mod.cdv.tnpc.client.render.AutoGunOperatorRenderer;
import mod.cdv.tnpc.data.StructureTemplate;
import mod.cdv.tnpc.data.TemplateDataManager;
import mod.cdv.tnpc.entity.AutoGunOperator;
import mod.cdv.tnpc.entity.EntityEvents;
import mod.cdv.tnpc.entity.EntityRegistry;
import mod.cdv.tnpc.network.NetworkManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.slf4j.Logger;

import java.util.ArrayList;

@Mod(TNPC.MODID)
public class TNPC {
    public static final String MODID = "tacznpcs";
    private static final Logger LOGGER = LogUtils.getLogger();

    public TNPC(IEventBus modEventBus, ModContainer modContainer) {
        EntityRegistry.ENTITY_TYPES.register(modEventBus);
        EntityEvents.init(modEventBus);
        NeoForge.EVENT_BUS.register(this);
        NetworkManager.register(modEventBus);
    }

    @SubscribeEvent
    public void serverLoading(ServerAboutToStartEvent event) {
        TemplateDataManager.init(event.getServer());
    }

    @SubscribeEvent
    public void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("tacznpcs_reload")
                .executes(context -> {
                    TemplateDataManager.init(context.getSource().getServer());
                    context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("npc_loadouts.json reloaded"), false);
                    context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("npc_factions.json reloaded"), false);
                    return 1;
                })
        );
    }

    @EventBusSubscriber(modid = MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientEventHandler {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(AutoGunOperator.NPC_TYPE, AutoGunOperatorRenderer::new);
        }

        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Pre event) {
            if(ModList.get().isLoaded("playeranimator")) {
                FakePlayerPlayerAnimatorEvent.animateTick();
            }
        }
    }

    @EventBusSubscriber(modid = "tacznpcs", bus = EventBusSubscriber.Bus.GAME)
    public static class StructureSpawnHandler {

        @SubscribeEvent
        public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
            if (event.getSpawnType() == MobSpawnType.STRUCTURE || event.getSpawnType() == MobSpawnType.NATURAL) {
                ServerLevel level = event.getLevel().getLevel();
                String originalEntityId = EntityType.getKey(event.getEntity().getType()).toString();
                Vec3 spawnPos = new Vec3(event.getX(), event.getY(), event.getZ());
                BlockPos blockPos = BlockPos.containing(spawnPos);
                for (var structure : level.structureManager().getAllStructuresAt(blockPos).keySet()) {
                    ResourceLocation structureLocation = level.registryAccess()
                            .registryOrThrow(Registries.STRUCTURE)
                            .getKey(structure);

                    if (structureLocation != null) {
                        String structureId = structureLocation.toString();
                        ArrayList<StructureTemplate> templateArr = TemplateDataManager.STRUCTURES.getOrDefault(structureId, new ArrayList<>());
                        for (StructureTemplate template : templateArr) {
                            if (template.toReplace().contains(originalEntityId) && level.random.nextFloat() < template.chance()) {
                                AutoGunOperator op = AutoGunOperator.create(level, template.loadout());
                                op.moveTo(spawnPos);
                                op.setXRot(event.getEntity().getXRot());
                                op.setYRot(event.getEntity().getYRot());
                                level.addFreshEntity(op);

                                event.getEntity().discard();
                                event.setSpawnCancelled(true);
                            }
                        }
                    }
                }
            }
        }
    }
}
