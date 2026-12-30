package miyucomics.hexical.feature.patchouli;

import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import at.petrak.hexcasting.common.lib.HexItems;
import com.klikli_dev.modonomicon.book.BookTextHolder;
import com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryScreen;
import com.klikli_dev.modonomicon.client.render.page.BookTextPageRenderer;
import com.klikli_dev.modonomicon.client.render.page.PageRendererRegistry;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.transmuting.TransmutingRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
public final class TransmutingPageClient {
    private static RecipeMap recipes = RecipeMap.EMPTY;

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("modonomicon")) event.enqueueWork(Renderer::register);
    }

    @SubscribeEvent
    static void recipes(RecipesReceivedEvent event) {
        if (event.getRecipeTypes().contains(TransmutingRecipe.TYPE.get())) recipes = event.getRecipeMap();
    }

    @SubscribeEvent
    static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        recipes = RecipeMap.EMPTY;
    }

    private static final class Renderer extends BookTextPageRenderer {
        private static final int OUTPUTS_PER_ROW = 4;
        private static final int CENTER = BookEntryScreen.PAGE_WIDTH / 2;

        Renderer(TransmutingPage page) { super(page); }

        static void register() {
            PageRendererRegistry.registerPageRenderer(TransmutingPage.ID, page -> new Renderer((TransmutingPage) page));
        }

        @Override public int getTextY() { return 82; }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
            super.render(graphics, mouseX, mouseY, ticks);
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            var id = ((TransmutingPage) getPage()).recipe();
            var holder = recipes.byKey(ResourceKey.create(Registries.RECIPE, id));
            if (holder == null || !(holder.value() instanceof TransmutingRecipe recipe)) {
                renderTitle(graphics, new BookTextHolder(Component.translatable("hexical.guide.missing_transmuting_recipe", id)),
                    false, CENTER, 27);
                return;
            }

            long elapsed = level.getGameTime() / 20;
            var options = recipe.input().display().resolveForStacks(SlotDisplayContext.fromLevel(level));
            if (!options.isEmpty()) draw(graphics, options.get((int) (elapsed % options.size())), CENTER - 8, 19, mouseX, mouseY);

            int rows = (recipe.output().size() + OUTPUTS_PER_ROW - 1) / OUTPUTS_PER_ROW;
            int start = (int) ((elapsed / 3) % rows) * OUTPUTS_PER_ROW;
            int count = Math.min(OUTPUTS_PER_ROW, recipe.output().size() - start);
            for (int i = 0; i < count; i++) {
                draw(graphics, recipe.output().get(start + i).create(), CENTER - 10 * count + 20 * i, 40, mouseX, mouseY);
            }
            draw(graphics, new ItemStack(HexItems.AMETHYST_DUST.get()), 6, 61, mouseX, mouseY);
            double dust = (double) recipe.cost() / MediaConstants.DUST_UNIT;
            var label = dust > 0 ? Component.translatable("hexical.recipe.media_cost", dust)
                : dust < 0 ? Component.translatable("hexical.recipe.media_yield", -dust)
                : Component.translatable("hexical.recipe.media_free");
            renderBookTextHolder(graphics, new BookTextHolder(label.withColor(ItemMediaHolder.HEX_COLOR.getValue())),
                26, 66, BookEntryScreen.PAGE_WIDTH - 26, 10);
        }

        private void draw(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
            graphics.item(stack, x, y);
            graphics.itemDecorations(Minecraft.getInstance().font, stack, x, y);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) parentScreen.setTooltipStack(stack);
        }
    }
}
