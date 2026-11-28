package miyucomics.hexical.feature.specklike

import at.petrak.hexcasting.api.addldata.ADIotaHolder
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getPattern
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.forge.cap.HexCapabilities
import miyucomics.hexical.HexicalMain
import net.minecraft.core.registries.Registries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.syncher.EntityDataSerializer
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier

internal object Figures {
    const val MAX_POINTS = 32
    private val types = DeferredRegister.create(Registries.ENTITY_TYPE, HexicalMain.MOD_ID)
    private val serializers = DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, HexicalMain.MOD_ID)
    val figureShape = serializers.register("figure_shape", Supplier {
        EntityDataSerializer.forValueType(Vec3.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_POINTS)).cast())
    })
    val figurePigment = serializers.register("figure_pigment", Supplier {
        EntityDataSerializer.forValueType(FrozenPigment.STREAM_CODEC)
    })
    val strand = registerType("strand")
    val mesh = registerType("mesh")

    private fun registerType(name: String) = types.register(name, Supplier {
        EntityType.Builder.of(::Figure, MobCategory.MISC).sized(0.5f, 0.5f).eyeHeight(0.25f)
            .clientTrackingRange(32).updateInterval(1)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(HexicalMain.MOD_ID, name)))
    })

    fun register(bus: IEventBus) {
        serializers.register(bus)
        types.register(bus)
        bus.addListener { event: RegisterCapabilitiesEvent ->
            event.registerEntity(HexCapabilities.Entity.IOTA, strand.get()) { figure, _ -> FigureIota(figure) }
            event.registerEntity(HexCapabilities.Entity.IOTA, mesh.get()) { figure, _ -> FigureIota(figure) }
        }
    }
}

internal enum class ConjureFigure(private val cost: Long) : SpellAction {
    STRAND(MediaConstants.DUST_UNIT / 4),
    MESH(MediaConstants.DUST_UNIT);

    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val position = args.getVec3(0, argc)
        env.assertVecInRange(position)
        val spell = object : RenderedSpell {
            override fun cast(env: CastingEnvironment) = Unit

            override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
                val type = if (this@ConjureFigure == STRAND) Figures.strand.get() else Figures.mesh.get()
                val figure = Figure(type, env.world)
                figure.setPos(position)
                figure.pigment = env.pigment
                if (!env.world.addFreshEntity(figure)) return null
                Specks.discover(env)
                return image.copy(stack = image.stack.appended(EntityIota(figure)))
            }
        }
        return SpellAction.Result(spell, cost, emptyList())
    }
}

internal object DrawFigurePattern : ConstMediaAction {
    override val argc = 1
    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val pattern = args.getPattern(0, argc)
        val path = pattern.toLines(1f, pattern.getCenter(1f).negated())
        if (path.isEmpty()) return listOf(ListIota(emptyList()))
        val width = path.maxOf { it.x } - path.minOf { it.x }
        val height = path.maxOf { it.y } - path.minOf { it.y }
        val scale = maxOf(width, height).takeIf { it > 0f } ?: 1f
        return listOf(ListIota(path.map { Vec3Iota(Vec3((it.x / scale).toDouble(), (-it.y / scale).toDouble(), 0.0)) }))
    }
}

internal class Figure(type: EntityType<out Figure>, world: Level) : Specklike(type, world) {
    val planar: Boolean
        get() = type == Figures.strand.get()
    var points: List<Vec3>
        get() = entityData.get(POINTS)
        set(value) = entityData.set(POINTS, value)
    var thickness: Float
        get() = entityData.get(THICKNESS)
        set(value) = entityData.set(THICKNESS, value)
    var pigment: FrozenPigment
        get() = entityData.get(PIGMENT)
        set(value) = entityData.set(PIGMENT, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(POINTS, emptyList())
        builder.define(THICKNESS, 1f)
        builder.define(PIGMENT, FrozenPigment.DEFAULT.get())
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        points = input.read("shape", SHAPE_CODEC).orElse(emptyList())
        thickness = input.getFloatOr("thickness", 1f)
        pigment = input.read("pigment", FrozenPigment.CODEC).orElseGet(FrozenPigment.DEFAULT)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        output.store("shape", SHAPE_CODEC, points)
        output.putFloat("thickness", thickness)
        output.store("pigment", FrozenPigment.CODEC, pigment)
    }

    companion object {
        private val SHAPE_CODEC = Vec3.CODEC.listOf(0, Figures.MAX_POINTS)
        private val POINTS = SynchedEntityData.defineId(Figure::class.java, Figures.figureShape.get())
        private val THICKNESS = SynchedEntityData.defineId(Figure::class.java, EntityDataSerializers.FLOAT)
        private val PIGMENT = SynchedEntityData.defineId(Figure::class.java, Figures.figurePigment.get())
    }
}

private class FigureIota(private val figure: Figure) : ADIotaHolder {
    override fun readIota() = ListIota(figure.points.map(::Vec3Iota))
    override fun writeable() = !figure.isRemoved

    override fun writeIota(iota: Iota?, simulate: Boolean): Boolean {
        if (!writeable() || iota !is ListIota || iota.list.size > Figures.MAX_POINTS) return false
        val points = ArrayList<Vec3>(iota.list.size)
        for (entry in iota.list) {
            val vector = (entry as? Vec3Iota)?.vec3 ?: return false
            val point = if (figure.planar) Vec3(vector.x, vector.y, 0.0) else vector
            if (!point.lengthSqr().isFinite() || point.lengthSqr() > 100.0) return false
            points.add(Vec3(point.x.toFloat().toDouble(), point.y.toFloat().toDouble(), point.z.toFloat().toDouble()))
        }
        if (!simulate) figure.points = points.toList()
        return true
    }
}
