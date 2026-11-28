package miyucomics.hexical.feature.periwinkle

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.world.entity.animal.sniffer.Sniffer

object OpCompelSniffer : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val sniffer = args.getEntity(env.world, 0, argc)
        env.assertEntityInRange(sniffer)
        if (sniffer !is Sniffer) throw MishapBadEntity.of(sniffer, "sniffer")
        return SpellAction.Result(Spell(sniffer), MediaConstants.CRYSTAL_UNIT,
            listOf(ParticleSpray.cloud(sniffer.eyePosition, 1.0)))
    }

    private data class Spell(val sniffer: Sniffer) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (sniffer.isAlive && sniffer.level() === env.world && env.isEntityInRange(sniffer)) {
                (sniffer as SnifferEntityMinterface).`hexical$digPeriwinkle`(env.world)
            }
        }
    }
}
