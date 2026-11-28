package miyucomics.hexical.feature.curio;

import at.petrak.hexcasting.api.casting.iota.DoubleIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.common.msgs.MsgBeepS2C;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class FluteCurio extends CurioItem {
    FluteCurio(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) {
            int note = Mth.floor((Mth.clamp(player.getXRot(), -40f, 40f) / -80f + 0.5f) * 25f);
            play(server, hand, note);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onCharmCast(ServerPlayer player, ItemStack stack, InteractionHand hand, List<Iota> result) {
        if (result.isEmpty() || !(result.getLast() instanceof DoubleIota tone)) return;
        double value = tone.getDouble();
        int note = (int) Math.round(value);
        if (value < 0 || value > 24 || Math.abs(value - note) > DoubleIota.TOLERANCE) return;
        play(player, hand, (int) value);
    }

    private static void play(ServerPlayer player, InteractionHand hand, int note) {
        double pitch = Math.toRadians(-player.getXRot() + 90);
        double yaw = Math.toRadians(-player.getYHeadRot());
        double cos = Math.cos(pitch);
        var up = new Vec3(Math.sin(yaw) * cos, Math.sin(pitch), Math.cos(yaw) * cos);
        var at = player.getEyePosition().add(player.getLookAngle().cross(up)
            .scale(hand == InteractionHand.MAIN_HAND ? 0.6 : -0.6));
        var level = player.level();
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 128,
            new MsgBeepS2C(at, note, NoteBlockInstrument.FLUTE));
        level.gameEvent(GameEvent.NOTE_BLOCK_PLAY, at, GameEvent.Context.of((Entity) null));
    }
}
