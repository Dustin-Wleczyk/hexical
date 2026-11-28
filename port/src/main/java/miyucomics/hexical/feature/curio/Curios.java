package miyucomics.hexical.feature.curio;

import at.petrak.hexcasting.api.casting.iota.Iota;
import java.util.List;
import java.util.function.Supplier;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.evocation.Evocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Curios {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);

    public static final Supplier<CompassCurio> COMPASS = ITEMS.registerItem("curio_compass", CompassCurio::new);
    public static final Supplier<FluteCurio> FLUTE = ITEMS.registerItem("curio_flute", FluteCurio::new);
    public static final Supplier<CurioItem> STAFF = ITEMS.registerItem("curio_staff", properties -> new CurioItem(properties) {
        @Override
        public void onCharmCast(ServerPlayer player, ItemStack stack, InteractionHand hand, List<Iota> result) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), Evocation.magicWoosh(), SoundSource.PLAYERS, 1f, 1f);
        }
    });

    private static final List<String> DECORATIVE = List.of("bismuth", "clover", "conch", "cube", "heart", "interlock",
        "key", "charm", "strange", "beauty", "truth", "up", "down");

    private Curios() {}

    public static void register(IEventBus bus) {
        for (String name : DECORATIVE) ITEMS.registerItem("curio_" + name, CurioItem::new);
        ITEMS.register(bus);
        CompassCurio.register(bus);
    }
}
