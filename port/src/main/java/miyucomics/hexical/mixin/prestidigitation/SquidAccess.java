package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.world.entity.animal.squid.Squid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Squid.class)
public interface SquidAccess {
    @Invoker("spawnInk") void hexicalSpawnInk();
}
