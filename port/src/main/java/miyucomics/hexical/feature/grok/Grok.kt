package miyucomics.hexical.feature.grok

import at.petrak.hexcasting.api.HexAPI
import at.petrak.hexcasting.api.casting.CastingRegistries
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.OperationResult
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.api.utils.TreeList
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand

internal object Grok {
    val readStack: Action = Read(false)
    val readIntrospection: Action = Read(true)
    val writeStack: SpellAction = Write(false)
    val writeIntrospection: SpellAction = Write(true)

    private fun staffImage(player: ServerPlayer): CastingImage =
        HexAPI.instance().getStaffcastVM(player, InteractionHand.MAIN_HAND).image

    private fun withoutForeignNames(iotas: Iterable<Iota>, player: ServerPlayer): List<Iota> =
        iotas.map { iota ->
            if (MishapOthersName.getTrueNameMishapFromDatum(player.level(), iota, player) == null) iota else NullIota()
        }

    private data class Read(val introspection: Boolean) : Action {
        override fun operate(env: CastingEnvironment, image: CastingImage, continuation: SpellContinuation): OperationResult {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            if (env !is PlayerBasedCastEnv) throw MishapBadCaster()
            val staff = if (env is StaffCastEnv) image else staffImage(player)
            val values = if (introspection) staff.parenthesized.map(CastingImage.ParenthesizedIota::iota) else staff.stack
            val result = ListIota(withoutForeignNames(values, player))
            return OperationResult(image.copy(stack = image.stack.appended(result)).withUsedOp(), listOf(), continuation,
                CastingRegistries.active().sound("operator"))
        }
    }

    private data class Write(val introspection: Boolean) : SpellAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            val values = withoutForeignNames(args.getList(0, argc), player)
            return SpellAction.Result(Rewrite(player, introspection, values), 0L, listOf())
        }
    }

    private data class Rewrite(val player: ServerPlayer, val introspection: Boolean, val values: List<Iota>) : RenderedSpell {
        private fun applied(image: CastingImage): CastingImage = if (introspection) {
            val recorded = values.map { CastingImage.ParenthesizedIota(it, true) }
            image.copy(parenthesized = TreeList.from(recorded))
        } else {
            image.copy(stack = TreeList.from(values))
        }

        override fun cast(env: CastingEnvironment) {
            HexAPI.instance().setStaffcastImage(player, applied(staffImage(player)))
        }

        override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
            if (env is StaffCastEnv) return applied(image)
            cast(env)
            return null
        }
    }
}
