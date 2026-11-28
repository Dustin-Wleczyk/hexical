package miyucomics.hexical.feature.curio;

import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.common.lib.HexSounds;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

public class CurioItem extends Item {
    protected CurioItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public void onCharmCast(ServerPlayer player, ItemStack stack, InteractionHand hand, List<Iota> result) {
        player.swing(hand, SwingAnimation.DEFAULT, true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            HexSounds.CAST_HERMES.value(), SoundSource.MASTER, 0.25f, 1f);
    }
}
