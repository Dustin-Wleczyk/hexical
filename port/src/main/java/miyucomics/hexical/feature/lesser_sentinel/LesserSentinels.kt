package miyucomics.hexical.feature.lesser_sentinel

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import com.mojang.serialization.Codec
import miyucomics.hexical.HexicalMain
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.network.ServerGamePacketListenerImpl
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier

internal object LesserSentinels {
    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, HexicalMain.MOD_ID)
    private val saved = attachments.register("lesser_sentinels", Supplier {
        val codec = Codec.unboundedMap(Identifier.CODEC, Vec3.CODEC.listOf(0, LesserSentinelSync.MAX_MARKS))
        AttachmentType.builder(Supplier { emptyMap<Identifier, List<Vec3>>() })
            .serialize(codec.fieldOf("dimensions")) { it.isNotEmpty() }
            .build()
    })

    fun register(bus: IEventBus) {
        attachments.register(bus)
        bus.addListener { event: RegisterPayloadHandlersEvent ->
            event.registrar("1").playToClient(LesserSentinelSync.TYPE, LesserSentinelSync.CODEC)
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedInEvent ->
            (event.entity as? ServerPlayer)?.let(::sync)
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerChangedDimensionEvent ->
            (event.entity as? ServerPlayer)?.let(::sync)
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerRespawnEvent ->
            (event.entity as? ServerPlayer)?.let(::sync)
        }
    }

    private fun current(player: ServerPlayer): List<Vec3> =
        player.getExistingData(saved).orElse(emptyMap())[player.level().dimension().identifier()].orEmpty()

    private fun sync(player: ServerPlayer) {
        val connection: ServerGamePacketListenerImpl? = player.connection
        if (connection != null) {
            PacketDistributor.sendToPlayer(player,
                LesserSentinelSync(player.level().dimension().identifier(), current(player)))
        }
    }

    private fun valid(pos: Vec3) = pos.x.isFinite() && pos.y.isFinite() && pos.z.isFinite()

    @JvmStatic
    fun readLegacy(player: ServerPlayer, input: ValueInput) {
        if (player.hasData(saved)) return
        val dimensions = mutableMapOf<Identifier, List<Vec3>>()
        for (entry in input.childrenListOrEmpty("lesser_sentinels")) {
            val id = Identifier.tryParse(entry.getStringOr("dimension", "")) ?: continue
            val raw = entry.read("positional", Codec.DOUBLE.listOf()).orElse(emptyList())
            if (raw.size % 3 != 0 || raw.size / 3 > LesserSentinelSync.MAX_MARKS) continue
            val positions = raw.chunked(3).map { (x, y, z) -> Vec3(x, y, z) }
            if (positions.isNotEmpty() && positions.all(::valid)) dimensions[id] = positions
        }
        if (dimensions.isNotEmpty()) player.setData(saved, dimensions.toMap())
    }

    val read = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            return listOf(ListIota(current(player).map(::Vec3Iota)))
        }
    }

    val write = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
            val dimension = player.level().dimension().identifier()
            val positions = args.getList(0, argc).map {
                val pos = (it as? Vec3Iota)?.vec3
                if (pos == null || !valid(pos)) {
                    throw MishapInvalidIota.of(args[0], 0, "lesser_sentinel_list")
                }
                pos
            }
            if (positions.size > LesserSentinelSync.MAX_MARKS) {
                throw MishapInvalidIota.of(args[0], 0, "lesser_sentinel_list")
            }
            val spell = object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    val dimensions = player.getExistingData(saved).orElse(emptyMap())
                    val updated = if (positions.isEmpty()) dimensions - dimension else dimensions + (dimension to positions)
                    if (updated.isEmpty()) player.removeData(saved) else player.setData(saved, updated)
                    if (player.level().dimension().identifier() == dimension) sync(player)
                }
            }
            return SpellAction.Result(spell, 0L, listOf())
        }
    }
}
