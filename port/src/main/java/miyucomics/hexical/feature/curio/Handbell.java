package miyucomics.hexical.feature.curio;

import at.petrak.hexcasting.api.casting.iota.Iota;
import java.util.List;
import miyucomics.hexical.HexicalMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Handbell extends CurioItem {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID);
    public static final java.util.function.Supplier<Handbell> ITEM = ITEMS.registerItem("curio_handbell", Handbell::new);
    private static final java.util.function.Supplier<SoundEvent> CHIME = SOUNDS.register("handbell_chimes", SoundEvent::createVariableRangeEvent);

    private Handbell(Properties properties) { super(properties); }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        SOUNDS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent event) ->
            event.registrar("1").playToClient(HandbellRing.TYPE, HandbellRing.CODEC));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server && server.isAlive() && !server.isSpectator()) ring(server, hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onCharmCast(ServerPlayer player, ItemStack stack, InteractionHand hand, List<Iota> result) {
        ring(player, hand);
    }

    public static void ring(ServerPlayer player, InteractionHand hand) {
        var level = player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), CHIME.get(), SoundSource.MASTER,
            1f, 0.8f + level.getRandom().nextFloat() * 0.3f);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HandbellRing(player.getUUID(), hand));
    }
}
