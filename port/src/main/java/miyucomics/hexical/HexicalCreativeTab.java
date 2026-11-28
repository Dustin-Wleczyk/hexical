package miyucomics.hexical;

import java.util.List;
import miyucomics.hexical.feature.curio.Curios;
import miyucomics.hexical.feature.media_jar.MediaJarBlock;
import miyucomics.hexical.feature.pedestal.PedestalBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HexicalCreativeTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HexicalMain.MOD_ID);
    private static final List<String> DEVICES = List.of("hand_lamp", "arch_lamp", "hex_gummy", "grimoire",
        "copper_driver_dot", "iron_driver_dot", "gold_driver_dot", "netherite_driver_dot", "babelbug",
        "lei", "gauntlet_staff", "lightning_rod_staff");
    private static final List<String> BLOCKS = List.of("hex_candle", "casting_carpet", "sentinel_bed", "periwinkle");
    private static final List<String> CURIOS = List.of("bismuth", "clover", "compass", "conch", "cube", "flute", "handbell",
        "heart", "interlock", "key", "staff", "charm", "strange", "beauty", "truth", "up", "down");
    private static final List<String> PLUSHIES = List.of("hexxy", "irissy", "trixxy", "pentxxy", "quadxxy", "thothy", "flexxy");

    private HexicalCreativeTab() {}

    public static void register(IEventBus bus) {
        TABS.register("general", () -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
            .title(Component.translatable("itemGroup.hexical.general"))
            .icon(() -> new ItemStack(Curios.COMPASS.get()))
            .displayItems((parameters, entries) -> {
                DEVICES.forEach(id -> entries.accept(item(id)));
                var jar = new ItemStack(MediaJarBlock.ITEM.get());
                MediaJarBlock.ITEM.get().setMedia(jar, MediaJarBlock.MAX_CAPACITY);
                entries.accept(jar);
                BLOCKS.forEach(id -> entries.accept(item(id)));
                CURIOS.forEach(name -> entries.accept(item("curio_" + name)));
                PLUSHIES.forEach(name -> entries.accept(item("plush_" + name)));
                entries.accept(PedestalBlock.PEDESTAL.get());
                PedestalBlock.CARPETS.values().forEach(block -> entries.accept(block.get()));
            }).build());
        TABS.register(bus);
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(HexicalMain.id(path)).orElseThrow();
    }
}
