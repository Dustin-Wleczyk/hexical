package miyucomics.hexical.feature.block_mimicry

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadItem
import at.petrak.hexcasting.api.misc.MediaConstants
import miyucomics.hexpose.iotas.getItemType
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.AbstractCookingRecipe
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.crafting.SingleRecipeInput

object RecipeSpells {
    val smelt = Cook(RecipeType.SMELTING, "target.smelting")
    val roast = Cook(RecipeType.CAMPFIRE_COOKING, "target.roasting")
    val smoke = Cook(RecipeType.SMOKING, "target.smoking")
    val blast = Cook(RecipeType.BLASTING, "target.blasting")

    class Cook<T : AbstractCookingRecipe> internal constructor(
        private val type: RecipeType<T>, private val mishap: String
    ) : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val entity = args.getItemEntity(env.world, 0, argc)
            env.assertEntityInRange(entity)
            val stack = entity.item.copy()
            val input = SingleRecipeInput(stack)
            val recipe = env.world.recipeAccess().getRecipeFor(type, input, env.world).orElse(null)?.value()
                ?: throw MishapBadItem.of(entity, mishap)
            val result = recipe.assemble(input).takeUnless(ItemStack::isEmpty) ?: throw MishapBadItem.of(entity, mishap)
            val cost = MediaConstants.DUST_UNIT * recipe.cookingTime().toLong().coerceAtLeast(0) / 200 * stack.count
            return SpellAction.Result(ProcessItem(entity, stack, result), cost, emptyList())
        }
    }

    val stonecut = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val entity = args.getItemEntity(env.world, 0, argc)
            env.assertEntityInRange(entity)
            val selected = args.getItemType(1, argc)
            val stack = entity.item.copy()
            val input = SingleRecipeInput(stack)
            val result = env.world.recipeAccess().recipeMap().getRecipesFor(RecipeType.STONECUTTING, input, env.world)
                .map { it.value().assemble(input) }
                .filter { !it.isEmpty && it.`is`(selected) }
                .findFirst().orElse(null)
                ?: throw MishapBadItem.of(entity, "target.stonecutting")
            return SpellAction.Result(ProcessItem(entity, stack, result), MediaConstants.DUST_UNIT / 8, emptyList())
        }
    }

    private data class ProcessItem(val entity: ItemEntity, val input: ItemStack, val result: ItemStack) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            if (entity.isRemoved || entity.level() !== world || !env.isEntityInRange(entity) ||
                !ItemStack.matches(entity.item, input)) return

            val pos = entity.position()
            val spawned = mutableListOf<ItemEntity>()
            var remaining = input.count.toLong() * result.count
            while (remaining > 0) {
                val count = minOf(remaining, result.maxStackSize.toLong()).toInt()
                val output = ItemEntity(world, pos.x, pos.y, pos.z, result.copyWithCount(count))
                if (!world.addFreshEntity(output)) {
                    spawned.forEach(ItemEntity::discard)
                    return
                }
                spawned.add(output)
                remaining -= count
            }
            entity.discard()
        }
    }
}
