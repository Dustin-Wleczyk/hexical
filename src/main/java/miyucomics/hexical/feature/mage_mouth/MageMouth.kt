package miyucomics.hexical.feature.mage_mouth

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import miyucomics.hexical.HexicalMain
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal object MageMouth : SpellAction {
    override val argc = 1
    private val excluded = TagKey.create(Registries.ITEM, HexicalMain.id("can_not_mage_mouth"))

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
        val target = args.getItemEntity(env.world, 0, argc)
        if (!edible(target.item)) throw Inedible()
        return SpellAction.Result(Eat(player, target), MediaConstants.DUST_UNIT, listOf())
    }

    private fun edible(item: ItemStack): Boolean =
        !item.isEmpty && !item.`is`(excluded) && item.has(DataComponents.CONSUMABLE)
            && (item.has(DataComponents.FOOD) || item.`is`(Items.POTION)
                || item.`is`(Items.HONEY_BOTTLE) || item.`is`(Items.MILK_BUCKET))

    private data class Eat(val player: ServerPlayer, val target: ItemEntity) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (!player.isAlive || player.level() !== env.world || target.isRemoved || !edible(target.item)) return
            val hand = env.castingHand
            val original = player.getItemInHand(hand)
            val food = target.item.copy()
            val remainder = try {
                player.setItemInHand(hand, food)
                food.finishUsingItem(env.world, player)
            } finally {
                player.setItemInHand(hand, original)
            }
            if (remainder.isEmpty) target.discard() else target.item = remainder
        }
    }

    private class Inedible : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.YELLOW)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:inedible")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
