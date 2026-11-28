package miyucomics.hexical.feature.effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class VisualParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, HexicalMain.MOD_ID);
    public static final Supplier<ParticleType<Sparkle>> SPARKLE = TYPES.register("sparkle",
        () -> type(Sparkle.CODEC, Sparkle.WIRE));
    public static final Supplier<ParticleType<Zap>> ZAP = TYPES.register("zap",
        () -> type(Zap.CODEC, Zap.WIRE));
    public static final Supplier<SimpleParticleType> CONFETTI = TYPES.register("confetti",
        () -> new SimpleParticleType(false));

    private VisualParticles() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent event) ->
            event.registrar("1").playToClient(ConfettiBurst.TYPE, ConfettiBurst.CODEC));
    }

    private static <T extends ParticleOptions> ParticleType<T> type(MapCodec<T> persistent,
            StreamCodec<RegistryFriendlyByteBuf, T> wire) {
        return new ParticleType<>(false) {
            @Override public MapCodec<T> codec() { return persistent; }
            @Override public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() { return wire; }
        };
    }

    public record Sparkle(Vec3 color, int lifetime) implements ParticleOptions {
        static final MapCodec<Sparkle> CODEC = RecordCodecBuilder.mapCodec(map -> map.group(
            Vec3.CODEC.fieldOf("color").forGetter(Sparkle::color),
            Codec.intRange(0, 100).fieldOf("lifetime").forGetter(Sparkle::lifetime)
        ).apply(map, Sparkle::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Sparkle> WIRE = StreamCodec.composite(
            Vec3.STREAM_CODEC, Sparkle::color, ByteBufCodecs.VAR_INT, Sparkle::lifetime, Sparkle::new);

        @Override public ParticleType<Sparkle> getType() { return SPARKLE.get(); }
    }

    public record Zap(Vec3 offset, Vec3 color) implements ParticleOptions {
        static final MapCodec<Zap> CODEC = RecordCodecBuilder.mapCodec(map -> map.group(
            Vec3.CODEC.fieldOf("offset").forGetter(Zap::offset),
            Vec3.CODEC.fieldOf("color").forGetter(Zap::color)
        ).apply(map, Zap::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Zap> WIRE = StreamCodec.composite(
            Vec3.STREAM_CODEC, Zap::offset, Vec3.STREAM_CODEC, Zap::color, Zap::new);

        @Override public ParticleType<Zap> getType() { return ZAP.get(); }
    }
}
