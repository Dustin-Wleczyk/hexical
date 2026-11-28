package miyucomics.hexical.feature.lesser_sentinel;

import at.petrak.hexcasting.api.casting.iota.IotaType;
import io.netty.buffer.ByteBuf;
import java.util.List;
import miyucomics.hexical.HexicalMain;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public record LesserSentinelSync(Identifier dimension, List<Vec3> marks) implements CustomPacketPayload {
    public static final int MAX_MARKS = IotaType.MAX_SERIALIZATION_TOTAL;
    public static final Type<LesserSentinelSync> TYPE = new Type<>(HexicalMain.id("lesser_sentinels"));
    public static final StreamCodec<ByteBuf, LesserSentinelSync> CODEC = StreamCodec.composite(
        Identifier.STREAM_CODEC, LesserSentinelSync::dimension,
        Vec3.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_MARKS)), LesserSentinelSync::marks,
        LesserSentinelSync::new
    );

    public LesserSentinelSync {
        marks = List.copyOf(marks);
    }

    @Override
    public Type<LesserSentinelSync> type() {
        return TYPE;
    }
}
