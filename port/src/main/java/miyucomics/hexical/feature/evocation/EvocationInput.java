package miyucomics.hexical.feature.evocation;

import io.netty.buffer.ByteBuf;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record EvocationInput(boolean held) implements CustomPacketPayload {
    public static final Type<EvocationInput> TYPE = new Type<>(HexicalMain.id("evoke"));
    public static final StreamCodec<ByteBuf, EvocationInput> CODEC =
        ByteBufCodecs.BOOL.map(EvocationInput::new, EvocationInput::held);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Evocation.setHeld(player, payload.held());
        });
    }

    @Override public Type<EvocationInput> type() { return TYPE; }
}
