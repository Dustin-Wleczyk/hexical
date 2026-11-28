package miyucomics.hexical.feature.redstone_pin

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getPositiveIntUnderInclusive
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.BlockPos
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.tick.LevelTickEvent

internal object PinRedstone : SpellAction {
    override val argc = 3

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)
        env.assertPosInRangeForEditing(pos)
        val power = args.getPositiveIntUnderInclusive(1, 15, argc)
        val time = args.getPositiveIntUnderInclusive(2, 100, argc)
        return SpellAction.Result(PinSpell(pos, power, time), MediaConstants.DUST_UNIT / 100, emptyList())
    }

    private data class PinSpell(val position: BlockPos, val power: Int, val duration: Int) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            RedstonePins.install(env.world, position, power, duration)
        }
    }
}

internal class RedstonePins(initial: List<Pin>) : SavedData() {
    private val pins = initial.associateByTo(linkedMapOf(), Pin::position)

    private fun expire(world: ServerLevel) {
        val expired = pins.values.filter { it.expiresAt <= world.gameTime }
        if (expired.isEmpty()) return
        for (pin in expired) pins.remove(pin.position)
        setDirty()
        for (pin in expired) world.neighborChanged(pin.position, Blocks.AIR, null)
    }

    internal data class Pin(val position: BlockPos, val power: Int, val expiresAt: Long) {
        companion object {
            val CODEC: Codec<Pin> = RecordCodecBuilder.create { builder ->
                builder.group(
                    BlockPos.CODEC.fieldOf("position").forGetter(Pin::position),
                    Codec.intRange(0, 15).fieldOf("power").forGetter(Pin::power),
                    Codec.LONG.fieldOf("expires_at").forGetter(Pin::expiresAt)
                ).apply(builder, ::Pin)
            }
        }
    }

    companion object {
        private val CODEC = Pin.CODEC.listOf().fieldOf("pins")
            .xmap(::RedstonePins) { it.pins.values.toList() }.codec()
        private val TYPE = SavedDataType(Identifier.parse("hexical:pins"),
            { _: ServerLevel? -> RedstonePins(emptyList()) }, { _: ServerLevel? -> CODEC })

        fun register() {
            NeoForge.EVENT_BUS.addListener { event: LevelTickEvent.Post ->
                val world = event.level as? ServerLevel ?: return@addListener
                world.dataStorage.get(TYPE)?.expire(world)
            }
        }

        fun install(world: ServerLevel, position: BlockPos, power: Int, duration: Int) {
            val data = world.dataStorage.computeIfAbsent(TYPE)
            data.pins[position] = Pin(position.immutable(), power, world.gameTime + duration)
            data.setDirty()
            world.neighborChanged(position, Blocks.AIR, null)
        }

        @JvmStatic
        fun power(world: ServerLevel, position: BlockPos): Int =
            world.dataStorage.get(TYPE)?.pins?.get(position)?.power ?: -1
    }
}
