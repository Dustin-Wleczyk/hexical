package miyucomics.hexical.feature.lesser_sentinel;

import at.petrak.hexcasting.client.ClientTickCounter;
import at.petrak.hexcasting.forge.casting.CastingPlayerData;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import miyucomics.hexical.HexicalMain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.Connection;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class LesserSentinelRenderer {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
        .withLocation(HexicalMain.id("pipeline/lesser_sentinel"))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .build();
    private static final RenderType TYPE = RenderType.create("hexical_lesser_sentinel",
        RenderSetup.builder(PIPELINE).createRenderSetup());
    private static final ContextKey<Frame> STATE = new ContextKey<>(HexicalMain.id("lesser_sentinels"));
    private static final float RADIUS = 0.25f;
    private static final float HALF_THICKNESS = 0.025f;
    private static WeakReference<Connection> connection = new WeakReference<>(null);
    private static LesserSentinelSync current;

    private record Vertex(float x, float y) {}
    private record Frame(Vec3 camera, Quaternionfc facing, List<Vec3> marks, int[][] colors) {}
    private static final List<Vertex> RING = ring();

    private LesserSentinelRenderer() {}

    @SubscribeEvent
    static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(LesserSentinelSync.TYPE, (packet, context) -> {
            connection = new WeakReference<>(context.connection());
            current = packet;
        });
    }

    @SubscribeEvent
    static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PIPELINE);
    }

    @SubscribeEvent
    static void extract(ExtractLevelRenderStateEvent event) {
        var client = Minecraft.getInstance();
        var listener = client.getConnection();
        var snapshot = current;
        if (client.player == null || listener == null || connection.get() != listener.getConnection()
            || snapshot == null || !snapshot.dimension().equals(event.getLevel().dimension().identifier())
            || snapshot.marks().isEmpty()) {
            event.getRenderState().setRenderData(STATE, null);
            return;
        }
        var pigment = CastingPlayerData.getPigment(client.player).getColorProvider();
        float time = ClientTickCounter.getTotal();
        var marks = snapshot.marks();
        int[][] colors = new int[marks.size()][RING.size()];
        for (int i = 0; i < marks.size(); i++) {
            for (int j = 0; j < RING.size(); j++) {
                var vertex = RING.get(j);
                colors[i][j] = pigment.getColor(time, marks.get(i).add(vertex.x * 2, vertex.y * 2, 0));
            }
        }
        var camera = event.getCamera();
        event.getRenderState().setRenderData(STATE,
            new Frame(camera.position(), new Quaternionf(camera.rotation()), marks, colors));
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        var state = event.getLevelRenderState().getRenderData(STATE);
        if (state == null) return;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), TYPE, (pose, buffer) -> {
            var offset = new Vector3f();
            for (int i = 0; i < state.marks.size(); i++) {
                var center = state.marks.get(i).subtract(state.camera);
                for (int j = 0; j < RING.size(); j++) {
                    var vertex = RING.get(j);
                    state.facing.transform(offset.set(vertex.x, vertex.y, 0));
                    buffer.addVertex(pose.pose(), (float) center.x + offset.x, (float) center.y + offset.y,
                        (float) center.z + offset.z).setColor(state.colors[i][j]);
                }
            }
        });
    }

    private static List<Vertex> ring() {
        var vertices = new ArrayList<Vertex>(24);
        for (int side = 0; side < 6; side++) {
            double start = side * Math.PI / 3;
            double end = (side + 1) * Math.PI / 3;
            vertices.add(vertex(start, RADIUS - HALF_THICKNESS));
            vertices.add(vertex(end, RADIUS - HALF_THICKNESS));
            vertices.add(vertex(end, RADIUS + HALF_THICKNESS));
            vertices.add(vertex(start, RADIUS + HALF_THICKNESS));
        }
        return List.copyOf(vertices);
    }

    private static Vertex vertex(double angle, float radius) {
        return new Vertex((float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius);
    }
}
