package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Llama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Llama.class)
public interface LlamaAccess {
    @Invoker("spit") void hexicalSpit(LivingEntity target);
}
