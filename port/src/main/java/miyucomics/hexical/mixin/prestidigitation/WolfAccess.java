package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Wolf.class)
public interface WolfAccess {
    @Accessor("isWet") void hexicalSetWet(boolean wet);
}
