package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.world.entity.animal.fish.Pufferfish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Pufferfish.class)
public interface PufferfishAccess {
    @Accessor("inflateCounter") void hexicalSetInflate(int ticks);
    @Accessor("deflateTimer") void hexicalSetDeflate(int ticks);
}
