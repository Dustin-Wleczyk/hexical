package miyucomics.hexical.feature.pedestal

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadLocation
import at.petrak.hexcasting.api.casting.mishaps.circle.MishapNoSpellCircle
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.mod.HexConfig
import at.petrak.hexcasting.api.utils.TreeList
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.phys.Vec3

internal object Displace : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val circle = env as? CircleCastEnv ?: throw MishapNoSpellCircle()
        if (circle.impetus == null) throw MishapNoSpellCircle()

        val bounds = circle.circleState().bounds.aabb()
        val entity = args.getEntity(env.world, 0, argc)
        if (!bounds.contains(entity.position())) throw OutsideCircle()

        val destination = args.getVec3(1, argc)
        if (!HexConfig.server().canTeleportInThisDimension(env.world.dimension())) {
            throw MishapBadLocation(destination, "bad_dimension")
        }
        if (!bounds.contains(destination)) throw OutsideCircle()

        return SpellAction.Result(Teleport(entity, destination), MediaConstants.DUST_UNIT / 2,
            listOf(ParticleSpray.burst(destination, 1.0)))
    }

    private data class Teleport(val entity: Entity, val destination: Vec3) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (!entity.isRemoved && entity.level() === env.world) {
                entity.teleportTo(destination.x, destination.y, destination.z)
            }
        }
    }

    private class OutsideCircle : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.GREEN)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("hexical:outside_circle")

        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>): TreeList<Iota> {
            (env.castingEntity as? LivingEntity)?.addEffect(MobEffectInstance(MobEffects.SLOWNESS, 60))
            return stack
        }
    }
}
