package mod.cdv.tnpc.network;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkManager {

    public static final String PROTOCOL_VERSION = "1";

    public static void register(IEventBus modBus) {
        modBus.addListener(NetworkManager::registerPackets);
    }

    private static void registerPackets(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToClient(
                AnimationPacket.TYPE,
                AnimationPacket.STREAM_CODEC,
                AnimationPacket::handle
        );
    }
}