package miyucomics.hexical.feature.spike

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.core.Direction
import net.minecraft.resources.Identifier
import net.minecraft.util.LightCoordsUtil
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.EntityRenderersEvent

@EventBusSubscriber(modid = "hexical", value = [Dist.CLIENT])
internal class SpikeRenderer(context: EntityRendererProvider.Context) : EntityRenderer<Spike, SpikeRenderer.State>(context) {
    override fun createRenderState() = State()

    override fun extractRenderState(entity: Spike, state: State, partialTick: Float) {
        super.extractRenderState(entity, state, partialTick)
        state.face = entity.face
        state.stage = (entity.animationProgress() * TEXTURES.lastIndex).toInt()
    }

    override fun submit(state: State, pose: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        pose.pushPose()
        pose.rotate(state.face.rotation)
        val vertical = state.face.stepY.toDouble()
        pose.translate(-0.5, -0.5 + vertical / 2, -1.0 + vertical * vertical / 2)
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TEXTURES[state.stage], false)) { matrix, buffer ->
            quad(matrix, buffer, 1f, 0f)
            quad(matrix, buffer, 0f, 1f)
        }
        pose.popPose()
        super.submit(state, pose, collector, camera)
    }

    private fun quad(pose: PoseStack.Pose, buffer: VertexConsumer, front: Float, back: Float) {
        vertex(pose, buffer, front, 1f, 0f, 0f, 0f)
        vertex(pose, buffer, front, 0f, 0f, 0f, 1f)
        vertex(pose, buffer, back, 0f, 1f, 1f, 1f)
        vertex(pose, buffer, back, 1f, 1f, 1f, 0f)
    }

    private fun vertex(pose: PoseStack.Pose, buffer: VertexConsumer, x: Float, y: Float, z: Float, u: Float, v: Float) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f)
    }

    class State : EntityRenderState() {
        var face = Direction.DOWN
        var stage = 0
    }

    companion object {
        private val TEXTURES = listOf("small_amethyst_bud", "medium_amethyst_bud", "large_amethyst_bud", "amethyst_cluster")
            .map { Identifier.withDefaultNamespace("textures/block/$it.png") }

        @JvmStatic
        @SubscribeEvent
        fun register(event: EntityRenderersEvent.RegisterRenderers) {
            event.registerEntityRenderer(ConjureSpike.type.get(), ::SpikeRenderer)
        }
    }
}
