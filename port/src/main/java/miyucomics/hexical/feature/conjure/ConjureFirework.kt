package miyucomics.hexical.feature.conjure

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBool
import at.petrak.hexcasting.api.casting.getIntBetween
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPositiveIntUnderInclusive
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import it.unimi.dsi.fastutil.ints.IntArrayList
import net.minecraft.core.component.DataComponents
import net.minecraft.util.ARGB
import net.minecraft.world.entity.projectile.FireworkRocketEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.FireworkExplosion
import net.minecraft.world.item.component.Fireworks
import net.minecraft.world.phys.Vec3

internal object ConjureFirework : SpellAction {
    override val argc = 8

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val position = args.getVec3(0, argc)
        env.assertVecInRange(position)
        val velocity = args.getVec3(1, argc)
        if (!velocity.x.isFinite() || !velocity.y.isFinite() || !velocity.z.isFinite()) {
            throw MishapInvalidIota.of(args[1], argc - 2, "vector")
        }
        val duration = args.getIntBetween(2, 1, 3, argc)
        val shape = FireworkExplosion.Shape.byId(args.getPositiveIntUnderInclusive(3, 4, argc))
        val colors = colors(args, 4)
        if (colors.isEmpty()) throw MishapInvalidIota.of(args[4], argc - 5, "nonempty_list")
        val fades = colors(args, 5)
        val flicker = args.getBool(6, argc)
        val trail = args.getBool(7, argc)
        val fireworks = Fireworks(duration, listOf(FireworkExplosion(shape, colors, fades, trail, flicker)))
        return SpellAction.Result(Launch(position, velocity, fireworks), MediaConstants.SHARD_UNIT,
            listOf(ParticleSpray.burst(position, 1.0)))
    }

    private fun colors(args: List<Iota>, index: Int): IntArrayList {
        val colors = IntArrayList()
        for (entry in args.getList(index, argc)) {
            val color = (entry as? Vec3Iota)?.vec3
                ?: throw MishapInvalidIota.of(args[index], argc - index - 1, "vector_list")
            colors.add(ARGB.color(255, channel(color.x), channel(color.y), channel(color.z)))
        }
        return colors
    }

    private fun channel(value: Double) = (value.coerceIn(0.0, 1.0) * 255).toInt()

    private data class Launch(val pos: Vec3, val velocity: Vec3, val fireworks: Fireworks) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val item = ItemStack(Items.FIREWORK_ROCKET)
            item.set(DataComponents.FIREWORKS, fireworks)
            val rocket = FireworkRocketEntity(env.world, item, pos.x, pos.y, pos.z, true)
            rocket.deltaMovement = velocity
            env.world.addFreshEntity(rocket)
        }
    }
}
