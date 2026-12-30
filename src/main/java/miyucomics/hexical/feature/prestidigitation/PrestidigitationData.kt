package miyucomics.hexical.feature.prestidigitation

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.mojang.logging.LogUtils
import miyucomics.hexical.HexicalMain
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AddServerReloadListenersEvent
import java.io.IOException

object PrestidigitationData : ResourceManagerReloadListener {
    private val logger = LogUtils.getLogger()
    @Volatile private var rules = Rules(emptyMap(), emptyMap())

    private data class Rules(val booleans: Map<Block, BooleanProperty>, val transformations: Map<Block, BlockState>)

    fun register() {
        NeoForge.EVENT_BUS.addListener { event: AddServerReloadListenersEvent ->
            event.addListener(HexicalMain.id("prestidigitation"), this)
        }
    }

    fun result(state: BlockState): BlockState? {
        val current = rules
        val property = current.booleans[state.block]
        return if (property != null) state.cycle(property) else current.transformations[state.block]
    }

    override fun onResourceManagerReload(manager: ResourceManager) {
        val booleans = read(manager, "block_booleans.json") { block, name ->
            block.stateDefinition.getProperty(name) as? BooleanProperty
        }
        val transformations = read(manager, "block_transformations.json") { _, name ->
            block(name)?.defaultBlockState()
        }
        rules = Rules(booleans, transformations)
    }

    private fun <T : Any> read(manager: ResourceManager, name: String, decode: (Block, String) -> T?): Map<Block, T> {
        val result = mutableMapOf<Block, T>()
        for ((id, resource) in manager.listResources("prestidigitation") { it.path.substringAfterLast('/') == name }.toSortedMap()) {
            try {
                val json = resource.openAsReader().use(JsonParser::parseReader)
                if (!json.isJsonObject) throw JsonParseException("Expected a JSON object")
                for ((key, value) in json.asJsonObject.entrySet()) {
                    val from = block(key) ?: continue
                    val rule = if (value.isJsonPrimitive && value.asJsonPrimitive.isString) decode(from, value.asString) else null
                    if (rule != null) result[from] = rule
                    else logger.warn("Invalid Prestidigitation rule for {} in {}", key, id)
                }
            } catch (exception: IOException) {
                logger.warn("Could not read Prestidigitation rules from {}", id, exception)
            } catch (exception: JsonParseException) {
                logger.warn("Could not parse Prestidigitation rules from {}", id, exception)
            }
        }
        return result
    }

    private fun block(name: String): Block? = Identifier.tryParse(name)?.let { BuiltInRegistries.BLOCK.getOptional(it).orElse(null) }
}
