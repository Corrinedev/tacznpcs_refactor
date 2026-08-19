package mod.cdv.tnpc.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import static mod.cdv.tnpc.client.ClientAnimationManager.*;

public record AnimationPacket(byte animation, int id) implements CustomPacketPayload {
    public static final Type<AnimationPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("tacznpcs", "animation"));
    public static final StreamCodec<ByteBuf, AnimationPacket> STREAM_CODEC =
            StreamCodec.of(
                    AnimationPacket::encode,
                    AnimationPacket::decode
            );

    public static final byte RELOAD = 0;
    public static final byte MELEE = 1;
    public static final byte DEATH = 2;

    private static void encode(ByteBuf buf, AnimationPacket packet) {
        buf.writeByte(packet.animation);
        buf.writeInt(packet.id);
    }

    private static AnimationPacket decode(ByteBuf buf) {
        return new AnimationPacket(buf.readByte(), buf.readInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AnimationPacket packet, IPayloadContext context) {

        context.enqueueWork(() -> {

            switch (packet.animation) {

                case 0 -> reload(packet.id);

                case 1 -> melee(packet.id);

                case 2 -> die(packet.id);
            }
        });
    }
}