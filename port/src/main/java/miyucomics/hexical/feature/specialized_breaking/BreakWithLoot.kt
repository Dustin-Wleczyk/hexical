package miyucomics.hexical.feature.specialized_breaking

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getPositiveIntUnderInclusive
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.mod.HexConfig
import at.petrak.hexcasting.api.utils.isCorrectTierForDrops
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.block.Block

internal enum class BreakWithLoot(override val argc: Int, private val enchantment: ResourceKey<Enchantment>) : SpellAction {
    SILK(1, Enchantments.SILK_TOUCH),
    FORTUNE(2, Enchantments.FORTUNE);

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val position = args.getBlockPos(0, argc)
        env.assertPosInRangeForEditing(position)
        val input = if (this == FORTUNE) args.getPositiveIntUnderInclusive(1, 2, argc) else 0
        val cost = if (this == SILK) MediaConstants.DUST_UNIT / 2 else MediaConstants.DUST_UNIT * (1 + 2 * input)
        return SpellAction.Result(Break(position, enchantment, input + 1), cost, emptyList())
    }

    private data class Break(val pos: BlockPos, val enchantment: ResourceKey<Enchantment>, val amount: Int) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            val block = world.getBlockState(pos)
            if (block.isAir || block.getDestroySpeed(world, pos) < 0f
                || !isCorrectTierForDrops(HexConfig.server().opBreakHarvestLevel(), block)
                || !SpellPermissions.isBreakingAllowed(world, pos, block, env.castingEntity as? ServerPlayer)) return
            if (world.getBlockState(pos) != block) return
            val blockEntity = world.getBlockEntity(pos)
            val pickaxe = ItemStack(Items.DIAMOND_PICKAXE)
            pickaxe.enchant(world.registryAccess().getOrThrow(enchantment), amount)
            if (world.destroyBlock(pos, false, env.castingEntity)) {
                Block.dropResources(block, world, pos, blockEntity, null, pickaxe)
            }
        }
    }
}
