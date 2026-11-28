package miyucomics.hexical.feature.charming;

import io.netty.buffer.ByteBuf;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record CharmUse(InteractionHand hand, int button) implements CustomPacketPayload {
    private static final Type<CharmUse> TYPE = new Type<>(HexicalMain.id("charmed_item"));

    private static final StreamCodec<ByteBuf, CharmUse> CODEC = StreamCodec.composite(
            InteractionHand.STREAM_CODEC, CharmUse::hand,
            ByteBufCodecs.VAR_INT, CharmUse::button,
            CharmUse::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        Charm.activate(player, payload.hand(), payload.button());
                    }
                }));
    }

    @Override
    public Type<CharmUse> type() {
        return TYPE;
    }
}
