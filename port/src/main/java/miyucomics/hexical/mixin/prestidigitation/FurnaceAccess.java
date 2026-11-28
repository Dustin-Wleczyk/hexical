package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceAccess {
    @Accessor("litTimeRemaining") int hexicalRemaining();
    @Accessor("litTimeRemaining") void hexicalSetRemaining(int ticks);
    @Accessor("litTotalTime") void hexicalSetTotal(int ticks);
}
