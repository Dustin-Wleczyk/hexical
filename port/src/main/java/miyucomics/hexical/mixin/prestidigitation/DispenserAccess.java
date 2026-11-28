package miyucomics.hexical.mixin.prestidigitation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DispenserBlock.class)
public interface DispenserAccess {
    @Invoker("getDispenseMethod") DispenseItemBehavior hexicalBehavior(Level level, ItemStack stack);

    @Invoker("dispenseFrom") void hexicalDispense(ServerLevel world, BlockState state, BlockPos pos);
}
