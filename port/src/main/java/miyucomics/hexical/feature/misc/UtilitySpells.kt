package miyucomics.hexical.feature.misc

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getPositiveDoubleUnderInclusive
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import miyucomics.hexical.HexicalMain
import net.minecraft.core.particles.VibrationParticleOption
import net.minecraft.core.registries.Registries
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.animal.parrot.Parrot
import net.minecraft.world.level.gameevent.BlockPositionSource
import net.minecraft.world.level.gameevent.EntityPositionSource
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps
import ram.talia.moreiotas.api.getEntityType

object UtilitySpells {
    private val sounds = DeferredRegister.create(Registries.SOUND_EVENT, HexicalMain.MOD_ID)
    private val replenishAir = sounds.register("replenish_air") { ->
        SoundEvent.createVariableRangeEvent(HexicalMain.id("replenish_air"))
    }

    fun register(bus: IEventBus) = sounds.register(bus)

    val gasp = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val target = args.getEntity(env.world, 0, argc)
            env.assertEntityInRange(target)
            return result(MediaConstants.DUST_UNIT, listOf(ParticleSpray.cloud(target.position(), 1.0))) { current ->
                if (target.isAlive && target.level() == current.world) {
                    target.airSupply = target.maxAirSupply
                    if (target is ServerPlayer) {
                        current.world.playSound(null, target.x, target.y, target.z, replenishAir.get(), SoundSource.MASTER, 1f, 1f)
                    }
                }
            }
        }
    }

    val imitateParrot = object : SpellAction {
        override val argc = 2
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val pos = args.getVec3(0, argc)
            env.assertVecInRange(pos)
            val entity = args.getEntityType(1, argc, env.world)
            return result(MediaConstants.DUST_UNIT / 2) { current ->
                val imitation = entity.builtInRegistryHolder().getData(NeoForgeDataMaps.PARROT_IMITATIONS)
                if (imitation != null) {
                    current.world.playSound(null, pos.x, pos.y, pos.z, imitation.sound(), SoundSource.MASTER,
                        1f, Parrot.getPitch(current.world.random))
                }
            }
        }
    }

    val vibrate = object : SpellAction {
        override val argc = 3
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val from = args.getVec3(0, argc)
            val to = when (val destination = args[1]) {
                is EntityIota -> {
                    val entity = args.getEntity(env.world, 1, argc)
                    EntityPositionSource(entity, entity.eyeHeight)
                }
                is Vec3Iota -> BlockPositionSource(args.getBlockPos(1, argc))
                else -> throw MishapInvalidIota.of(destination, 1, "entity_or_vector")
            }
            val ticks = (args.getPositiveDoubleUnderInclusive(2, 10.0, argc) * 20).toInt()
            return result(MediaConstants.DUST_UNIT / 100) { current ->
                current.world.sendParticles(VibrationParticleOption(to, ticks), true, false,
                    from.x, from.y, from.z, 1, 0.0, 0.0, 0.0, 1.0, ClientboundLevelParticlesPacket.RandomizationType.DEFAULT)
            }
        }
    }

    private fun result(cost: Long, particles: List<ParticleSpray> = emptyList(),
                        effect: (CastingEnvironment) -> Unit): SpellAction.Result =
        SpellAction.Result(object : RenderedSpell {
            override fun cast(env: CastingEnvironment) = effect(env)
        }, cost, particles)
}
