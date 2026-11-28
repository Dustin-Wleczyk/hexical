package miyucomics.hexical.feature.shader;

import io.netty.buffer.ByteBuf;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ByIdMap;
import org.jetbrains.annotations.Nullable;

public record ShaderSelection(Effect effect) implements CustomPacketPayload {
    public static final Type<ShaderSelection> TYPE = new Type<>(HexicalMain.id("shader"));
    public static final StreamCodec<ByteBuf, ShaderSelection> CODEC = ByteBufCodecs.idMapper(
        ByIdMap.continuous(Effect::ordinal, Effect.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Effect::ordinal)
        .map(ShaderSelection::new, ShaderSelection::effect);

    @Override public Type<ShaderSelection> type() { return TYPE; }

    public enum Effect {
        CLEAR(null),
        OWL(HexicalMain.id("night_vision")),
        LINES(HexicalMain.id("outlines_only")),
        TV(HexicalMain.id("television")),
        MEDIA(HexicalMain.id("media")),
        SPIDER(Identifier.withDefaultNamespace("spider"));

        private final @Nullable Identifier chain;

        Effect(@Nullable Identifier chain) {
            this.chain = chain;
        }

        public @Nullable Identifier chain() { return chain; }
    }
}
