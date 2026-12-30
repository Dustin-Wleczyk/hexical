package miyucomics.hexical.feature.media_jar;

import at.petrak.hexcasting.api.client.ScryingLensOverlayRegistry;
import at.petrak.hexcasting.api.misc.MediaConstants;
import at.petrak.hexcasting.common.lib.HexItems;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Pair;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.serialization.MapCodec;
import java.text.NumberFormat;
import java.util.function.Consumer;
import miyucomics.hexical.HexicalMain;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class MediaJarFluidRenderer implements BlockEntityRenderer<MediaJarBlockEntity, MediaJarFluidRenderer.State> {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withLocation(HexicalMain.id("pipeline/media_jar"))
        .withVertexShader(HexicalMain.id("core/media_jar"))
        .withFragmentShader(HexicalMain.id("core/media_jar"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .build();
    private static final RenderType TYPE = RenderType.create("hexical_media_jar",
        RenderSetup.builder(PIPELINE).withTexture("Sampler0", HexicalMain.id("textures/misc/perlin.png")).createRenderSetup());
    private static final float HALF_WIDTH = .25f;
    private static final float BOTTOM = 1f / 16;
    private static final float MAX_HEIGHT = 12f / 16;

    @SubscribeEvent
    static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PIPELINE);
    }

    @SubscribeEvent
    static void registerBlock(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MediaJarBlock.ENTITY.get(), context -> new MediaJarFluidRenderer());
    }

    @SubscribeEvent
    static void registerItem(RegisterSpecialModelRendererEvent event) {
        event.register(HexicalMain.id("media_jar_fluid"), FluidItem.Unbaked.CODEC);
    }

    @SubscribeEvent
    static void registerAnimatedItem(RegisterItemModelsEvent event) {
        event.register(HexicalMain.id("animated_media_jar"), AnimatedItem.CODEC);
    }

    @SubscribeEvent
    static void registerLens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ScryingLensOverlayRegistry.addDisplayer(MediaJarBlock.BLOCK.get(),
            (lines, state, pos, player, world, face) -> {
                if (world.getBlockEntity(pos) instanceof MediaJarBlockEntity jar) {
                    var amount = NumberFormat.getNumberInstance().format((double) jar.getMedia() / MediaConstants.DUST_UNIT);
                    lines.add(Pair.of(new ItemStack(HexItems.AMETHYST_DUST.get()),
                        Component.translatable("hexcasting.tooltip.media", amount)));
                }
            }));
    }

    static final class State extends BlockEntityRenderState {
        private float height;
        private Vector3fc offset;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MediaJarBlockEntity jar, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(jar, state, partialTicks, camera, overlay);
        state.height = height(jar.getMedia());
        state.offset = noiseOffset(jar.getBlockPos());
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        submitFluid(poses, collector, .5f, BOTTOM, state.height, state.offset);
    }

    private static float height(long media) {
        return MAX_HEIGHT * ((float) media / MediaJarBlock.MAX_CAPACITY);
    }

    private static void submitFluid(PoseStack poses, SubmitNodeCollector collector, float center, float bottom,
                                    float height, Vector3fc offset) {
        if (height <= 0) return;
        poses.pushPose();
        poses.translate(center, bottom + height / 2, center);
        var negativeX = new Quaternionf().rotationX((float) (-Math.PI / 2));
        for (Direction face : Direction.values()) {
            boolean horizontal = face.getAxis() == Direction.Axis.Y;
            float halfHeight = horizontal ? HALF_WIDTH : height / 2;
            float depth = horizontal ? height / 2 : HALF_WIDTH;
            poses.pushPose();
            poses.rotate(face.getOpposite().getRotation().mul(negativeX));
            poses.translate(0, 0, -depth);
            collector.submitCustomGeometry(poses, TYPE, (pose, buffer) -> {
                var matrix = pose.pose();
                int widthPixels = (int) (2 * HALF_WIDTH * 255);
                int heightPixels = (int) (2 * halfHeight * 255);
                vertex(buffer, matrix, -HALF_WIDTH, halfHeight, 0, 1, widthPixels, heightPixels, offset);
                vertex(buffer, matrix, HALF_WIDTH, halfHeight, 1, 1, widthPixels, heightPixels, offset);
                vertex(buffer, matrix, HALF_WIDTH, -halfHeight, 1, 0, widthPixels, heightPixels, offset);
                vertex(buffer, matrix, -HALF_WIDTH, -halfHeight, 0, 0, widthPixels, heightPixels, offset);
            });
            poses.popPose();
        }
        poses.popPose();
    }

    private static void vertex(VertexConsumer buffer, Matrix4fc matrix, float x, float y, float u, float v,
                               int width, int height, Vector3fc offset) {
        buffer.addVertex(matrix, x, y, 0).setUv(u, v).setColor(width, height, 0, 0)
            .setNormal(offset.x(), offset.y(), offset.z());
    }

    private static Vector3f noiseOffset(BlockPos pos) {
        int x = pos.getX() ^ (pos.getY() * 0x27d4eb2d);
        int y = pos.getY() ^ (pos.getZ() * 0x165667b1);
        int z = pos.getZ() ^ (x * 0x1b873593);
        return new Vector3f(unsignedFraction((x ^ (x >>> 16)) * 0x85ebca6b),
            unsignedFraction((y ^ (y >>> 13)) * 0xc2b2ae35), unsignedFraction((z ^ (z >>> 16)) * 0x27d4eb2d));
    }

    private static float unsignedFraction(int value) {
        return (float) (Integer.toUnsignedLong(value) * 0x1p-32);
    }

    private static final class FluidItem implements SpecialModelRenderer<Float> {
        private static final Vector3fc ITEM_OFFSET = new Vector3f();

        @Override
        public Float extractArgument(ItemStack stack) {
            return height(MediaJarBlock.ITEM.get().getMedia(stack));
        }

        @Override
        public void submit(Float argument, PoseStack poses, SubmitNodeCollector collector,
                           int light, int overlay, boolean foil, int outline) {
            if (argument != null) submitFluid(poses, collector, 0, BOTTOM - .5f, argument, ITEM_OFFSET);
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            output.accept(new Vector3f(-HALF_WIDTH, BOTTOM - .5f, -HALF_WIDTH));
            output.accept(new Vector3f(HALF_WIDTH, BOTTOM + MAX_HEIGHT - .5f, HALF_WIDTH));
        }

        private record Unbaked() implements SpecialModelRenderer.Unbaked<Float> {
            private static final MapCodec<Unbaked> CODEC = MapCodec.unit(Unbaked::new);

            @Override public FluidItem bake(BakingContext context) { return new FluidItem(); }
            @Override public MapCodec<Unbaked> type() { return CODEC; }
        }
    }

    private record AnimatedItem(ItemModel.Unbaked model) implements ItemModel.Unbaked {
        private static final MapCodec<AnimatedItem> CODEC = ItemModels.CODEC.fieldOf("model")
            .xmap(AnimatedItem::new, AnimatedItem::model);

        @Override public void resolveDependencies(ResolvableModel.Resolver resolver) { model.resolveDependencies(resolver); }
        @Override public MapCodec<AnimatedItem> type() { return CODEC; }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
            var baked = model.bake(context, transform);
            return (output, item, resolver, display, level, owner, seed) -> {
                baked.update(output, item, resolver, display, level, owner, seed);
                if (MediaJarBlock.ITEM.get().getMedia(item) > 0) output.setAnimated();
            };
        }
    }
}
