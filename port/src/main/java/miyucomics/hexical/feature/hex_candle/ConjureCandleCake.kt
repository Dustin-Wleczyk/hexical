package miyucomics.hexical.feature.hex_candle

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import miyucomics.hexical.HexicalMain
import miyucomics.hexical.misc.HexicalTrigger
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister

object ConjureCandleCake : SpellAction {
    override val argc = 1

    private val criteria = DeferredRegister.create(Registries.TRIGGER_TYPE, HexicalMain.MOD_ID)
    private val conjured = criteria.register("conjure_cake") { -> HexicalTrigger() }

    fun register(bus: IEventBus) = criteria.register(bus)

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getBlockPos(0, argc)
        env.assertPosInRangeForEditing(target)
        if (!env.world.getBlockState(target).canBeReplaced()) throw MishapBadBlock.of(target, "replaceable")
        return SpellAction.Result(Cake(target), 0, listOf(ParticleSpray.burst(Vec3.atCenterOf(target), 2.0)))
    }

    private data class Cake(val target: BlockPos) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            val cake = HexCandleBlock.CAKE.get().defaultBlockState().setValue(BlockStateProperties.LIT, true)
            if (!world.getBlockState(target).canBeReplaced() || !world.setBlockAndUpdate(target, cake)) return
            val placed = world.getBlockEntity(target) as? HexCandleBlockEntity ?: return
            placed.setPigment(env.pigment)
            (env.castingEntity as? ServerPlayer)?.let { conjured.get().trigger(it) }
        }
    }
}
