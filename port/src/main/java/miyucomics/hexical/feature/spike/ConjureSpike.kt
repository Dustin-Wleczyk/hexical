package miyucomics.hexical.feature.spike

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getPositiveDoubleUnderInclusive
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.misc.MediaConstants
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.feature.block_mimicry.mimicDirection
import net.minecraft.core.Direction
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

internal object ConjureSpike : SpellAction {
    override val argc = 3

    private val entities = DeferredRegister.create(Registries.ENTITY_TYPE, HexicalMain.MOD_ID)
    val type = entities.register("spike", Supplier {
        EntityType.Builder.of(::Spike, MobCategory.MISC)
            .sized(1f, 1f).clientTrackingRange(10).updateInterval(1)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, HexicalMain.id("spike")))
    })

    fun register(bus: IEventBus) = entities.register(bus)

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val support = args.getBlockPos(0, argc)
        env.assertPosInRange(support)
        val face = args.mimicDirection(1)
        if (!env.world.getBlockState(support).isFaceSturdy(env.world, support, face)) {
            throw MishapBadBlock.of(support, "solid_platform")
        }

        val target = support.relative(face)
        val occupied = AABB.ofSize(Vec3.atCenterOf(target), 0.9, 0.9, 0.9)
        if (env.world.getEntities(type.get(), occupied) { it.isAlive }.isNotEmpty()) {
            return SpellAction.Result(Noop, 0L, listOf())
        }
        val delay = (args.getPositiveDoubleUnderInclusive(2, 10.0, argc) * 20).toInt()
        val spawn = Vec3.atBottomCenterOf(target)
        return SpellAction.Result(Place(spawn, face, delay), MediaConstants.DUST_UNIT,
            listOf(ParticleSpray.cloud(spawn, 1.0)))
    }

    private object Noop : RenderedSpell {
        override fun cast(env: CastingEnvironment) = Unit
    }

    private data class Place(val position: Vec3, val face: Direction, val delay: Int) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val spike = Spike(type.get(), env.world)
            spike.setPos(position)
            spike.initialize(face, delay, (env.castingEntity as? Player)?.uuid)
            env.world.addFreshEntity(spike)
        }
    }
}
