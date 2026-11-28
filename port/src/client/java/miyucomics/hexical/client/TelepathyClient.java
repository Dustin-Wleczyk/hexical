package miyucomics.hexical.client;

import com.mojang.blaze3d.platform.InputConstants;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.telepathy.PeripheralInput;
import miyucomics.hexical.feature.telepathy.PeripheralInput.Key;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class TelepathyClient {
    private static final KeyMapping KEY = new KeyMapping("key.hexical.telepathy", InputConstants.Type.KEYBOARD,
        InputConstants.KEY_G, EvocationClient.CATEGORY);
    private static ClientPacketListener connection;
    private static ClientLevel level;
    private static LocalPlayer player;
    private static int sent;

    private TelepathyClient() {}

    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        publish(Minecraft.getInstance(), 0);
    }

    @SubscribeEvent
    static void scroll(InputEvent.MouseScrollingEvent event) {
        var client = Minecraft.getInstance();
        if (client.getConnection() == null || !acceptsInput(client) || !KEY.isDown()) return;
        event.setCanceled(true);
        publish(client, event.getAccumulatedScrollY());
    }

    private static boolean acceptsInput(Minecraft client) {
        return client.player != null && client.player.isAlive() && !client.player.isSpectator()
            && client.gui.screen() == null && client.gui.overlay() == null;
    }

    private static void publish(Minecraft client, int scroll) {
        var connected = client.getConnection();
        if (connection != connected || level != client.level || player != client.player) {
            connection = connected;
            level = client.level;
            player = client.player;
            sent = 0;
        }
        if (connected == null || client.player == null) return;
        var options = client.options;
        int held = acceptsInput(client) ?
            pressed(KEY, Key.TELEPATHY) | pressed(options.keyAttack, Key.ATTACK) | pressed(options.keyUse, Key.USE)
                | pressed(options.keyUp, Key.FORWARD) | pressed(options.keyDown, Key.BACK)
                | pressed(options.keyLeft, Key.LEFT) | pressed(options.keyRight, Key.RIGHT)
                | pressed(options.keySprint, Key.SPRINT) | pressed(options.keyShift, Key.SNEAK)
                | pressed(options.keyJump, Key.JUMP) : 0;
        if (held != sent || scroll != 0) {
            ClientPacketDistributor.sendToServer(new PeripheralInput(held, scroll));
            sent = held;
        }
    }

    private static int pressed(KeyMapping key, Key input) {
        return key.isDown() ? input.mask() : 0;
    }
}
