package miyucomics.hexical.feature.akashic_shelf

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getPattern
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.common.blocks.akashic.BlockEntityAkashicBookshelf
import at.petrak.hexcasting.common.lib.HexBlocks
import miyucomics.hexical.HexicalMain
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.component.SwingAnimation
import net.minecraft.world.level.block.Block
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

object AkashicShelves {
    private val sounds = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID)
    private val realization = sounds.register("sudden_realization", Supplier {
        SoundEvent.createVariableRangeEvent(HexicalMain.id("sudden_realization"))
    })

    fun register(bus: IEventBus) = sounds.register(bus)

    private fun shelf(args: List<Iota>, argc: Int, env: CastingEnvironment): BlockEntityAkashicBookshelf {
        val pos = args.getBlockPos(0, argc)
        env.assertPosInRange(pos)
        return env.world.getBlockEntity(pos) as? BlockEntityAkashicBookshelf
            ?: throw MishapBadBlock.of(pos, "akashic_bookshelf")
    }

    internal val key = object : ConstMediaAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> =
            listOf(shelf(args, argc, env).pattern?.let(::PatternIota) ?: NullIota())
    }

    internal val read = object : ConstMediaAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> =
            listOf(shelf(args, argc, env).iota ?: NullIota())
    }

    internal val write = object : SpellAction {
        override val argc = 3

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val target = shelf(args, argc, env)
            val key = args.getPattern(1, argc)
            val value = args[2]
            MishapOthersName.getTrueNameMishapFromDatum(env.world, value, env.castingEntity as? ServerPlayer)?.let { throw it }
            if (IotaType.isTooLargeToSerialize(listOf(value))) throw MishapInvalidIota.of(value, 0, "shelf_iota")
            return SpellAction.Result(Edit(target, Entry(key, value)), 0, listOf())
        }
    }

    internal val clear = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result =
            SpellAction.Result(Edit(shelf(args, argc, env), null), 0, listOf())
    }

    private data class Entry(val key: HexPattern, val value: Iota)

    private data class Edit(val shelf: BlockEntityAkashicBookshelf, val entry: Entry?) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val pos = shelf.blockPos
            val level = env.world
            if (level.getBlockEntity(pos) !== shelf || !env.canEditBlockAt(pos)) return
            if (entry == null) shelf.clearIota() else shelf.setNewMapping(entry.key, entry.value)
            shelf.setChanged()
            val state = shelf.blockState
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS)
            level.updateNeighborsAt(pos, HexBlocks.AKASHIC_BOOKSHELF.get())
        }
    }

    @JvmStatic
    fun copyToStaff(owner: ServerPlayer, shelf: BlockEntityAkashicBookshelf) {
        val value = shelf.iota ?: return
        val api = HexAPI.instance()
        val image = api.getStaffcastVM(owner, InteractionHand.MAIN_HAND).image
        val updated = append(image, value) ?: return
        api.setStaffcastImage(owner, updated)
        owner.level().playSound(null, shelf.blockPos, realization.get(), SoundSource.BLOCKS, 1f, 1f)
        owner.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true)
    }

    private fun append(image: CastingImage, value: Iota): CastingImage? {
        if (image.parenCount > 0) {
            val updated = image.withNewParenthesized(value, false)
            if (IotaType.isTooLargeToSerialize(updated.parenthesized.map(CastingImage.ParenthesizedIota::iota))) return null
            return updated
        }
        val stack = image.stack.appended(value)
        return if (IotaType.isTooLargeToSerialize(stack)) null else image.copy(stack = stack)
    }
}
