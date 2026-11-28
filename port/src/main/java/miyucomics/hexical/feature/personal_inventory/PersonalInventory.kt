package miyucomics.hexical.feature.personal_inventory

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getItemEntity
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import net.minecraft.server.level.ServerPlayer
import net.minecraft.util.Prediction
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack
import ram.talia.moreiotas.api.casting.iota.ItemStackIota

internal object PersonalInventory {
    private const val SLOT_COUNT = Inventory.SLOT_OFFHAND + 1

    val list = object : ConstMediaAction {
        override val argc = 0

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val inventory = player(env).inventory
            return listOf(ListIota((0 until SLOT_COUNT).map { ItemStackIota.createFiltered(inventory.getItem(it)) }))
        }
    }

    val move = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val owner = player(env)
            val from = args.getPositiveIntUnder(0, SLOT_COUNT, argc)
            val to = args.getPositiveIntUnder(1, SLOT_COUNT, argc)
            return free { BooleanIota(move(owner, from, to)) }
        }
    }

    val absorb = object : SpellAction {
        override val argc = 2

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val owner = player(env)
            val target = args.getItemEntity(env.world, 0, argc)
            env.assertEntityInRange(target)
            val slot = args.getPositiveIntUnder(1, SLOT_COUNT, argc)
            return free { BooleanIota(absorb(owner, target, slot)) }
        }
    }

    val expel = object : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val owner = player(env)
            val slot = args.getPositiveIntUnder(0, SLOT_COUNT, argc)
            return free { expel(owner, slot) }
        }
    }

    private fun player(env: CastingEnvironment) = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()

    private fun free(transfer: () -> Iota) = SpellAction.Result(object : RenderedSpell {
        override fun cast(env: CastingEnvironment) = Unit

        override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage =
            image.copy(stack = image.stack.appended(transfer()))
    }, 0L, listOf())

    private data class Transfer(val remainder: ItemStack, val destination: ItemStack)

    private fun transfer(inventory: Inventory, source: ItemStack, destination: ItemStack): Transfer? {
        if (source.isEmpty || (!destination.isEmpty && !ItemStack.isSameItemSameComponents(source, destination))) return null
        val limit = inventory.getMaxStackSize(source)
        val count = minOf(source.count, limit - destination.count)
        if (count <= 0) return null
        val result = if (destination.isEmpty) source.copyWithCount(count) else destination.copyWithCount(destination.count + count)
        return Transfer(source.copyWithCount(source.count - count), result)
    }

    private fun move(owner: ServerPlayer, from: Int, to: Int): Boolean {
        if (from == to) return false
        val inventory = owner.inventory
        val result = transfer(inventory, inventory.getItem(from), inventory.getItem(to)) ?: return false
        inventory.setItem(to, result.destination)
        inventory.setItem(from, result.remainder)
        sync(owner)
        return true
    }

    private fun absorb(owner: ServerPlayer, source: ItemEntity, slot: Int): Boolean {
        if (source.isRemoved || source.level() !== owner.level()) return false
        val inventory = owner.inventory
        val result = transfer(inventory, source.item, inventory.getItem(slot)) ?: return false
        inventory.setItem(slot, result.destination)
        if (result.remainder.isEmpty) source.discard() else source.item = result.remainder
        sync(owner)
        return true
    }

    private fun expel(owner: ServerPlayer, slot: Int): Iota {
        val inventory = owner.inventory
        val source = inventory.getItem(slot)
        if (source.isEmpty) return NullIota()
        val before = source.copy()
        val dropped = owner.drop(before.copy(), true, Prediction.SERVER_ONLY) ?: return NullIota()
        if (dropped.isRemoved || owner.level().getEntity(dropped.uuid) !== dropped) return NullIota()
        if (inventory.getItem(slot) !== source || !ItemStack.matches(source, before)) {
            dropped.discard()
            return NullIota()
        }
        inventory.setItem(slot, ItemStack.EMPTY)
        sync(owner)
        return EntityIota(dropped)
    }

    private fun sync(owner: ServerPlayer) {
        owner.inventory.setChanged()
        owner.containerMenu.broadcastChanges()
    }
}
