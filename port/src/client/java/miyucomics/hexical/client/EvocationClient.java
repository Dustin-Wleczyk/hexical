package miyucomics.hexical.client;

import at.petrak.hexcasting.api.HexAPI;
import com.mojang.blaze3d.platform.InputConstants;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.evocation.EvocationInput;
import miyucomics.hexical.feature.evocation.Evocation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class EvocationClient {
    static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(HexicalMain.id("keys"));
    private static final KeyMapping KEY = new KeyMapping("key.hexical.evoke", InputConstants.Type.KEYBOARD,
        InputConstants.KEY_R, CATEGORY);
    private static ClientPacketListener connection;
    private static boolean sentHeld;

    private EvocationClient() {}

    @SubscribeEvent static void registerKey(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var connected = client.getConnection();
        if (connected != connection) {
            connection = connected;
            sentHeld = false;
        }
        if (connected == null || client.player == null) return;
        boolean held = KEY.isDown() && client.gui.screen() == null && client.gui.overlay() == null
            && !client.player.isSpectator();
        if (held != sentHeld) {
            ClientPacketDistributor.sendToServer(new EvocationInput(held));
            sentHeld = held;
        }
    }

    @SubscribeEvent static void particles(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        var level = player.level();
        if (!level.isClientSide() || !Evocation.isActive(player)) return;

        double rotation = Math.toRadians(player.yBodyRot) + Math.cos(player.tickCount * 0.6662) * 0.25;
        double x = Math.cos(rotation) * 0.6;
        double z = Math.sin(rotation) * 0.6;
        int color = HexAPI.instance().getPigment(player).getColorProvider().getColor(level.getGameTime() * 10f, player.position());
        var particle = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color | 0xff000000);
        level.addParticle(particle, player.getX() + x, player.getY() + 1.8, player.getZ() + z, 0, 0, 0);
        level.addParticle(particle, player.getX() - x, player.getY() + 1.8, player.getZ() - z, 0, 0, 0);
    }
}
