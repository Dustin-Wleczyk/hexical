package miyucomics.hexical.feature.emi;

import at.petrak.hexcasting.api.misc.MediaConstants;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.transmuting.TransmutingRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;

public final class TransmutingEmi extends BasicEmiRecipe {
    private static final Identifier OVERLAY = HexicalMain.id("textures/gui/transmuting_emi.png");
    private final long cost;

    public TransmutingEmi(EmiRecipeCategory category, Identifier id, TransmutingRecipe recipe) {
        super(category, id, 134, 52 + ((recipe.output().size() - 1) / 3) * 22);
        cost = recipe.cost();
        inputs.add(EmiIngredient.of(recipe.input()));
        recipe.output().stream().map(ItemStackTemplate::create).map(EmiStack::of).forEach(outputs::add);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int textureRow = Math.min(3, outputs.size()) - 1;
        widgets.addTexture(OVERLAY, 0, 0, 134, 40, 0, 40 * textureRow, 134, 40, 256, 128);
        widgets.addSlot(inputs.getFirst(), 11, 11);
        for (int index = 0; index < outputs.size(); index++) {
            var slot = widgets.addSlot(outputs.get(index), 49 + 28 * (index % 3), 11 + 22 * (index / 3));
            slot.recipeContext(this);
            if (index < 3) slot.drawBack(false);
        }
        float dust = (float) cost / MediaConstants.DUST_UNIT;
        var label = dust > 0 ? Component.translatable("hexical.recipe.media_cost", dust)
            : dust < 0 ? Component.translatable("hexical.recipe.media_yield", -dust)
            : Component.translatable("hexical.recipe.media_free");
        widgets.addText(label, 10, 37 + ((outputs.size() - 1) / 3) * 22, -1, true);
    }
}
