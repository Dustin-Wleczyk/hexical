package miyucomics.hexical.client;

import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.curio.Curios;
import miyucomics.hexical.feature.curio.Handbell;
import miyucomics.hexical.feature.evocation.Evocation;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;

final class PalClientIntegration {
    private static final Identifier EVOCATION = HexicalMain.id("evocation");
    private static final Identifier HANDBELL = HexicalMain.id("handbell");
    private static final Identifier FLUTE = HexicalMain.id("flute");

    private PalClientIntegration() {}

    static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(EVOCATION, PalPoses.EVOCATION_PRIORITY,
                avatar -> new PalPoses.EvocationLayer(() -> avatar instanceof Player player && Evocation.isActive(player),
                        () -> (int) avatar.level().getGameTime()));
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(FLUTE, PalPoses.FLUTE_PRIORITY,
                avatar -> new PalPoses.FluteLayer(hand -> avatar.getItemInHand(hand).is(Curios.FLUTE.get()),
                        avatar::getMainArm, () -> (int) avatar.level().getGameTime()));
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(HANDBELL, PalPoses.HANDBELL_PRIORITY,
                avatar -> new PalPoses.HandbellLayer(hand -> avatar.getItemInHand(hand).is(Handbell.ITEM.get()),
                        avatar::getMainArm, () -> (int) avatar.level().getGameTime()));
    }

    static boolean ring(Avatar player, InteractionHand hand) {
        return PlayerAnimationAccess.getPlayerAnimationLayer(player, HANDBELL) instanceof PalPoses.HandbellLayer layer
                && layer.ring(hand);
    }
}
