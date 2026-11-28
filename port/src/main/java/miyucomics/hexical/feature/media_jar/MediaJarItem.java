package miyucomics.hexical.feature.media_jar;

import at.petrak.hexcasting.api.item.MediaHolderItem;
import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.api.utils.MediaHelper;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import miyucomics.hexical.feature.transmuting.TransmutingHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.text.NumberFormat;
import java.util.function.Consumer;

public final class MediaJarItem extends BlockItem implements MediaHolderItem {
    public MediaJarItem(Block block, Properties properties) { super(block, properties); }

    @Override public long getMedia(ItemStack stack) {
        var current = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLong("media");
        long media;
        if (current.isPresent()) {
            media = current.get();
        } else {
            // Minecraft's item DataFixer moves the original BlockEntityTag here.
            var original = stack.get(DataComponents.BLOCK_ENTITY_DATA);
            media = original != null && original.type() == MediaJarBlock.ENTITY.get()
                ? original.copyTagWithoutId().getLongOr("media", 0) : 0;
        }
        return Math.clamp(media, 0, getMaxMedia(stack));
    }

    @Override public long getMaxMedia(ItemStack stack) { return MediaJarBlock.MAX_CAPACITY; }
    @Override public boolean canProvideMedia(ItemStack stack) { return true; }
    @Override public boolean canRecharge(ItemStack stack) { return true; }
    @Override public int getConsumptionPriority(ItemStack stack) { return 10000; }

    @Override public void setMedia(ItemStack stack, long media) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong("media", Math.clamp(media, 0, getMaxMedia(stack))));
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack jar, Slot slot, ClickAction click, Player player) {
        if (click != ClickAction.SECONDARY || slot.getItem().isEmpty() || !slot.mayPickup(player)
            || !(player.level() instanceof ServerLevel level)) return false;
        var result = TransmutingHelper.transmuteItem(level, slot.getItem(), getMedia(jar),
            amount -> insertMedia(jar, amount, false), amount -> withdrawMedia(jar, amount, false));
        if (result.kind() == TransmutingHelper.Kind.PASS) return false;
        for (var output : result.output()) {
            if (!slot.hasItem() && slot.mayPlace(output) && output.getCount() <= slot.getMaxStackSize(output)) slot.set(output);
            else player.getInventory().placeItemBackInInventory(output, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        slot.setChanged();
        MediaJarBlock.playSound(level, player.blockPosition(), result.kind());
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        long media = getMedia(stack);
        long capacity = getMaxMedia(stack);
        var format = NumberFormat.getNumberInstance();
        format.setMaximumFractionDigits(2);
        var amount = Component.literal(format.format((double) media / MediaConstants.DUST_UNIT))
            .withStyle(style -> style.withColor(ItemMediaHolder.HEX_COLOR));
        var maximum = Component.translatable("hexcasting.tooltip.media",
            format.format((double) capacity / MediaConstants.DUST_UNIT)).withStyle(style -> style.withColor(ItemMediaHolder.HEX_COLOR));
        var percent = Component.literal((100 * media / capacity) + "%")
            .withStyle(style -> style.withColor(TextColor.fromRgb(MediaHelper.mediaBarColor(media, capacity))));
        lines.accept(Component.translatable("hexcasting.tooltip.media_amount.advanced", amount, maximum, percent));
    }
}
