package miyucomics.hexical.feature.effects;

import io.netty.buffer.ByteBuf;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record ConfettiBurst(long seed, Vec3 origin, Vec3 direction, double speed) implements CustomPacketPayload {
    public static final Type<ConfettiBurst> TYPE = new Type<>(HexicalMain.id("confetti"));
    public static final StreamCodec<ByteBuf, ConfettiBurst> CODEC = StreamCodec.composite(
        ByteBufCodecs.LONG, ConfettiBurst::seed, Vec3.STREAM_CODEC, ConfettiBurst::origin,
        Vec3.STREAM_CODEC, ConfettiBurst::direction, ByteBufCodecs.DOUBLE, ConfettiBurst::speed, ConfettiBurst::new);

    @Override public Type<ConfettiBurst> type() { return TYPE; }
}
