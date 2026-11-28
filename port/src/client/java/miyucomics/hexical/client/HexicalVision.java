package miyucomics.hexical.client;

import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.shader.ShaderSelection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
public final class HexicalVision {
    private static ClientPacketListener connection;
    private static ShaderSelection.Effect active = ShaderSelection.Effect.CLEAR;

    private HexicalVision() {}

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(ShaderSelection.TYPE, (packet, context) -> {
            connection = Minecraft.getInstance().getConnection();
            active = packet.effect();
        });
    }

    @SubscribeEvent
    static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        connection = null;
        active = ShaderSelection.Effect.CLEAR;
    }

    public static @Nullable Identifier effect(Minecraft client) {
        if (connection == null || connection != client.getConnection()) return null;
        return active.chain();
    }
}
