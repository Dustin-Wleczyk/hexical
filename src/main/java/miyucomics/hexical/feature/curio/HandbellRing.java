package miyucomics.hexical.feature.curio;

import io.netty.buffer.ByteBuf;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

import java.util.UUID;

public record HandbellRing(UUID player, InteractionHand hand) implements CustomPacketPayload {
    public static final Type<HandbellRing> TYPE = new Type<>(HexicalMain.id("handbell"));
    public static final StreamCodec<ByteBuf, HandbellRing> CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC, HandbellRing::player, InteractionHand.STREAM_CODEC, HandbellRing::hand, HandbellRing::new);

    @Override public Type<HandbellRing> type() { return TYPE; }
}
