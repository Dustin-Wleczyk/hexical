package miyucomics.hexical.client;

import at.petrak.hexcasting.client.ClientTickCounter;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.autograph.Autographs;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class AutographTooltip {
    private AutographTooltip() {}

    @SubscribeEvent
    static void addAutographs(ItemTooltipEvent event) {
        var level = Minecraft.getInstance().level;
        var signatures = Autographs.read(event.getItemStack(), level == null ? null : level.registryAccess());
        if (signatures.isEmpty()) return;

        var lines = event.getToolTip();
        lines.add(Component.translatable("hexical.autograph.header").withStyle(ChatFormatting.GRAY));
        float time = ClientTickCounter.getTotal() * 3;
        for (var signature : signatures) {
            var ink = signature.pigment().getColorProvider();
            var line = Component.empty();
            int index = 0;
            for (int codePoint : signature.name().codePoints().toArray()) {
                int color = ink.getColor(time, new Vec3(0, index++ * 0.5, 0));
                line.append(Component.literal(Character.toString(codePoint)).withColor(color & 0x00FFFFFF));
            }
            lines.add(line);
        }
    }
}
