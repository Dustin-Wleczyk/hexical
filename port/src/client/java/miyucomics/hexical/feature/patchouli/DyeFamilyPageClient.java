package miyucomics.hexical.feature.patchouli;

import com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryScreen;
import com.klikli_dev.modonomicon.client.render.page.BookTextPageRenderer;
import com.klikli_dev.modonomicon.client.render.page.PageRendererRegistry;
import com.klikli_dev.modonomicon.client.render.state.pip.GuiMultiblockRenderState;
import com.klikli_dev.modonomicon.multiblock.SparseMultiblock;
import com.klikli_dev.modonomicon.multiblock.matcher.BlockStateMatcher;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.dyeing.DyeFamilyCatalog;
import miyucomics.hexical.feature.dyeing.DyeOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.joml.Vector2f;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
public final class DyeFamilyPageClient {
    private static final Map<Identifier, DyeFamilyCatalog.Family> CATALOG = new HashMap<>();

    private DyeFamilyPageClient() {}

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("modonomicon")) event.enqueueWork(Renderer::register);
    }

    @SubscribeEvent
    static void receive(RegisterClientPayloadHandlersEvent event) {
        event.register(DyeFamilyCatalog.TYPE, (packet, context) -> {
            if (packet.reset()) CATALOG.clear();
            CATALOG.putAll(packet.families());
        });
    }

    @SubscribeEvent
    static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        CATALOG.clear();
    }

    private static final class Renderer extends BookTextPageRenderer {
        private static final int COLUMNS = 5;
        private static final int CELL = 18;
        private static final int LEFT = (BookEntryScreen.PAGE_WIDTH - COLUMNS * CELL) / 2;
        private static final int TOP = 8;
        private final Map<Block, SparseMultiblock> previews = new HashMap<>();

        Renderer(DyeFamilyPage page) { super(page); }

        static void register() {
            PageRendererRegistry.registerPageRenderer(DyeFamilyPage.ID, page -> new Renderer((DyeFamilyPage) page));
        }

        @Override
        public int getTextY() {
            var family = CATALOG.get(((DyeFamilyPage) getPage()).family());
            int size = family == null ? 0 : family.members().size();
            return TOP + ((size + COLUMNS - 1) / COLUMNS) * CELL + 4;
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float ticks) {
            super.render(graphics, mouseX, mouseY, ticks);
            var family = CATALOG.get(((DyeFamilyPage) getPage()).family());
            if (family == null) return;
            int index = 0;
            for (var dye : DyeOption.values()) {
                var id = family.members().get(dye.getKey());
                if (id == null) continue;
                int x = LEFT + (index % COLUMNS) * CELL;
                int y = TOP + (index++ / COLUMNS) * CELL;
                boolean hovered = mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
                if (family.blocks()) {
                    BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> {
                        if (block.asItem() != Items.AIR) drawItem(graphics, new ItemStack(block), x, y, hovered);
                        else drawBlock(graphics, block, x, y, hovered);
                    });
                } else {
                    BuiltInRegistries.ITEM.getOptional(id).ifPresent(item ->
                        drawItem(graphics, new ItemStack(item), x, y, hovered));
                }
            }
        }

        private void drawItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, boolean hovered) {
            graphics.item(stack, x, y);
            if (hovered) parentScreen.setTooltipStack(stack);
        }

        private void drawBlock(GuiGraphicsExtractor graphics, Block block, int x, int y, boolean hovered) {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            var preview = previews.computeIfAbsent(block, key -> {
                var state = key.defaultBlockState();
                return new SparseMultiblock(Map.of(BlockPos.ZERO, new BlockStateMatcher(state, state)));
            });
            var simulation = preview.simulate(level, BlockPos.ZERO, Rotation.NONE, false, false);
            var top = graphics.pose().transformPosition(new Vector2f(x, y));
            var bottom = graphics.pose().transformPosition(new Vector2f(x + 16, y + 16));
            graphics.submitPictureInPictureRenderState(new GuiMultiblockRenderState(preview, simulation.getSecond(),
                preview.getSize(), 0f, Rotation.NONE, null, new HashMap<>(), new HashSet<>(), RandomSource.create(0),
                (int) top.x, (int) top.y, (int) bottom.x, (int) bottom.y, 10f, graphics.peekScissorStack()));
            if (hovered) parentScreen.setTooltip(List.of(Component.translatable(block.getDescriptionId())));
        }
    }
}
