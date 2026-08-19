package mod.cdv.tnpc.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static mod.cdv.tnpc.TNPC.MODID;

public class EntityRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, MODID);
    public static DeferredHolder<EntityType<?>, EntityType<AutoGunOperator>> NPC_REGISTER = ENTITY_TYPES.register("npc", () -> AutoGunOperator.NPC_TYPE);
}
