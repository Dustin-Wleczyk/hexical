package miyucomics.hexical.feature.dyeing;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record DyeFamilyCatalog(boolean reset, Map<Identifier, Family> families) implements CustomPacketPayload {
    public static final int BATCH_SIZE = 64;
    public static final Type<DyeFamilyCatalog> TYPE = new Type<>(HexicalMain.id("dye_families"));
    public static final StreamCodec<ByteBuf, DyeFamilyCatalog> CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, DyeFamilyCatalog::reset,
        ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, Family.CODEC, BATCH_SIZE), DyeFamilyCatalog::families,
        DyeFamilyCatalog::new
    );

    public DyeFamilyCatalog {
        families = Map.copyOf(families);
    }

    @Override
    public Type<DyeFamilyCatalog> type() {
        return TYPE;
    }

    public record Family(boolean blocks, Map<String, Identifier> members) {
        private static final StreamCodec<ByteBuf, Family> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Family::blocks,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(16), Identifier.STREAM_CODEC, DyeOption.values().length),
            Family::members, Family::new
        );

        public Family {
            members = Map.copyOf(members);
        }
    }
}
