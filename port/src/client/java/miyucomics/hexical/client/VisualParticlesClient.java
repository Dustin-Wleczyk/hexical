package miyucomics.hexical.client;

import kotlin.random.Random;
import kotlin.random.RandomKt;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.effects.ConfettiBurst;
import miyucomics.hexical.feature.effects.VisualParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.joml.Quaternionf;

@EventBusSubscriber(modid = HexicalMain.MOD_ID, value = Dist.CLIENT)
final class VisualParticlesClient {
    private VisualParticlesClient() {}

    @SubscribeEvent
    static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(VisualParticles.SPARKLE.get(), sprites ->
            (options, level, x, y, z, dx, dy, dz, random) -> new Sparkle(level, x, y, z, sprites, options));
        event.registerSpriteSet(VisualParticles.CONFETTI.get(), sprites ->
            (options, level, x, y, z, dx, dy, dz, random) -> new Confetti(level, x, y, z, dx, dy, dz, sprites));
        event.registerSpriteSet(VisualParticles.ZAP.get(), sprites ->
            (options, level, x, y, z, dx, dy, dz, random) -> options.offset().lengthSqr() < 0.01
                ? null : new ZapParticle(level, x, y, z, sprites, options));
    }

    @SubscribeEvent
    static void registerGroups(RegisterParticleGroupsEvent event) {
        event.register(ZapParticle.TYPE, ZapParticle.Group::new);
    }

    @SubscribeEvent
    static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(ConfettiBurst.TYPE, (packet, context) -> {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            var origin = packet.origin();
            level.playLocalSound(origin.x, origin.y, origin.z, SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.MASTER, 1f, 1f, true);
            Random random = RandomKt.Random(packet.seed());
            for (int index = 0; index < 100; index++) {
                Vec3 velocity = confettiVelocity(random, packet);
                level.addParticle(VisualParticles.CONFETTI.get(), origin.x, origin.y, origin.z,
                    velocity.x, velocity.y, velocity.z);
            }
        });
    }

    private static Vec3 confettiVelocity(Random random, ConfettiBurst burst) {
        var direction = burst.direction();
        if (direction.equals(Vec3.ZERO)) {
            return Vec3.directionFromRotation(random.nextFloat() * 180f - 90f, random.nextFloat() * 360f)
                .scale(burst.speed());
        }
        return direction.add(jitter(random), jitter(random), jitter(random))
            .scale((random.nextFloat() * 0.25 + 0.75) * burst.speed());
    }

    private static double jitter(Random random) {
        return (random.nextDouble() * 2 - 1) / 5;
    }

    private static final class Sparkle extends SingleQuadParticle {
        private final SpriteSet sprites;

        Sparkle(ClientLevel level, double x, double y, double z, SpriteSet sprites, VisualParticles.Sparkle options) {
            super(level, x, y, z, sprites.get(0, 1));
            this.sprites = sprites;
            this.lifetime = options.lifetime();
            quadSize *= 2.5f;
            var color = options.color();
            setColor((float) Mth.clamp(color.x, 0, 1), (float) Mth.clamp(color.y, 0, 1), (float) Mth.clamp(color.z, 0, 1));
            if (lifetime == 0) remove();
        }

        @Override public void tick() {
            super.tick();
            setSpriteFromAge(sprites);
        }

        @Override protected Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        @Override protected int getLightCoords(float partialTick) {
            return LightCoordsUtil.pack(15, LightCoordsUtil.sky(super.getLightCoords(partialTick)));
        }

    }

    private static final class Confetti extends SingleQuadParticle {
        private static final NoiseStack X = noise(58637214);
        private static final NoiseStack Z = noise(823917);
        private static final NoiseStack YAW = noise(28943157);
        private static final NoiseStack ROLL = noise(80085);
        private static final NoiseStack PITCH = noise(49715286);

        private final double sample;
        private float pitch;
        private float yaw;
        private float oldPitch;
        private float oldYaw;
        private float deltaPitch;
        private float deltaYaw;
        private float deltaRoll;

        Confetti(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
            super(level, x, y, z, sprites.get(level.getRandom()));
            sample = random.nextDouble();
            setParticleSpeed(dx, dy, dz);
            setSize(0.001f, 0.001f);
            gravity = 0.2f;
            friction = 0.9f;
            lifetime = 300 + random.nextInt(400);
            quadSize *= 1.25f;
            oldYaw = yaw = random.nextFloat() * Mth.TWO_PI;
            oldPitch = pitch = random.nextFloat() * Mth.TWO_PI;
            oRoll = roll = random.nextFloat() * Mth.TWO_PI;
        }

        @Override public void tick() {
            xd += X.get(sample, age) / 100;
            zd += Z.get(sample, age) / 100;
            oldYaw = yaw;
            oldPitch = pitch;
            oRoll = roll;
            if (onGround || (age != 0 && x == xo && y == yo && z == zo)) {
                age = Math.max(age, lifetime - 20);
            } else {
                deltaYaw += YAW.get(sample, age) / 10;
                deltaRoll += ROLL.get(sample, age) / 10;
                deltaPitch += PITCH.get(sample, age) / 10;
                yaw += deltaYaw;
                pitch += deltaPitch;
                roll += deltaRoll;
            }
            deltaYaw *= 0.98f;
            deltaRoll *= 0.98f;
            deltaPitch *= 0.98f;
            super.tick();
        }

        @Override public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
            var rotation = new Quaternionf().rotateZ(Mth.lerp(partialTick, oRoll, roll))
                .rotateY(Mth.lerp(partialTick, oldYaw, yaw)).rotateX(Mth.lerp(partialTick, oldPitch, pitch));
            extractRotatedQuad(state, camera, rotation, partialTick);
            extractRotatedQuad(state, camera, rotation.rotateY(Mth.PI), partialTick);
        }

        @Override protected Layer getLayer() {
            return Layer.TRANSLUCENT;
        }

        private static NoiseStack noise(long seed) {
            var source = RandomSource.create(seed);
            var stack = NoiseStack.builder();
            for (int octave : new int[] { -7, -2, -1, 0, 1, 2 }) {
                double frequency = Math.scalb(1.0, octave);
                stack.add(new SimplexNoise(source, true), frequency, (float) (0.125 / frequency));
            }
            return stack.build();
        }
    }
}
