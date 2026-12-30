package miyucomics.hexical.client;

import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.curio.Handbell;
import miyucomics.hexical.feature.curio.HandbellRing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.component.SwingAnimation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class HandbellClient {
    private HandbellClient() {}

    private static boolean hasPal() {
        return ModList.get().isLoaded("player_animation_library");
    }

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        if (hasPal()) event.enqueueWork(PalClientIntegration::register);
    }

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(HandbellRing.TYPE, (packet, context) -> {
            var level = Minecraft.getInstance().level;
            var ringer = level == null ? null : level.getPlayerByUUID(packet.player());
            if (ringer != null && ringer.getItemInHand(packet.hand()).is(Handbell.ITEM.get())) {
                if (!hasPal() || !PalClientIntegration.ring(ringer, packet.hand())) {
                    ringer.swing(packet.hand(), SwingAnimation.DEFAULT, false);
                }
            }
        });
    }
}
