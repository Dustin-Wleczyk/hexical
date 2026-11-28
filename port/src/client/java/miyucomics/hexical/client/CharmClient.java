package miyucomics.hexical.client;

import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.common.lib.HexSounds;
import com.mojang.blaze3d.platform.InputConstants;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.charming.Charm;
import miyucomics.hexical.feature.charming.CharmUse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.text.DecimalFormat;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class CharmClient {
    private CharmClient() {}

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (event.getAction() != InputConstants.PRESS || client.gui.screen() != null || client.gui.overlay() != null
                || player == null || player.isSpectator()) return;

        for (var hand : InteractionHand.values()) {
            if (!Charm.accepts(player.getItemInHand(hand), event.getButton(), player.isShiftKeyDown())) continue;
            ClientPacketDistributor.sendToServer(new CharmUse(hand, event.getButton()));
            player.swing(hand, SwingAnimation.DEFAULT, false);
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                    HexSounds.CAST_HERMES.value(), SoundSource.MASTER, 0.25f, 1.0f, false);
            event.setCanceled(true);
            return;
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        Long media = Charm.media(stack);
        Long capacity = Charm.capacity(stack);
        if (media == null || capacity == null) return;
        var amount = new DecimalFormat("#,##0.##");
        double unit = MediaConstants.DUST_UNIT;
        double percent = capacity == 0 ? 0 : 100.0 * media / capacity;
        event.getToolTip().add(Component.translatable("hexical.charmed").withColor(0xe83d72));
        event.getToolTip().add(Component.translatable("hexcasting.tooltip.media_amount.advanced",
                Component.literal(amount.format(media / unit)),
                Component.translatable("hexcasting.tooltip.media", amount.format(capacity / unit)),
                Component.literal(amount.format(percent) + "%")));
    }
}
