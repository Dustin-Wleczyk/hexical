package miyucomics.hexical.feature.dyeing

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import com.mojang.serialization.Codec
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.DyeColor

class DyeIota(val dye: DyeOption) : Iota({ TYPE }) {
    override fun display() = dye.text.copy()
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is DyeIota && dye == that.dye
    override fun hashCode() = dye.hashCode()

    companion object {
        @JvmField
        val TYPE = object : IotaType<DyeIota>() {
            override fun codec() = Codec.intRange(0, DyeOption.entries.lastIndex).fieldOf("color")
                .xmap({ DyeIota(DyeOption.entries[it]) }, { it.dye.ordinal })
            override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, DyeIota> =
                ByteBufCodecs.VAR_INT.map({ DyeIota(DyeOption.entries[it]) }, { it.dye.ordinal }).cast()
            override fun color() = -1
        }
    }
}

internal fun DyeIota.coloredDye(): DyeColor = dye.dye ?: throw MishapInvalidIota.of(this, 0, "colored_dye")
