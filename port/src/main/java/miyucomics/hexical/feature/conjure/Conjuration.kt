package miyucomics.hexical.feature.conjure

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getPositiveIntUnderInclusive
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.entity.projectile.LlamaSpit
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.LightBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3

internal object ConjureLight : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val position = args.getBlockPos(0, argc)
        env.assertPosInRangeForEditing(position)
        val brightness = args.getPositiveIntUnderInclusive(1, LightBlock.MAX_LEVEL, argc)
        val original = env.world.getBlockState(position)
        val existingLight = original.`is`(Blocks.LIGHT)
        if (!existingLight && !original.canBeReplaced()) throw MishapBadBlock.of(position, "replaceable")
        val cost = if (existingLight) 0 else MediaConstants.DUST_UNIT / 4
        return SpellAction.Result(LightSpell(position, brightness, original), cost,
            listOf(ParticleSpray.cloud(Vec3.atCenterOf(position), 1.0)))
    }

    private data class LightSpell(val position: BlockPos, val brightness: Int, val original: BlockState) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (env.world.getBlockState(position) == original && env.canEditBlockAt(position)) {
                env.world.setBlockAndUpdate(position, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, brightness))
            }
        }
    }
}

internal enum class ConjureProjectile(private val cost: Long) : SpellAction {
    EGG(MediaConstants.DUST_UNIT * 2),
    LLAMA_SPIT(MediaConstants.DUST_UNIT / 4),
    SNOWBALL(MediaConstants.DUST_UNIT / 2),
    GHAST_FIREBALL(MediaConstants.DUST_UNIT * 3);

    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val position = args.getVec3(0, argc)
        env.assertVecInRange(position)
        val spell = object : RenderedSpell {
            override fun cast(env: CastingEnvironment) = Unit

            override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
                val projectile = create(env)
                projectile.setPos(position)
                projectile.owner = env.castingEntity
                if (!env.world.addFreshEntity(projectile)) return null
                return image.copy(stack = image.stack.appended(EntityIota(projectile)))
            }
        }
        return SpellAction.Result(spell, cost, listOf(ParticleSpray.burst(position, 1.0)))
    }

    private fun create(env: CastingEnvironment): Projectile = when (this) {
        EGG -> ThrownEgg(EntityTypes.EGG, env.world)
        LLAMA_SPIT -> LlamaSpit(EntityTypes.LLAMA_SPIT, env.world)
        SNOWBALL -> Snowball(EntityTypes.SNOWBALL, env.world)
        GHAST_FIREBALL -> LargeFireball(EntityTypes.FIREBALL, env.world)
    }
}
