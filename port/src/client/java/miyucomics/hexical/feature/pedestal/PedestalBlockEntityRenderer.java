package miyucomics.hexical.feature.pedestal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import miyucomics.hexical.HexicalMain;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
public final class PedestalBlockEntityRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalBlockEntityRenderer.State> {
    private final ItemModelResolver models;

    private PedestalBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        models = context.itemModelResolver();
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PedestalBlock.ENTITY.get(), PedestalBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(PedestalBlock.CARPET_ENTITY.get(), PedestalBlockEntityRenderer::new);
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemClusterRenderState cluster = new ItemClusterRenderState();
        private Vec3 offset = Vec3.ZERO;
        private float spin;
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(PedestalBlockEntity pedestal, State state, float tickDelta,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(pedestal, state, tickDelta, camera, overlay);
        var item = pedestal.held();
        var level = pedestal.getLevel();
        state.cluster.item.clear();
        if (level == null || item.isEmpty()) return;
        var facing = pedestal.getBlockState().getValue(BlockStateProperties.FACING);
        state.offset = facing.getUnitVec3().scale(PedestalBlock.DISPLAY_HEIGHT);
        state.spin = (level.getGameTime() % 90 + tickDelta) * 4;
        state.lightCoords = LightCoordsUtil.getLightCoords(level, pedestal.getBlockPos().relative(facing));
        state.cluster.count = ItemClusterRenderState.getRenderedAmount(item.getCount());
        state.cluster.seed = ItemClusterRenderState.getSeedForItemStack(item);
        state.cluster.shouldSpread = IClientItemExtensions.of(item).shouldSpreadAsEntity(item);
        models.updateForTopItem(state.cluster.item, item, ItemDisplayContext.GROUND, level, null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.cluster.item.isEmpty()) return;
        pose.pushPose();
        pose.translate(state.offset.x + 0.5, state.offset.y + 0.35, state.offset.z + 0.5);
        pose.rotate(Axis.YP.rotationDegrees(state.spin));
        var random = RandomSource.create(state.cluster.seed);
        ItemEntityRenderer.submitMultipleFromCount(pose, collector, state.lightCoords, state.cluster, random);
        pose.popPose();
    }
}
