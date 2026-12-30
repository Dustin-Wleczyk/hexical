package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Fox.class)
public interface FoxAccess {
    @Invoker("spitOutItem") void hexicalSpit(ItemStack item);
}
