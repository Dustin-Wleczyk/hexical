package miyucomics.hexical

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import miyucomics.hexical.feature.charming.Charm
import miyucomics.hexical.feature.autograph.Autographs
import miyucomics.hexical.feature.carpet.CastingCarpet
import miyucomics.hexical.feature.sentinel_bed.SentinelBedBlock
import miyucomics.hexical.feature.dyeing.DyeIota
import miyucomics.hexical.feature.dyeing.DyeFamilies
import miyucomics.hexical.feature.dyeing.DyeingSpells
import miyucomics.hexical.feature.grimoire.Grimoire
import miyucomics.hexical.feature.grok.Grok
import miyucomics.hexical.feature.itemmind.Itemmind
import miyucomics.hexical.feature.personal_inventory.PersonalInventory
import miyucomics.hexical.feature.akashic_shelf.AkashicShelves
import miyucomics.hexical.feature.mage_mouth.MageMouth
import miyucomics.hexical.feature.mage_hand.MageHand
import miyucomics.hexical.feature.flora.ConjureFloraRecipe
import miyucomics.hexical.feature.flora.OpConjureFlora
import miyucomics.hexical.feature.prestidigitation.OpPrestidigitation
import miyucomics.hexical.feature.prestidigitation.PrestidigitationData
import miyucomics.hexical.feature.misc.UtilitySpells
import miyucomics.hexical.feature.block_mimicry.RecipeSpells
import miyucomics.hexical.feature.block_mimicry.OpPiston
import miyucomics.hexical.feature.block_mimicry.OpDispense
import miyucomics.hexical.feature.periwinkle.LeiItem
import miyucomics.hexical.feature.hex_candle.HexCandleBlock
import miyucomics.hexical.feature.misc.OpGreaterBlink
import miyucomics.hexical.feature.media_jar.MediaJarBlock
import miyucomics.hexical.feature.transmuting.TransmutingRecipe
import miyucomics.hexical.feature.periwinkle.Periwinkle
import miyucomics.hexical.feature.periwinkle.OpCompelSniffer
import miyucomics.hexical.feature.pigment.PigmentActions
import miyucomics.hexical.feature.pigment.PigmentIota
import miyucomics.hexical.feature.wristpocket.Wristpocket
import miyucomics.hexical.feature.evocation.Evocation
import miyucomics.hexical.feature.curio.Handbell
import miyucomics.hexical.feature.curio.Curios
import net.minecraft.resources.Identifier
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.ModList
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import miyucomics.hexical.feature.patchouli.TransmutingPage
import miyucomics.hexical.feature.patchouli.FloraPage
import miyucomics.hexical.feature.patchouli.DyeFamilyPage
import miyucomics.hexical.feature.pedestal.PedestalBlock
import miyucomics.hexical.feature.pedestal.AbsorbArm
import miyucomics.hexical.feature.pedestal.Displace
import miyucomics.hexical.feature.confection.Confections
import miyucomics.hexical.feature.redstone_pin.PinRedstone
import miyucomics.hexical.feature.redstone_pin.RedstonePins
import miyucomics.hexical.feature.conjure.ConjureLight
import miyucomics.hexical.feature.conjure.ConjureFirework
import miyucomics.hexical.feature.conjure.ConjureProjectile
import miyucomics.hexical.feature.magic_missile.MagicMissile
import miyucomics.hexical.feature.spike.ConjureSpike
import miyucomics.hexical.feature.rotate.RotateBlock
import miyucomics.hexical.feature.rotate.RotateEntity
import miyucomics.hexical.feature.specklike.SpeckEdit
import miyucomics.hexical.feature.specklike.Specks
import miyucomics.hexical.feature.specklike.ConjureFigure
import miyucomics.hexical.feature.specklike.DrawFigurePattern
import miyucomics.hexical.feature.specklike.Figures
import miyucomics.hexical.feature.lesser_sentinel.LesserSentinels
import miyucomics.hexical.feature.sentinel_defense.SentinelDefense
import miyucomics.hexical.feature.genie_lamp.GenieLamps
import miyucomics.hexical.feature.plushies.Plushies
import miyucomics.hexical.feature.staves.HexicalStaves
import miyucomics.hexical.feature.driver_dot.DriverDots
import miyucomics.hexical.feature.babelbug.Babelbug
import miyucomics.hexical.feature.dda.Spelunking
import miyucomics.hexical.feature.shader.ShaderSelection.Effect
import miyucomics.hexical.feature.shader.ShaderSpell
import miyucomics.hexical.feature.hex_candle.ConjureCandleCake
import miyucomics.hexical.feature.jailbreak.Jailbreak
import miyucomics.hexical.feature.effects.VisualParticles
import miyucomics.hexical.feature.effects.VisualSpells
import miyucomics.hexical.feature.telepathy.PeripheralInput.Key
import miyucomics.hexical.feature.telepathy.Telepathy
import miyucomics.hexical.feature.toasting.ThoughtSpells
import miyucomics.hexical.feature.toasting.ToastMessage
import miyucomics.hexical.feature.mute.Mute
import miyucomics.hexical.feature.specialized_breaking.BreakWithLoot
import net.neoforged.neoforge.registries.DeferredRegister

@Mod(HexicalMain.MOD_ID)
class HexicalMain(bus: IEventBus) {
    init {
        val types = DeferredRegister.create(HexRegistries.IOTA_TYPE, MOD_ID)
        types.register("dye") { -> DyeIota.TYPE }
        types.register("pigment") { -> PigmentIota.TYPE }
        types.register(bus)

        TransmutingRecipe.register(bus)
        if (ModList.get().isLoaded("modonomicon")) {
            bus.addListener { event: FMLCommonSetupEvent ->
                event.enqueueWork {
                    TransmutingPage.register()
                    FloraPage.register()
                    DyeFamilyPage.register()
                }
            }
        }
        MediaJarBlock.register(bus)
        PedestalBlock.register(bus)
        AbsorbArm.register(bus)
        CastingCarpet.register(bus)
        SentinelBedBlock.register(bus)
        HexCandleBlock.register(bus)
        Periwinkle.register(bus)
        LeiItem.register(bus)
        ConjureFloraRecipe.register(bus)
        PrestidigitationData.register()
        DyeFamilies.register(bus)
        UtilitySpells.register(bus)
        Wristpocket.register(bus)
        Grimoire.register(bus)
        Charm.register(bus)
        Autographs.register(bus)
        Itemmind.register(bus)
        AkashicShelves.register(bus)
        Evocation.register(bus)
        Handbell.register(bus)
        Curios.register(bus)
        ToastMessage.register(bus)
        Telepathy.register(bus)
        VisualParticles.register(bus)
        Jailbreak.register(bus)
        GenieLamps.register(bus)
        Plushies.register(bus)
        HexicalStaves.register(bus)
        HexicalCreativeTab.register(bus)
        DriverDots.register(bus)
        Babelbug.register(bus)
        ConjureCandleCake.register(bus)
        ShaderSpell.register(bus)
        PatternArithmetic.register(bus)
        Confections.register(bus)
        RedstonePins.register()
        MagicMissile.register(bus)
        ConjureSpike.register(bus)
        Specks.register(bus)
        Figures.register(bus)
        Mute.register(bus)
        LesserSentinels.register(bus)
        val actions = DeferredRegister.create(HexRegistries.ACTION, MOD_ID)
        fun register(id: String, angles: String, direction: HexDir, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(HexPattern.fromAngleString(angles, direction), action) }
        }
        fun register(id: String, angles: String, direction: HexDir, argc: Int,
                     apply: (List<Iota>, CastingEnvironment) -> List<Iota>) {
            val action = object : ConstMediaAction {
                override val argc = argc
                override fun execute(args: List<Iota>, env: CastingEnvironment) = apply(args, env)
            }
            register(id, angles, direction, action)
        }

        register("read_itemmind", "aadaqada", HexDir.EAST, Itemmind.read)
        register("write_itemmind", "ddadedad", HexDir.EAST, Itemmind.write)
        register("grok_get_stack", "aqawwqaw", HexDir.EAST, Grok.readStack)
        register("grok_set_stack", "ewdewwde", HexDir.EAST, Grok.writeStack)
        register("grok_get_parenthesized", "waqwawwqwaw", HexDir.EAST, Grok.readIntrospection)
        register("grok_set_parenthesized", "wewdwewwdwe", HexDir.EAST, Grok.writeIntrospection)
        register("shuffle_pattern", "aqqqdae", HexDir.NORTH_EAST, 2) { args, _ -> listOf(PatternActions.shuffle(args)) }
        register("congruent", "aaqd", HexDir.EAST, 2) { args, _ -> listOf(PatternActions.congruent(args)) }
        register("similar", "aedd", HexDir.EAST, 2) { args, _ -> listOf(PatternActions.similar(args)) }
        register("serialize_pattern", "wqaedeqd", HexDir.EAST, 1) { args, _ -> listOf(PatternActions.split(args)) }
        register("deserialize_pattern", "wqqqaqwd", HexDir.EAST, 1) { args, _ -> listOf(PatternActions.join(args)) }
        register("to_pigment", "aqwedeweeeewweeew", HexDir.NORTH_WEST, 1) { args, env -> listOf(PigmentActions.convert(args, env)) }
        register("sample_pigment", "edewqaqqqqqwqqq", HexDir.SOUTH_EAST, 3) { args, _ -> listOf(PigmentActions.sample(args)) }
        register("take_on_pigment", "weeeweeqeeeewqaqweeee", HexDir.EAST, 1, PigmentActions::takeOn)
        register("wristpocket", "aaqqa", HexDir.WEST, Wristpocket.exchange)
        register("wristpocket_item", "aaqqada", HexDir.WEST, 0) { _, env -> Wristpocket.inspect(env) }
        register("sleight", "aaqqaded", HexDir.WEST, Wristpocket.sleight)
        register("write_grimoire", "aqwqaeaqa", HexDir.WEST, Grimoire.write)
        register("erase_grimoire", "aqwqaqded", HexDir.WEST, Grimoire.erase)
        register("index_grimoire", "aqaeaqwqa", HexDir.SOUTH_EAST, 0) { _, env -> Grimoire.index(env) }
        register("autograph", "eeeeeww", HexDir.WEST, Autographs.sign)
        register("has_autograph", "wwqqqqqaw", HexDir.NORTH_EAST, Autographs.verify)
        register("charm", "edeeeeeqaaqeeeadweeqeeqdqeeqeeqde", HexDir.SOUTH_EAST, Charm.apply)
        register("discharm", "qaqwddaaeawaea", HexDir.NORTH_EAST, Charm.remove)
        register("write_charmed", "edewqaqqdeeeee", HexDir.SOUTH_EAST, Charm.write)
        register("read_charmed", "qaqwedeeaqqqqq", HexDir.NORTH_EAST, 0) { _, env -> Charm.read(env) }
        register("conjure_flora", "weqqqqqwaeaeaeaeaea", HexDir.NORTH_EAST, OpConjureFlora)
        register("prestidigitation", "wedewedew", HexDir.NORTH_EAST, OpPrestidigitation)
        register("gasp", "aweeeeewaweeeee", HexDir.NORTH_WEST, UtilitySpells.gasp)
        register("parrot", "wweedadw", HexDir.NORTH_EAST, UtilitySpells.imitateParrot)
        register("vibration", "wwawawwd", HexDir.EAST, UtilitySpells.vibrate)
        register("piston", "wqwawqwqqqeqq", HexDir.SOUTH_WEST, OpPiston)
        register("dispense", "wqwawqwddaeeead", HexDir.SOUTH_WEST, OpDispense)
        register("smelt", "qwqqadadadewewewe", HexDir.SOUTH_EAST, RecipeSpells.smelt)
        register("roast", "aqqwwqqawdadedad", HexDir.NORTH_WEST, RecipeSpells.roast)
        register("smoke", "qwqqadadadewdqqdwe", HexDir.SOUTH_EAST, RecipeSpells.smoke)
        register("blast", "qwqqadadadewweewwe", HexDir.SOUTH_EAST, RecipeSpells.blast)
        register("stonecut", "qqqqqwaeaeaeaeaeadawa", HexDir.EAST, RecipeSpells.stonecut)
        register("periwinkle", "wwwaqdadaadadqqqeaeq", HexDir.EAST, OpCompelSniffer)
        register("greater_blink", "wqawawaqwqwqawawaqw", HexDir.SOUTH_WEST, OpGreaterBlink)
        register("get_evocation", "wwdeeeeeqeaqawwewewwaqawwewew", HexDir.EAST, Evocation.read)
        register("absorb_arm", "aaqqadaqwqad", HexDir.WEST, AbsorbArm)
        register("displace", "qaqqqqeedaqqqa", HexDir.NORTH_EAST, Displace)
        register("conjure_gummy", "eeewdww", HexDir.SOUTH_WEST, Confections.conjureGummy)
        register("conjure_hexburst", "aadaadqaq", HexDir.EAST, Confections.conjureHexburst)
        register("conjure_hextito", "qaqdqaqdwawaw", HexDir.EAST, Confections.conjureHextito)
        register("redstone_pin", "qad", HexDir.WEST, PinRedstone)
        register("get_telepathy", "wqqadaw", HexDir.EAST, Telepathy.self(Key.TELEPATHY))
        register("left_click", "qadee", HexDir.NORTH_EAST, Telepathy.self(Key.ATTACK))
        register("right_click", "edaqq", HexDir.NORTH_WEST, Telepathy.self(Key.USE))
        register("moving_up", "aqaddq", HexDir.SOUTH_EAST, Telepathy.self(Key.FORWARD))
        register("moving_down", "dedwdq", HexDir.SOUTH_WEST, Telepathy.self(Key.BACK))
        register("moving_left", "edead", HexDir.SOUTH_EAST, Telepathy.self(Key.LEFT))
        register("moving_right", "qaqda", HexDir.SOUTH_WEST, Telepathy.self(Key.RIGHT))
        register("sneaking", "wede", HexDir.NORTH_WEST, Telepathy.self(Key.SNEAK))
        register("sprinting", "wqaq", HexDir.NORTH_WEST, Telepathy.self(Key.SPRINT))
        register("jumping", "qaqdaqqa", HexDir.SOUTH_WEST, Telepathy.self(Key.JUMP))
        register("scroll", "qadeeee", HexDir.NORTH_EAST, Telepathy.scroll)
        register("left_click_other", "wqadee", HexDir.NORTH_EAST, Telepathy.other(Key.ATTACK))
        register("right_click_other", "wedaqq", HexDir.NORTH_WEST, Telepathy.other(Key.USE))
        register("moving_up_other", "aqaddqw", HexDir.SOUTH_EAST, Telepathy.other(Key.FORWARD))
        register("moving_down_other", "dedwdqw", HexDir.SOUTH_WEST, Telepathy.other(Key.BACK))
        register("moving_left_other", "edeadw", HexDir.SOUTH_EAST, Telepathy.other(Key.LEFT))
        register("moving_right_other", "qaqdaw", HexDir.SOUTH_WEST, Telepathy.other(Key.RIGHT))
        register("jumping_other", "qaqdawawa", HexDir.SOUTH_WEST, Telepathy.other(Key.JUMP))
        register("sneaking_other", "wwede", HexDir.NORTH_WEST, Telepathy.other(Key.SNEAK))
        register("toast", "ewqqqwqqaee", HexDir.NORTH_EAST, ThoughtSpells.toast)
        register("send_telepathy", "qqqqwaqa", HexDir.EAST, ThoughtSpells.send)
        register("shout_telepathy", "daqqqqwa", HexDir.EAST, ThoughtSpells.shout)
        register("sparkle", "dqa", HexDir.NORTH_EAST, VisualSpells.sparkle)
        register("zap", "aedwaqd", HexDir.SOUTH_WEST, VisualSpells.zap)
        register("confetti", "awddeqaedd", HexDir.EAST, VisualSpells.confetti)
        register("jailbreak", "wwaqqqqqeqdedwqeaeqwdedwqeaeq", HexDir.EAST, Jailbreak)
        register("wish", "eweweweweweewedeaqqqd", HexDir.NORTH_WEST, GenieLamps.wish)
        register("get_lamp_position", "qaqwddedqdd", HexDir.NORTH_EAST, GenieLamps.position)
        register("get_lamp_rotation", "qaqwddedadw", HexDir.NORTH_EAST, GenieLamps.rotation)
        register("get_lamp_velocity", "qaqwddedqew", HexDir.NORTH_EAST, GenieLamps.velocity)
        register("get_lamp_use_time", "qaqwddedqwddwa", HexDir.NORTH_EAST, GenieLamps.elapsed)
        register("get_lamp_media", "qaqwddedaeeeee", HexDir.NORTH_EAST, GenieLamps.media)
        register("get_lamp_storage", "qaqwddedqwaqqqqq", HexDir.NORTH_EAST, GenieLamps.storage)
        register("set_lamp_storage", "qaqwddedqedeeeee", HexDir.NORTH_EAST, GenieLamps.store)
        register("lamp_finale", "aaddaddad", HexDir.EAST, GenieLamps.finale)
        register("program_driver", "aqqqqaw", HexDir.NORTH_WEST, DriverDots)
        register("dda", "wdqqdwewdqqdwdqdadedaddww", HexDir.NORTH_EAST, Spelunking)
        register("horrible", "wedqawqeewdeaqeewdeaqqedqawqqedqawqeedqawqqewdeaqeedqawqeewdeaqqewdeaqeewdeaqeedqawqqedqawqqewdeaqeedqawqeewdeaqqewdeaqeewdeaqeedqawqqedqawqqewdeaqqedqawqeewdeaqeewdeaqqedqawqqedqawqeedqawqqewdeaqqedqawqeewdeaqeewdeaqqedqawqqedqawqeedqawqqewdeaqeedqawqeewdeaqeewdeaqqedqawqqedqawqeedqawqqewdeaqqedqawqeewdeaqqewdeaqeewdeaqeedqawqqedqawqqewdeaqe", HexDir.EAST, ConjureCandleCake)
        register("shader_clear", "eeeeeqaqeeeee", HexDir.WEST, ShaderSpell(Effect.CLEAR))
        register("shader_owl", "edewawede", HexDir.WEST, ShaderSpell(Effect.OWL))
        register("shader_lines", "eedwwawwdee", HexDir.WEST, ShaderSpell(Effect.LINES))
        register("shader_tv", "wewdwewwawwewdwew", HexDir.WEST, ShaderSpell(Effect.TV))
        register("shader_media", "eewdweqaqewdwee", HexDir.WEST, ShaderSpell(Effect.MEDIA))
        register("shader_spider", "qaqdedaedqqdedaqaedeqd", HexDir.NORTH_EAST, ShaderSpell(Effect.SPIDER))
        register("mage_hand", "dqq", HexDir.EAST, MageHand)
        register("mage_mouth", "eeede", HexDir.EAST, MageMouth)
        register("key_shelf", "qaqqadaq", HexDir.EAST, AkashicShelves.key)
        register("read_shelf", "qaqqqada", HexDir.EAST, AkashicShelves.read)
        register("write_shelf", "edeeedad", HexDir.SOUTH_WEST, AkashicShelves.write)
        register("clear_shelf", "edeedade", HexDir.SOUTH_WEST, AkashicShelves.clear)
        register("list_possessions", "eeeewddwa", HexDir.EAST, PersonalInventory.list)
        register("move_item", "qqqqwaawd", HexDir.EAST, PersonalInventory.move)
        register("absorb_item", "qqadawaawd", HexDir.EAST, PersonalInventory.absorb)
        register("expel_item", "eedadwddwa", HexDir.EAST, PersonalInventory.expel)
        register("conjure_firework", "dedwaqwwawwqa", HexDir.SOUTH_WEST, ConjureFirework)
        register("light", "aeaeaeaeaeawqqqqq", HexDir.SOUTH_EAST, ConjureLight)
        register("egg", "qqqwaqaaqeeewdedde", HexDir.SOUTH_EAST, ConjureProjectile.EGG)
        register("llama_spit", "dwqaqw", HexDir.EAST, ConjureProjectile.LLAMA_SPIT)
        register("snowball", "ddeeeeewd", HexDir.NORTH_EAST, ConjureProjectile.SNOWBALL)
        register("ghast_fireball", "wqqqqqwaeaeaeaeae", HexDir.SOUTH_EAST, ConjureProjectile.GHAST_FIREBALL)
        register("get_dye", "weedwa", HexDir.NORTH_EAST, DyeingSpells.inspect)
        register("dye", "dwaqqw", HexDir.NORTH_WEST, DyeingSpells.apply)
        register("translate_dye", "wdwwaawwewdwwewwdwwe", HexDir.EAST, DyeingSpells.translate)
        register("rotate_block", "edeeeeeweewadeeed", HexDir.EAST, RotateBlock)
        register("rotate_entity", "qqqdaqqqa", HexDir.EAST, RotateEntity)
        register("spike", "qdqdqdqdww", HexDir.NORTH_EAST, ConjureSpike)
        register("magic_missile", "qaqww", HexDir.WEST, MagicMissile)
        register("conjure_speck", "ade", HexDir.SOUTH_WEST, Specks)
        register("kill_specklike", "adeaqde", HexDir.SOUTH_WEST, SpeckEdit.DISMISS)
        register("move_specklike", "adeqaa", HexDir.SOUTH_WEST, SpeckEdit.MOVE)
        register("rotate_specklike", "adeaw", HexDir.SOUTH_WEST, SpeckEdit.ROTATE)
        register("roll_specklike", "adeqqqqq", HexDir.SOUTH_WEST, SpeckEdit.ROLL)
        register("size_specklike", "adeeqed", HexDir.SOUTH_WEST, SpeckEdit.SIZE)
        register("lifetime_specklike", "adeqqaawdd", HexDir.SOUTH_WEST, SpeckEdit.LIFETIME)
        register("thickness_specklike", "adeeqw", HexDir.SOUTH_WEST, SpeckEdit.THICKNESS)
        register("pigment_specklike", "adeqqaq", HexDir.SOUTH_WEST, SpeckEdit.PIGMENT)
        register("conjure_strand", "daq", HexDir.SOUTH_EAST, ConjureFigure.STRAND)
        register("conjure_mesh", "qaqqqqqwqqqdeeweweeaeewewee", HexDir.EAST, ConjureFigure.MESH)
        register("draw_pattern", "eadqqqa", HexDir.NORTH_EAST, DrawFigurePattern)
        register("set_lesser_sentinels", "aeaae", HexDir.EAST, LesserSentinels.write)
        register("get_lesser_sentinels", "dqddq", HexDir.WEST, LesserSentinels.read)
        register("hunt_sentinel", "dwqwaeawaeqqqwqwqqw", HexDir.NORTH_EAST, SentinelDefense.hunt)
        register("exorcise_sentinel", "wdqdwdqedwewaawewd", HexDir.EAST, SentinelDefense.exorcise)
        register("mute", "wddaq", HexDir.EAST, Mute)
        register("is_mute", "edaaw", HexDir.NORTH_WEST, Mute.query)
        register("break_fortune", "qaqqqqqdeeeqeee", HexDir.EAST, BreakWithLoot.FORTUNE)
        register("break_silk", "aqaeaqdeeweweedq", HexDir.EAST, BreakWithLoot.SILK)
        register("set_evocation", "wwaqqqqqeqdedwwqwqwwdedwwqwqw", HexDir.EAST, Evocation.write)
        register("is_evoking", "wwaqqqqqeeaqawwewewwaqawwewew", HexDir.EAST, Evocation.duration)
        actions.register(bus)
    }

    companion object {
        const val MOD_ID = "hexical"
        @JvmStatic fun id(path: String) = Identifier.fromNamespaceAndPath(MOD_ID, path)
    }
}
