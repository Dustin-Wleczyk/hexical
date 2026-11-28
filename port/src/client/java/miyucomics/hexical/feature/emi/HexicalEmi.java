package miyucomics.hexical.feature.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.media_jar.MediaJarBlock;
import miyucomics.hexical.feature.transmuting.TransmutingRecipe;
import net.minecraft.world.item.ItemStack;

@EmiEntrypoint
public final class HexicalEmi implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var item = MediaJarBlock.ITEM.get();
        var jar = new ItemStack(item);
        item.setMedia(jar, MediaJarBlock.MAX_CAPACITY);
        var icon = EmiStack.of(jar);
        var category = new EmiRecipeCategory(HexicalMain.id("transmuting"), icon,
            new EmiTexture(HexicalMain.id("textures/gui/transmuting_simplified.png"), 0, 0, 16, 16, 16, 16, 16, 16));
        registry.addCategory(category);
        registry.addWorkstation(category, icon);
        for (var holder : registry.getRecipeMap().values()) {
            if (holder.value() instanceof TransmutingRecipe recipe) {
                registry.addRecipe(new TransmutingEmi(category, holder.id().identifier(), recipe));
            }
        }
    }
}
