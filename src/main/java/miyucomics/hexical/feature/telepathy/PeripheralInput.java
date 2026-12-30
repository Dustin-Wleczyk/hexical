package miyucomics.hexical.feature.telepathy;

import io.netty.buffer.ByteBuf;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record PeripheralInput(int pressed, int scroll) implements CustomPacketPayload {
    public static final Type<PeripheralInput> TYPE = new Type<>(HexicalMain.id("peripheral_input"));
    public static final StreamCodec<ByteBuf, PeripheralInput> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PeripheralInput::pressed, ByteBufCodecs.VAR_INT, PeripheralInput::scroll,
        PeripheralInput::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                Telepathy.receive(player, message);
            }
        });
    }

    @Override public Type<PeripheralInput> type() { return TYPE; }

    public enum Key {
        ATTACK(0), USE(1), FORWARD(2), BACK(3), LEFT(4), RIGHT(5), SNEAK(6), SPRINT(7), JUMP(8), TELEPATHY(9);

        private final int mask;

        Key(int bit) {
            mask = 1 << bit;
        }

        public int mask() {
            return mask;
        }
    }
}
