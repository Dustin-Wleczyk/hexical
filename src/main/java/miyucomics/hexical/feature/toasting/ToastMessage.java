package miyucomics.hexical.feature.toasting;

import miyucomics.hexical.HexicalMain;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record ToastMessage(Component title, Component description, ItemStack icon) implements CustomPacketPayload {
    public static final Type<ToastMessage> TYPE = new Type<>(HexicalMain.id("toast"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToastMessage> CODEC = StreamCodec.composite(
        ComponentSerialization.STREAM_CODEC, ToastMessage::title,
        ComponentSerialization.STREAM_CODEC, ToastMessage::description,
        ItemStack.OPTIONAL_STREAM_CODEC, ToastMessage::icon, ToastMessage::new);

    public static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event) ->
            event.registrar("1").playToClient(TYPE, CODEC));
    }

    @Override public Type<ToastMessage> type() { return TYPE; }
}
