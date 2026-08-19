package mod.cdv.tnpc.entity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

public final class EntityEvents {
    public static void init(IEventBus modBus) {
        modBus.addListener(EntityEvents::registerAttributes);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(AutoGunOperator.NPC_TYPE, AutoGunOperator.createAttributes().build());
    }
}
