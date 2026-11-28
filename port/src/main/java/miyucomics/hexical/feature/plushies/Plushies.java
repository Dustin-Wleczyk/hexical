package miyucomics.hexical.feature.plushies;

import java.util.List;
import java.util.function.Supplier;
import miyucomics.hexical.HexicalMain;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Plushies {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);
    private static final List<String> NAMES = List.of("hexxy", "irissy", "trixxy", "pentxxy", "quadxxy", "thothy", "flexxy");
    private static final List<? extends Supplier<Item>> PLUSHIES = NAMES.stream()
        .map(name -> ITEMS.registerSimpleItem("plush_" + name, properties -> properties.stacksTo(1)))
        .toList();

    private Plushies() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static void appendOffer(MerchantOffers offers, RandomSource random) {
        if (random.nextFloat() < 0.5f) {
            var plush = PLUSHIES.get(random.nextInt(PLUSHIES.size())).get();
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 3), new ItemStack(plush), 1, 1, 1f));
        }
    }
}
