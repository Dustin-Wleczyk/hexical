package miyucomics.hexical.feature.dyeing

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.mojang.logging.LogUtils
import miyucomics.hexical.HexicalMain
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Block
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AddServerReloadListenersEvent
import net.neoforged.neoforge.event.OnDatapackSyncEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import java.io.IOException

internal object DyeFamilies : ResourceManagerReloadListener {
    private val logger = LogUtils.getLogger()
    private data class Family<T>(val color: DyeOption, val members: Map<DyeOption, T>)
    private data class Rules(
        val blocks: Map<Block, Family<Block>>,
        val items: Map<Item, Family<Item>>,
        val catalog: List<DyeFamilyCatalog>
    )

    @Volatile
    private var rules = Rules(emptyMap(), emptyMap(), listOf(DyeFamilyCatalog(true, emptyMap())))

    fun register(bus: IEventBus) {
        bus.addListener { event: RegisterPayloadHandlersEvent ->
            event.registrar("1").playToClient(DyeFamilyCatalog.TYPE, DyeFamilyCatalog.CODEC)
        }
        NeoForge.EVENT_BUS.addListener { event: OnDatapackSyncEvent ->
            val batches = rules.catalog
            event.relevantPlayers.forEach { player -> batches.forEach { PacketDistributor.sendToPlayer(player, it) } }
        }
        NeoForge.EVENT_BUS.addListener { event: AddServerReloadListenersEvent ->
            event.addListener(HexicalMain.id("dyes"), this)
        }
    }

    fun color(block: Block): DyeOption? = rules.blocks[block]?.color

    fun color(item: Item): DyeOption? {
        val current = rules
        return current.items[item]?.color ?: (item as? BlockItem)?.let { current.blocks[it.block]?.color }
    }

    fun recolor(block: Block, color: DyeOption): Block? = rules.blocks[block]?.members?.get(color)

    fun recolor(stack: ItemStack, color: DyeOption): ItemStack? {
        val current = rules
        val item = current.items[stack.item]?.members?.get(color)
            ?: (stack.item as? BlockItem)?.let { current.blocks[it.block]?.members?.get(color)?.asItem() }
            ?: return null
        if (item == Items.AIR) return null
        val replacement = stack.transmuteCopy(item)
        return replacement.takeUnless { it.isEmpty || it.count > it.maxStackSize }
    }

    override fun onResourceManagerReload(manager: ResourceManager) {
        val catalog = mutableMapOf<Identifier, DyeFamilyCatalog.Family>()
        val blocks = read(manager, "block", BuiltInRegistries.BLOCK, catalog)
        val items = read(manager, "item", BuiltInRegistries.ITEM, catalog)
        val batches = catalog.entries.chunked(DyeFamilyCatalog.BATCH_SIZE).ifEmpty { listOf(emptyList()) }
            .mapIndexed { index, rows -> DyeFamilyCatalog(index == 0, rows.associate { it.key to it.value }) }
        rules = Rules(blocks, items, batches)
    }

    private fun <T : Any> read(
        manager: ResourceManager, kind: String, registry: Registry<T>, catalog: MutableMap<Identifier, DyeFamilyCatalog.Family>
    ): Map<T, Family<T>> {
        val families = mutableMapOf<T, Family<T>>()
        for ((id, resource) in manager.listResources("dyeing/$kind") { it.path.endsWith(".json") }.toSortedMap()) {
            try {
                val json = resource.openAsReader().use(JsonParser::parseReader)
                if (!json.isJsonObject) throw JsonParseException("Expected a JSON object")
                val members = json.asJsonObject.entrySet().mapNotNull { (key, value) ->
                    val color = DyeOption.fromKey(key)
                    val location = if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                        Identifier.tryParse(value.asString)
                    } else null
                    val member = location?.let { registry.getOptional(it).orElse(null) }
                    if (color == null || member == null) {
                        logger.warn("Invalid dye family member {} in {}", key, id)
                        null
                    } else color to member
                }.toMap()
                for ((color, member) in members) families[member] = Family(color, members)
                if (members.isNotEmpty()) {
                    catalog[id] = DyeFamilyCatalog.Family(kind == "block", members.mapNotNull { (dye, member) ->
                        registry.getKey(member)?.let { dye.key to it }
                    }.toMap())
                }
            } catch (exception: IOException) {
                logger.warn("Could not read dye family {}", id, exception)
            } catch (exception: JsonParseException) {
                logger.warn("Could not parse dye family {}", id, exception)
            }
        }
        return families
    }
}
