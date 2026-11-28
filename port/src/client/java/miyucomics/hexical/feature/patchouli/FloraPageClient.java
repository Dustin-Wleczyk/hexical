package miyucomics.hexical.feature.patchouli;

import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.common.lib.HexItems;
import com.klikli_dev.modonomicon.book.BookTextHolder;
import com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryScreen;
import com.klikli_dev.modonomicon.client.render.page.BookTextPageRenderer;
import com.klikli_dev.modonomicon.client.render.page.PageRendererRegistry;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.flora.ConjureFloraRecipe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
public final class FloraPageClient {
    private static RecipeMap recipes = RecipeMap.EMPTY;

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("modonomicon")) event.enqueueWork(Renderer::register);
    }

    @SubscribeEvent
    static void recipes(RecipesReceivedEvent event) {
        if (event.getRecipeTypes().contains(ConjureFloraRecipe.TYPE.get())) recipes = event.getRecipeMap();
    }

    @SubscribeEvent
    static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        recipes = RecipeMap.EMPTY;
    }

    private static final class Renderer extends BookTextPageRenderer {
        private static final int CENTER = BookEntryScreen.PAGE_WIDTH / 2;

        Renderer(FloraPage page) { super(page); }

        static void register() {
            PageRendererRegistry.registerPageRenderer(FloraPage.ID, page -> new Renderer((FloraPage) page));
        }

        @Override public int getTextY() { return 60; }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
            super.render(graphics, mouseX, mouseY, ticks);
            var recipeId = ((FloraPage) getPage()).recipe();
            var holder = recipes.byKey(ResourceKey.create(Registries.RECIPE, recipeId));
            if (holder == null || !(holder.value() instanceof ConjureFloraRecipe recipe)) {
                renderTitle(graphics, new BookTextHolder(Component.translatable("hexical.guide.missing_flora_recipe", recipeId)),
                    false, CENTER, 27);
                return;
            }
            draw(graphics, new ItemStack(recipe.block().getBlock()), CENTER - 8, 20, mouseX, mouseY);
            draw(graphics, new ItemStack(HexItems.AMETHYST_DUST.get()), 6, 39, mouseX, mouseY);
            double dust = (double) recipe.cost() / MediaConstants.DUST_UNIT;
            var label = dust > 0 ? Component.translatable("hexical.recipe.media_cost", dust)
                : Component.translatable("hexical.recipe.media_free");
            renderBookTextHolder(graphics, new BookTextHolder(label.withColor(ItemMediaHolder.HEX_COLOR.getValue())),
                26, 44, BookEntryScreen.PAGE_WIDTH - 26, 10);
        }

        private void draw(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
            graphics.item(stack, x, y);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) parentScreen.setTooltipStack(stack);
        }
    }
}
