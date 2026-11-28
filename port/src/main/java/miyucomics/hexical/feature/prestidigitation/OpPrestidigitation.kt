package miyucomics.hexical.feature.prestidigitation

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.blocks.akashic.BlockEntityAkashicBookshelf
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.DyeColor
import net.minecraft.world.phys.Vec3

object OpPrestidigitation : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        return when (val argument = args[0]) {
            is Vec3Iota -> {
                val pos = BlockPos.containing(argument.vec3)
                env.assertPosInRangeForEditing(pos)
                result(blockSpell(env, pos), Vec3.atCenterOf(pos))
            }
            is EntityIota -> {
                val entity = args.getEntity(env.world, 0, argc)
                env.assertEntityInRange(entity)
                env.assertPosInRangeForEditing(entity.blockPosition())
                val spell = PrestidigitationEntities.resolve(env, entity)
                result(spell?.let { effect -> effectSpell { current ->
                    if (entity.isAlive && entity.level() == current.world && current.canEditBlockAt(entity.blockPosition())) effect()
                } }, entity.position())
            }
            else -> throw MishapInvalidIota.of(argument, 0, "entity_or_vector")
        }
    }

    private fun blockSpell(env: CastingEnvironment, pos: BlockPos): RenderedSpell? {
        val bookshelf = env.world.getBlockEntity(pos) as? BlockEntityAkashicBookshelf
        if (bookshelf != null && env.castingEntity is ServerPlayer) {
            return object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {}
                override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
                    if (!env.canEditBlockAt(pos) || env.world.getBlockEntity(pos) !== bookshelf) return null
                    val iota = bookshelf.iota ?: return null
                    return image.copy(stack = image.stack.appended(iota))
                }
            }
        }
        val original = env.world.getBlockState(pos)
        val effect = PrestidigitationBlocks.resolve(env, pos, original) ?: return null
        return effectSpell { current ->
            if (current.canEditBlockAt(pos) && current.world.getBlockState(pos) == original) effect()
        }
    }

    private fun effectSpell(effect: (CastingEnvironment) -> Unit) = object : RenderedSpell {
        override fun cast(env: CastingEnvironment) = effect(env)
    }

    private fun result(effect: RenderedSpell?, position: Vec3): SpellAction.Result =
        SpellAction.Result(effect ?: throw NoPrestidigitation(position), MediaConstants.DUST_UNIT / 10,
            listOf(ParticleSpray.cloud(position, 1.0)))

    private class NoPrestidigitation(private val position: Vec3) : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.RED)
        override fun particleSpray(env: CastingEnvironment) = ParticleSpray.burst(position, 1.0)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:no_prestidigitation")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
