package miyucomics.hexical.feature.specklike

import at.petrak.hexcasting.api.pigment.FrozenPigment
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.Identifier
import net.minecraft.util.LightCoordsUtil
import net.minecraft.world.phys.Vec3
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.EntityRenderersEvent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

@EventBusSubscriber(modid = "hexical", value = [Dist.CLIENT])
internal class FigureRenderer(context: EntityRendererProvider.Context) : EntityRenderer<Figure, FigureRenderer.State>(context) {
    override fun createRenderState() = State()
    override fun affectedByCulling(entity: Figure) = false

    override fun extractRenderState(entity: Figure, state: State, partialTicks: Float) {
        super.extractRenderState(entity, state, partialTicks)
        state.points = entity.points
        state.pigment = entity.pigment
        state.planar = entity.planar
        state.thickness = entity.thickness
        state.size = entity.size
        state.roll = entity.roll
        state.yaw = entity.getYRot(partialTicks)
        state.pitch = entity.getXRot(partialTicks)
    }

    override fun submit(state: State, pose: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        if (state.points.size >= 2 && state.size > 0 && state.thickness > 0) {
            pose.pushPose()
            pose.translate(0.0, 0.25, 0.0)
            pose.rotateDegrees(Axis.YP, -state.yaw)
            pose.rotateDegrees(Axis.XP, state.pitch)
            pose.rotateDegrees(Axis.ZP, state.roll)
            pose.scale(state.size, state.size, state.size)
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE_TEXTURE)) { matrix, buffer ->
                val pigment = state.pigment.colorProvider
                val origin = Vec3(state.x, state.y, state.z)
                val vertex: (Vec3) -> Unit = { pos ->
                    val sampled = if (state.planar) pos.scale(2.0).add(origin) else pos
                    vertex(matrix, buffer, pos, pigment.getColor(0f, sampled))
                }
                if (state.planar) strand(state.points, state.thickness * 0.05 / state.size, vertex)
                else mesh(state.points, state.thickness * 0.025, vertex)
            }
            pose.popPose()
        }
        super.submit(state, pose, collector, camera)
    }

    private fun strand(points: List<Vec3>, halfWidth: Double, vertex: (Vec3) -> Unit) {
        for (index in 0 until points.lastIndex) {
            val start = points[index]
            val end = points[index + 1]
            val forward = end.subtract(start).normalize()
            if (forward == Vec3.ZERO) continue
            val normal = Vec3(-forward.y, forward.x, 0.0).scale(halfWidth)
            vertex(start.subtract(normal))
            vertex(start.add(normal))
            vertex(end.add(normal))
            vertex(end.subtract(normal))
            if (index == 0) continue

            val previous = start.subtract(points[index - 1]).normalize()
            val angle = atan2(previous.x * forward.y - previous.y * forward.x, previous.dot(forward))
            val segments = ceil(abs(angle) / (2 * PI) * 20).toInt()
            val edge = if (angle < 0) normal else normal.reverse()
            var last = edge
            for (segment in 1..segments) {
                val rad = -angle * segment / segments
                val next = Vec3(edge.x * cos(rad) - edge.y * sin(rad), edge.x * sin(rad) + edge.y * cos(rad), 0.0)
                vertex(start)
                vertex(start)
                vertex(start.add(next))
                vertex(start.add(last))
                last = next
            }
        }
    }

    private fun mesh(points: List<Vec3>, radius: Double, vertex: (Vec3) -> Unit) {
        for (index in 0 until points.lastIndex) {
            val start = points[index]
            val end = points[index + 1]
            val direction = end.subtract(start).normalize()
            if (direction == Vec3.ZERO) continue
            val reference = if (abs(direction.x) > 0.99) Vec3(0.0, 1.0, 0.0) else Vec3(1.0, 0.0, 0.0)
            val tangent = direction.cross(reference).normalize().scale(radius)
            val bitangent = tangent.cross(direction)
            for (side in 0 until 6) {
                val a = side * PI / 3
                val b = (side + 1) * PI / 3
                val first = tangent.scale(cos(a)).add(bitangent.scale(sin(a)))
                val second = tangent.scale(cos(b)).add(bitangent.scale(sin(b)))
                vertex(start.add(first))
                vertex(start.add(second))
                vertex(end.add(second))
                vertex(end.add(first))
            }
        }
    }

    private fun vertex(pose: PoseStack.Pose, buffer: VertexConsumer, point: Vec3, color: Int) {
        buffer.addVertex(pose, point.x.toFloat(), point.y.toFloat(), point.z.toFloat())
            .setColor(color).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f)
    }

    class State : EntityRenderState() {
        var points = emptyList<Vec3>()
        var pigment: FrozenPigment = FrozenPigment.DEFAULT.get()
        var planar = false
        var thickness = 1f
        var size = 1f
        var roll = 0f
        var yaw = 0f
        var pitch = 0f
    }

    companion object {
        private val WHITE_TEXTURE = Identifier.parse("hexcasting:textures/entity/white.png")

        @JvmStatic
        @SubscribeEvent
        fun register(event: EntityRenderersEvent.RegisterRenderers) {
            event.registerEntityRenderer(Figures.strand.get(), ::FigureRenderer)
            event.registerEntityRenderer(Figures.mesh.get(), ::FigureRenderer)
        }
    }
}
