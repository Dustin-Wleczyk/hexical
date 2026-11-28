package miyucomics.hexical.feature.pigment

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.pigment.FrozenPigment
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.Vec3

class PigmentIota(val pigment: FrozenPigment) : Iota({ TYPE }) {
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) =
        that is PigmentIota && pigment.owner() == that.pigment.owner() && ItemStack.matches(pigment.item(), that.pigment.item())

    override fun hashCode() = 31 * pigment.owner().hashCode() + ItemStack.hashItemAndComponents(pigment.item())

    override fun display(): Component {
        val root = Component.empty()
        val provider = pigment.colorProvider
        pigment.item().hoverName.string.forEachIndexed { index, char ->
            val color = provider.getColor(0f, Vec3(0.0, index * 0.5, 0.0)) and 0xffffff
            root.append(Component.literal(char.toString()).withColor(color))
        }
        return root
    }

    companion object {
        @JvmField
        val TYPE = object : IotaType<PigmentIota>() {
            override fun codec() = FrozenPigment.CODEC.fieldOf("pigment").xmap(::PigmentIota, PigmentIota::pigment)
            override fun streamCodec() = FrozenPigment.STREAM_CODEC.map(::PigmentIota, PigmentIota::pigment)
            override fun color() = 0xffc466e3.toInt()
        }
    }
}

internal fun List<Iota>.pigment(arity: Int): FrozenPigment =
    (this[0] as? PigmentIota)?.pigment ?: throw MishapInvalidIota.ofType(this[0], arity - 1, "pigment")
