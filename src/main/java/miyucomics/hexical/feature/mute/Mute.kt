package miyucomics.hexical.feature.mute

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import com.mojang.serialization.Codec
import miyucomics.hexical.HexicalMain
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.world.entity.Entity
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier

internal object Mute : SpellAction {
    override val argc = 1
    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, HexicalMain.MOD_ID)
    private val muted = attachments.register("muted", Supplier {
        AttachmentType.builder(Supplier { false })
            .serialize(Codec.BOOL.fieldOf("muted")) { it }
            .sync(ByteBufCodecs.BOOL)
            .build()
    })

    fun register(bus: IEventBus) = attachments.register(bus)

    @JvmStatic
    fun isMagicallyMuted(target: Entity): Boolean = muted.isBound && target.hasData(muted) && target.getData(muted)

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getEntity(env.world, 0, argc)
        env.assertEntityInRange(target)
        val mutedBefore = isMagicallyMuted(target)
        val action = object : RenderedSpell {
            override fun cast(env: CastingEnvironment) {
                if (!target.isRemoved && isMagicallyMuted(target) == mutedBefore) {
                    if (mutedBefore) target.removeData(muted) else target.setData(muted, true)
                }
            }
        }
        val fee = if (mutedBefore) 0L else MediaConstants.CRYSTAL_UNIT
        return SpellAction.Result(action, fee, listOf(ParticleSpray.cloud(target.position(), 1.0)))
    }

    val query = object : ConstMediaAction {
        override val argc = 1

        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val target = args.getEntity(env.world, 0, argc)
            env.assertEntityInRange(target)
            return listOf(BooleanIota(isMagicallyMuted(target)))
        }
    }
}
