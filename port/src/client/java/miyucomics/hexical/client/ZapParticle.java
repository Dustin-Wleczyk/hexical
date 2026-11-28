package miyucomics.hexical.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import miyucomics.hexical.feature.effects.VisualParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class ZapParticle extends SingleQuadParticle {
    static final ParticleRenderType TYPE = new ParticleRenderType("hexical:zap", "HZ");
    private final SpriteSet sprites;
    private final Vec3 middle;
    private final AABB bounds;
    private final Quaternionf orientation;

    ZapParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, VisualParticles.Zap options) {
        super(level, x, y, z, sprites.get(0, 1));
        this.sprites = sprites;
        this.lifetime = 10;
        this.hasPhysics = false;
        var origin = new Vec3(x, y, z);
        var offset = options.offset();
        this.middle = origin.add(offset.scale(0.5));
        this.bounds = new AABB(origin, origin.add(offset)).inflate(1);
        this.quadSize = (float) (offset.length() * 0.5);
        this.orientation = new Quaternionf().rotationTo(new Vector3f(1, 0, 0), offset.normalize().toVector3f())
            .rotateX(random.nextFloat() * Mth.TWO_PI);
        var color = options.color();
        setColor((float) Mth.clamp(color.x, 0, 1), (float) Mth.clamp(color.y, 0, 1), (float) Mth.clamp(color.z, 0, 1));
    }

    @Override public void tick() {
        super.tick();
        setSpriteFromAge(sprites);
    }

    @Override public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        var at = middle.subtract(camera.position());
        extractRotatedQuad(state, orientation, (float) at.x, (float) at.y, (float) at.z, partialTick);
    }

    @Override public ParticleRenderType getGroup() { return TYPE; }
    @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
    @Override protected int getLightCoords(float partialTick) { return LightCoordsUtil.FULL_BRIGHT; }

    static final class Group extends ParticleGroup<ZapParticle> {
        private final StripState state = new StripState();

        Group(ParticleEngine engine) {
            super(engine);
        }

        @Override
        public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
            for (var particle : particles) {
                if (frustum.isVisible(particle.bounds)) particle.extract(state, camera, partialTick);
            }
            return state;
        }
    }

    private static final class StripState extends QuadParticleRenderState {
        @Override
        protected void renderRotatedQuad(VertexConsumer buffer, float x, float y, float z,
                float qx, float qy, float qz, float qw, float halfLength,
                float u0, float u1, float v0, float v1, int color, int light) {
            var rotation = new Quaternionf(qx, qy, qz, qw);
            var along = new Vector3f(halfLength, 0, 0).rotate(rotation);
            var across = new Vector3f(0, 1, 0).rotate(rotation);
            var center = new Vector3f(x, y, z);
            var a = new Vector3f(center).sub(along).sub(across);
            var b = new Vector3f(center).sub(along).add(across);
            var c = new Vector3f(center).add(along).add(across);
            var d = new Vector3f(center).add(along).sub(across);
            vertex(buffer, a, u0, v1, color, light);
            vertex(buffer, b, u0, v0, color, light);
            vertex(buffer, c, u1, v0, color, light);
            vertex(buffer, d, u1, v1, color, light);
            vertex(buffer, d, u1, v1, color, light);
            vertex(buffer, c, u1, v0, color, light);
            vertex(buffer, b, u0, v0, color, light);
            vertex(buffer, a, u0, v1, color, light);
        }

        private static void vertex(VertexConsumer buffer, Vector3f point, float u, float v, int color, int light) {
            buffer.addVertex(point.x, point.y, point.z).setUv(u, v).setColor(color).setLight(light);
        }
    }
}
