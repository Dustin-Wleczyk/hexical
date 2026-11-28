package miyucomics.hexical.feature.staves;

import at.petrak.hexcasting.common.items.ItemStaff;
import miyucomics.hexical.HexicalMain;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HexicalStaves {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexicalMain.MOD_ID);

    private HexicalStaves() {}

    public static void register(IEventBus bus) {
        ITEMS.registerItem("gauntlet_staff", ItemStaff::new, properties -> properties.stacksTo(1));
        ITEMS.registerItem("lightning_rod_staff", ItemStaff::new, properties -> properties.stacksTo(1));
        ITEMS.register(bus);
    }
}
