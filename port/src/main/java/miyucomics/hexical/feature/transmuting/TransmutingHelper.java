package miyucomics.hexical.feature.transmuting;

import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.utils.MediaHelper;
import at.petrak.hexcasting.common.lib.HexItems;
import miyucomics.hexical.feature.media_jar.MediaJarBlock;
import miyucomics.hexical.feature.media_jar.MediaJarItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import java.util.List;
import java.util.function.LongConsumer;
import java.util.function.LongUnaryOperator;

public final class TransmutingHelper {
    private TransmutingHelper() {}

    public enum Kind { PASS, ABSORBED_MEDIA, REFILLED_HOLDER, TRANSMUTED_ITEMS }

    public record Result(Kind kind, List<ItemStack> output) {
        public static Result of(Kind kind) { return new Result(kind, List.of()); }
    }

    public static Result transmuteItem(ServerLevel level, ItemStack input, long media,
                                        LongUnaryOperator insertMedia, LongConsumer debitMedia) {
        if (input.isEmpty()) return Result.of(Kind.PASS);
        var holder = HexAPI.instance().findMediaHolder(input);
        if ((input.is(HexItems.BATTERY.get()) || input.getItem() instanceof MediaJarItem) && holder != null) {
            debitMedia.accept(holder.insertMedia(media, false));
            return Result.of(Kind.REFILLED_HOLDER);
        }

        if (holder != null && MediaHelper.isMediaItem(input) && media < MediaJarBlock.MAX_CAPACITY) {
            holder.withdrawMedia(insertMedia.applyAsLong(holder.withdrawMedia(-1, true)), false);
            return Result.of(Kind.ABSORBED_MEDIA);
        }

        var recipe = level.getServer().getRecipeManager().getRecipeFor(TransmutingRecipe.TYPE.value(),
            new SingleRecipeInput(input), level).orElse(null);
        if (recipe == null || media < recipe.value().cost()) return Result.of(Kind.PASS);

        long cost = recipe.value().cost();
        if (cost < 0) {
            // Negative prices are original media-producing recipes. Cap the credit before negating.
            insertMedia.applyAsLong(-Math.max(cost, -MediaJarBlock.MAX_CAPACITY));
        } else {
            debitMedia.accept(cost);
        }
        input.shrink(1);
        return new Result(Kind.TRANSMUTED_ITEMS, recipe.value().output().stream().map(ItemStackTemplate::create).toList());
    }
}
