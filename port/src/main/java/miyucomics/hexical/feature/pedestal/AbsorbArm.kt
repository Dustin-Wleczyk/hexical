package miyucomics.hexical.feature.pedestal

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.CastingRegistries
import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.CircleCastEnv
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.ImageComponentType
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.casting.mishaps.circle.MishapNoSpellCircle
import com.mojang.serialization.codecs.RecordCodecBuilder
import miyucomics.hexical.HexicalMain
import net.minecraft.core.BlockPos
import net.minecraft.core.UUIDUtil
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.Identifier
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.UUID
import java.util.function.Supplier

internal object AbsorbArm : SpellAction {
    override val argc = 1

    private val images = DeferredRegister.create(HexRegistries.IMAGE_COMPONENT, HexicalMain.MOD_ID)
    private val arm = images.register("impetus_hand", Supplier {
        ImageComponentType(Arm.CODEC, Arm.STREAM, false)
    })
    private val holderHand = Identifier.parse("lapisworks:holder_off_hand")

    fun register(bus: IEventBus) = images.register(bus)

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val circle = env as? CircleCastEnv ?: throw MishapNoSpellCircle()
        if (circle.impetus == null) throw MishapNoSpellCircle()
        val position = args.getBlockPos(0, argc)
        circle.assertPosInRangeForEditing(position)
        val pedestal = circle.world.getBlockEntity(position) as? PedestalBlockEntity
            ?: throw MishapBadBlock.of(position, "pedestal")
        val binding = Arm(position, pedestal.anchorId())
        val spell = object : RenderedSpell {
            override fun cast(env: CastingEnvironment) {}
            override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
                if (resolve(circle, binding) !== pedestal) return null
                val previous = CastingRegistries.active().imageComponents().get().getValue(holderHand)
                return (previous?.let(image::withoutComponent) ?: image).withComponent(arm.get(), binding)
            }
        }
        return SpellAction.Result(spell, 0L, listOf(ParticleSpray.burst(Vec3.atCenterOf(position), 1.0)))
    }

    @JvmStatic
    fun bound(circle: CircleCastEnv): PedestalBlockEntity? =
        circle.circleState().currentImage.getComponent(arm.get())?.let { resolve(circle, it) }

    private fun resolve(circle: CircleCastEnv, binding: Arm): PedestalBlockEntity? {
        if (!circle.world.hasChunkAt(binding.pos) || !circle.canEditBlockAt(binding.pos)) return null
        return (circle.world.getBlockEntity(binding.pos) as? PedestalBlockEntity)?.takeIf { it.anchorId() == binding.anchor }
    }

    private data class Arm(val pos: BlockPos, val anchor: UUID) {
        companion object {
            val CODEC = RecordCodecBuilder.create<Arm> { instance ->
                instance.group(BlockPos.CODEC.fieldOf("pos").forGetter(Arm::pos),
                    UUIDUtil.CODEC.fieldOf("anchor").forGetter(Arm::anchor)).apply(instance, ::Arm)
            }
            val STREAM = StreamCodec.composite(BlockPos.STREAM_CODEC, Arm::pos, UUIDUtil.STREAM_CODEC, Arm::anchor, ::Arm)
        }
    }
}
