package org.hexcasting.addons.acceptance;

import net.neoforged.neoforge.server.ServerLifecycleHooks;
import java.util.Objects;
import at.petrak.hexcasting.common.casting.PatternRegistryManifest;
import at.petrak.hexcasting.api.mod.HexTags;
import at.petrak.hexcasting.api.HexAPI;
import at.petrak.hexcasting.api.HexRegistries;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.BooleanIota;
import at.petrak.hexcasting.api.casting.iota.DoubleIota;
import at.petrak.hexcasting.api.casting.iota.EntityIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.ListIota;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.casting.iota.Vec3Iota;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.api.utils.TreeList;
import at.petrak.hexcasting.common.lib.HexItems;
import at.petrak.hexcasting.common.items.magic.ItemMediaHolder;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import miyucomics.hexical.HexicalMain;
import miyucomics.hexical.feature.charming.Charm;
import miyucomics.hexical.feature.dyeing.DyeIota;
import miyucomics.hexical.feature.dyeing.DyeOption;
import miyucomics.hexical.feature.pigment.PigmentIota;
import miyucomics.hexpose.HexposeMain;
import miyucomics.hexpose.iotas.DisplayIota;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ram.talia.moreiotas.api.casting.iota.ItemStackIota;
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota;
import ram.talia.moreiotas.api.casting.iota.StringIota;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod("hexical_acceptance")
public class HexicalAcceptance {
    private static final Logger LOG = LoggerFactory.getLogger(HexicalAcceptance.class);
    private static final BlockPos CHEST = new BlockPos(6, 82, 6);
    private static final UUID CASTER = UUID.fromString("130c3857-a9b4-4067-810f-285a373e622d");

    public HexicalAcceptance() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            var world = event.getServer().overworld();
            world.setChunkForced(0, 0, true);
            world.getChunk(0, 0);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() == 10) run(event.getServer().overworld());
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static HexPattern pattern(Identifier action) {
        var registry = (Registry<ActionRegistryEntry>) BuiltInRegistries.REGISTRY.getValue(HexRegistries.ACTION.identifier());
        var entry = registry.get(action).orElseThrow();
        if (!entry.is(HexTags.Actions.PER_WORLD_PATTERN)) {
            return entry.value().prototype();
        }
        var world = ServerLifecycleHooks.getCurrentServer().overworld();
        return Objects.requireNonNull(PatternRegistryManifest.getCanonicalStrokesPerWorld(entry.key(), world));
    }

    private static CastingVM cast(ServerPlayer caster, Identifier action, boolean success, Iota... args) {
        var pattern = pattern(action);
        var image = new CastingImage(TreeList.from(List.of(args)), 0, TreeList.empty(), false, false, 0, Map.of());
        var vm = new CastingVM(image, new StaffCastEnv(caster, InteractionHand.MAIN_HAND));
        var result = vm.queueExecuteAndWrapIotas(List.of(new PatternIota(pattern)), caster.level());
        check(result.getResolutionType().getSuccess() == success, "unexpected registered result for " + action);
        return vm;
    }

    private static Iota result(ServerPlayer caster, String action, Iota... args) {
        return cast(caster, HexicalMain.id(action), true, args).getImage().getStack().getLast();
    }

    private static void exercise(ServerLevel world, boolean restoring) throws IOException {
        if (!restoring) world.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
        var player = new ServerPlayer(world.getServer(), world, new GameProfile(CASTER, "HexicalFixture"), ClientInformation.createDefault());
        player.connection = FakePlayerFactory.getMinecraft(world).connection;
        player.connection.markClientLoaded();
        var savedPlayer = FMLPaths.GAMEDIR.get().resolve("wristpocket-player.dat");
        if (restoring) {
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(),
                    NbtIo.readCompressed(savedPlayer, NbtAccounter.unlimitedHeap())));
        }
        player.setPos(5.5, 82, 6.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        world.addNewPlayer(player);

        verifyWristpocket(world, player, restoring);

        var type = new ItemTypeIota(Items.DYE.pick(DyeColor.CYAN));
        var stack = cast(player, HexposeMain.id("create_stack"), true, type, new DoubleIota(2)).getImage().getStack().getLast();
        check(stack instanceof ItemStackIota made && made.getItemStack().getCount() == 2, "Hexpose created the real MoreIotas stack");
        var pigment = (PigmentIota) result(player, "to_pigment", type);
        check(pigment.equals(result(player, "to_pigment", stack))
                && pigment.equals(result(player, "to_pigment", new DyeIota(DyeOption.CYAN)))
                && pigment.getPigment().item().is(HexItems.DYE_PIGMENTS.get(DyeColor.CYAN).get())
                && pigment.getPigment().owner().equals(CASTER),
                "original Hexical action consumed Hexpose item type helper and equivalent MoreIotas/DyeIota values");

        var expectedColor = pigment.getPigment().getColorProvider().getColor(7, Vec3.ZERO);
        var rgb = new Vec3Iota(new Vec3((expectedColor >> 16 & 255) / 255.0,
                (expectedColor >> 8 & 255) / 255.0, (expectedColor & 255) / 255.0));
        check(result(player, "sample_pigment", pigment, new Vec3Iota(Vec3.ZERO), new DoubleIota(7)).equals(rgb),
                "registered sample uses the base pigment provider");
        cast(player, HexicalMain.id("take_on_pigment"), true, pigment);
        check(ItemStack.matches(HexAPI.instance().getPigment(player).item(), pigment.getPigment().item()),
                "registered take-on sets real caster pigment");
        cast(player, HexicalMain.id("to_pigment"), false, new ItemTypeIota(Items.PAPER));
        check(ItemStack.matches(HexAPI.instance().getPigment(player).item(), pigment.getPigment().item()),
                "invalid pigment mishap leaves caster pigment intact");

        var pattern = new PatternIota(HexPattern.fromAngleString("weq", HexDir.NORTH_EAST));
        var segments = (ListIota) result(player, "serialize_pattern", pattern);
        var joined = result(player, "deserialize_pattern", segments);
        check(segments.getList().size() == 4 && result(player, "congruent", pattern, joined).equals(new BooleanIota(true))
                && result(player, "similar", pattern, joined).equals(new BooleanIota(true)), "registered transforms preserve absolute directions");
        var shuffled = result(player, "shuffle_pattern", pattern, new DoubleIota(23));
        check(shuffled instanceof PatternIota && result(player, "similar", pattern, shuffled) instanceof BooleanIota,
                "shuffled typed pattern flows into the original comparison action");

        var expected = new ListIota(List.of(pigment, new DyeIota(DyeOption.CYAN), stack, segments));
        var chest = (ChestBlockEntity) world.getBlockEntity(CHEST);
        verifyGrimoire(world, player, chest, restoring);
        verifyCharm(world, player, chest, restoring);
        if (restoring) {
            var data = HexAPI.instance().findIotaHolder(chest.getItem(0)).readIota();
            check(expected.equals(data), "separate JVM restores typed pigment, dye, stack and pattern list");
            check(result(player, "sample_pigment", ((ListIota) data).getList().getFirst(), new Vec3Iota(Vec3.ZERO),
                    new DoubleIota(7)).equals(rgb), "restored pigment can really be sampled");
        } else {
            var focus = new ItemStack(HexItems.FOCUS.get());
            check(HexAPI.instance().findIotaHolder(focus).writeIota(expected, false), "native focus writes Hexical and MoreIotas values");
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(buffer, focus);
                var received = ItemStack.STREAM_CODEC.decode(buffer);
                check(expected.equals(HexAPI.instance().findIotaHolder(received).readIota()) && buffer.readableBytes() == 0,
                        "native focus wire preserves coat, foreign stack and pattern list");
            } finally {
                buffer.release();
            }
            chest.setItem(0, focus);
        }
    }

    private static void verifyGrimoire(ServerLevel world, ServerPlayer player, ChestBlockEntity chest, boolean restoring) {
        var macro = new PatternIota(HexPattern.fromAngleString("wwwwwwww", HexDir.NORTH_EAST));
        var escape = new PatternIota(HexPattern.fromAngleString("qqqaw", HexDir.WEST));
        var parseDisplay = new PatternIota(HexPattern.fromAngleString("dwdewqqqwqqaeq", HexDir.SOUTH_EAST));
        if (restoring) {
            player.setItemInHand(InteractionHand.OFF_HAND, chest.getItem(1));
        } else {
            var charged = new ItemStack(HexItems.CHARGED_AMETHYST.get());
            var plate = new ItemStack(HexItems.EDIFIED_PRESSURE_PLATE.get());
            var crafting = CraftingInput.of(3, 3, List.of(charged, plate, charged, charged,
                    new ItemStack(Items.ENCHANTED_BOOK), ItemStack.EMPTY, charged, plate, charged));
            var recipe = world.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, world).orElseThrow();
            check(recipe.id().identifier().equals(HexicalMain.id("grimoire")), "actual grimoire recipe matches original grid");
            player.setItemInHand(InteractionHand.OFF_HAND, recipe.value().assemble(crafting));
            var display = cast(player, HexposeMain.id("parse_display"), true, StringIota.makeUnchecked("Ink"))
                    .getImage().getStack().getLast();
            check(display instanceof DisplayIota, "registered Hexpose converter created the foreign display");
            var body = new ListIota(List.of(escape, display, parseDisplay));
            cast(player, HexicalMain.id("write_grimoire"), true, macro, body);
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(buffer, player.getOffhandItem());
                var received = ItemStack.STREAM_CODEC.decode(buffer);
                check(ItemStack.matches(received, player.getOffhandItem()) && buffer.readableBytes() == 0,
                        "grimoire component and foreign program round-trip through actual item wire");
                chest.setItem(1, received);
            } finally {
                buffer.release();
            }
        }
        var index = (ListIota) result(player, "index_grimoire");
        check(index.getList().size() == 1 && index.getList().getFirst() instanceof PatternIota key
                && key.getPattern().equals(macro.getPattern()), "grimoire index preserves orientation and signature");

        var env = new StaffCastEnv(player, InteractionHand.MAIN_HAND);
        var vm = new CastingVM(new CastingImage(TreeList.empty(), 0, TreeList.empty(), false, false, 0, Map.of()), env);
        check(vm.queueExecuteAndWrapIota(macro, world).getResolutionType().getSuccess()
                && vm.getImage().getStack().sameElements(List.of(StringIota.makeUnchecked("I, n, k"))),
                "real staff entry expands once and uses the actual Hexpose DisplayIota");
        var quoted = new CastingVM(new CastingImage(TreeList.empty(), 0, TreeList.empty(), true, false, 0, Map.of()), env);
        check(quoted.queueExecuteAndWrapIota(macro, world).getResolutionType().getSuccess()
                && quoted.getImage().getStack().sameElements(List.of(macro)) && !quoted.getImage().getEscapeNext(),
                "escaped macro remains literal and consumes the escape flag");
        if (ModList.get().isLoaded("hexal")) verifyTransmission(world, player, macro, escape);
        if (restoring) {
            cast(player, HexicalMain.id("erase_grimoire"), true, macro);
            check(((ListIota) result(player, "index_grimoire")).getList().isEmpty(),
                    "registered erasure clears saved macro");
        }
    }

    private static void verifyCharm(ServerLevel world, ServerPlayer player, ChestBlockEntity chest, boolean restoring) {
        var castingBattery = ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), 500_000, 600_000);
        player.getInventory().setItem(10, castingBattery);
        var store = HexAPI.instance().findMediaHolder(castingBattery);
        if (restoring) {
            player.setItemInHand(InteractionHand.OFF_HAND, chest.getItem(2).copy());
            check(Charm.media(player.getOffhandItem()) == 19_000L && Charm.capacity(player.getOffhandItem()) == 20_000L,
                    "restarted charm retains media and initial capacity");
        } else {
            var focus = new ItemStack(HexItems.FOCUS.get());
            player.setItemInHand(InteractionHand.OFF_HAND, focus);
            var escape = new PatternIota(pattern(HexAPI.modLoc("escape")));
            var display = (DisplayIota) cast(player, HexposeMain.id("parse_display"), true, StringIota.makeUnchecked("Charm"))
                    .getImage().getStack().getLast();
            var program = new ListIota(List.of(escape, display,
                    new PatternIota(pattern(HexicalMain.id("write_charmed"))),
                    new PatternIota(pattern(HexicalMain.id("read_charmed"))),
                    escape, new Vec3Iota(player.position()), escape, new DoubleIota(0), escape, new DoubleIota(12),
                    new PatternIota(pattern(HexAPI.modLoc("beep")))));
            var normal = new ListIota(List.of(new DoubleIota(1)));
            var sneak = new ListIota(List.of(new DoubleIota(2)));
            cast(player, HexicalMain.id("charm"), true, program, new DoubleIota(2), normal, sneak);
            check(Charm.media(focus) == 20_000L && store.withdrawMedia(-1, true) == 180_000L,
                    "registered charm attaches real program and pays three crystals and battery reserve");
        }
        var focus = player.getOffhandItem();
        long before = Charm.media(focus);
        check(Charm.activate(player, InteractionHand.MAIN_HAND, 1) == null
                && Charm.activate(player, InteractionHand.OFF_HAND, 2) == null
                && Charm.activate(player, InteractionHand.OFF_HAND, 999) == null
                && Charm.media(focus) == before, "authority rejects unbound button, wrong hand and out-of-range payload");
        var execution = Charm.activate(player, InteractionHand.OFF_HAND, 1);
        var stored = HexAPI.instance().findIotaHolder(focus).readIota();
        check(execution != null && execution.getResolutionType().getSuccess()
                && stored instanceof DisplayIota display && display.getText().getString().equals("Charm")
                && execution.getStackDescs().getLast().equals(stored)
                && Charm.media(focus) == before - 1000, "native input runs typed proxy write/read and spends only charm media");
        if (!restoring) {
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), world.registryAccess());
            try {
                ItemStack.STREAM_CODEC.encode(buffer, focus);
                var received = ItemStack.STREAM_CODEC.decode(buffer);
                check(ItemStack.matches(focus, received) && buffer.readableBytes() == 0, "charm program and iota carrier survive item wire");
                chest.setItem(2, received);
            } finally {
                buffer.release();
            }
        } else {
            player.setShiftKeyDown(true);
            check(Charm.activate(player, InteractionHand.OFF_HAND, 1) == null
                    && Charm.activate(player, InteractionHand.OFF_HAND, 2).getResolutionType().getSuccess()
                    && Charm.media(focus) == before - 2000, "sneak mapping is distinct and spends one spell price");
            player.setShiftKeyDown(false);
            var dropped = new ItemEntity(world, player.getX(), player.getY(), player.getZ(), focus.copy());
            check(world.addFreshEntity(dropped), "spawn real charm target");
            cast(player, HexicalMain.id("discharm"), true, new EntityIota(dropped));
            check(Charm.media(dropped.getItem()) == null && HexAPI.instance().findIotaHolder(dropped.getItem()).readIota().equals(stored),
                    "discharm removes charm only and retains the typed focus");
            dropped.discard();
        }
    }

    private static void verifyTransmission(ServerLevel world, ServerPlayer sender, PatternIota macro, PatternIota escape) {
        var receiver = new ServerPlayer(world.getServer(), world,
                new GameProfile(UUID.fromString("6d6f60ac-b47a-42e5-a46f-8cc8523990e2"), "HexicalPeer"),
                ClientInformation.createDefault());
        receiver.connection = FakePlayerFactory.getMinecraft(world).connection;
        receiver.connection.markClientLoaded();
        receiver.setPos(7.5, 82, 6.5);
        receiver.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HexItems.STAFF_OAK.get()));
        world.addNewPlayer(receiver);
        var battery = ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), 95_000, 100_000);
        sender.getInventory().setItem(10, battery);
        var media = HexAPI.instance().findMediaHolder(battery);
        cast(sender, Identifier.parse("hexal:link"), true, new EntityIota(receiver));

        var vm = new CastingVM(new CastingImage(TreeList.from(List.of(new DoubleIota(0))), 0, TreeList.empty(),
                false, false, 0, Map.of()), new StaffCastEnv(sender, InteractionHand.MAIN_HAND));
        check(vm.queueExecuteAndWrapIota(new PatternIota(pattern(Identifier.parse("hexal:link/comm/open_transmit"))), world)
                .getResolutionType().getSuccess(), "real Hexal link opens transmission");
        long before = media.withdrawMedia(-1, true);
        check(vm.queueExecuteAndWrapIota(macro, world).getResolutionType() == ResolvedPatternType.ESCAPED
                && vm.getImage().getStack().isEmpty(), "open transmission forwards original macro without local expansion");
        check(cast(receiver, Identifier.parse("hexal:link/comm/num"), true).getImage().getStack().getLast().equals(new DoubleIota(1))
                && cast(receiver, Identifier.parse("hexal:link/comm/read"), true).getImage().getStack().getLast().equals(macro),
                "recipient gets exactly one original pattern from the normal input");

        vm.queueExecuteAndWrapIota(escape, world);
        check(vm.getImage().getEscapeNext(), "unescaped Consideration executes locally even during transmit");
        check(vm.queueExecuteAndWrapIota(macro, world).getResolutionType() == ResolvedPatternType.ESCAPED
                && !vm.getImage().getEscapeNext() && vm.getImage().getStack().isEmpty(),
                "escaped input forwards once and clears the local escape flag");
        check(cast(receiver, Identifier.parse("hexal:link/comm/num"), true).getImage().getStack().getLast().equals(new DoubleIota(1))
                && cast(receiver, Identifier.parse("hexal:link/comm/read"), true).getImage().getStack().getLast().equals(macro),
                "recipient sees exactly one escaped pattern");
        check(vm.queueExecuteAndWrapIota(new PatternIota(pattern(Identifier.parse("hexal:link/comm/close_transmit"))), world)
                .getResolutionType().getSuccess(), "unescaped Hexal close ends forwarding");
        check(vm.queueExecuteAndWrapIota(macro, world).getResolutionType().getSuccess()
                && vm.getImage().getStack().sameElements(List.of(StringIota.makeUnchecked("I, n, k")))
                && cast(receiver, Identifier.parse("hexal:link/comm/num"), true).getImage().getStack().getLast().equals(new DoubleIota(0))
                && media.withdrawMedia(-1, true) == before, "local grimoire resumes once after closing with no hidden media debit");
        LOG.info("HEXICAL HEXAL TRANSMISSION PAIR PASS");
    }

    private static void verifyWristpocket(ServerLevel world, ServerPlayer player, boolean restoring) throws IOException {
        var staffBattery = ItemMediaHolder.withMedia(new ItemStack(HexItems.BATTERY.get()), 18_000, 20_000);
        player.getInventory().setItem(10, staffBattery);
        var holder = HexAPI.instance().findMediaHolder(staffBattery);
        var carried = new ItemStack(Items.COMPASS, 3);
        carried.set(DataComponents.CUSTOM_NAME, Component.literal("Northbound"));
        var expected = ItemStackIota.createFiltered(carried);
        if (!restoring) {
            player.setItemInHand(InteractionHand.OFF_HAND, carried.copy());
            cast(player, HexicalMain.id("wristpocket"), true);
            check(player.getOffhandItem().isEmpty() && result(player, "wristpocket_item").equals(expected)
                    && holder.withdrawMedia(-1, true) == 16_750, "offhand stashes exact stack for an eighth dust");
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
            player.saveWithoutId(output);
            NbtIo.writeCompressed(output.buildResult(), FMLPaths.GAMEDIR.get().resolve("wristpocket-player.dat"));
            return;
        }

        check(result(player, "wristpocket_item").equals(expected) && player.getOffhandItem().isEmpty(),
                "second JVM loaded exact pocket from native player attachment");
        cast(player, HexicalMain.id("wristpocket"), true);
        check(ItemStack.matches(player.getOffhandItem(), carried)
                && result(player, "wristpocket_item").equals(ItemStackIota.createFiltered(ItemStack.EMPTY)),
                "real exchange retrieves exact components into the offhand");
        var token = new ItemStack(Items.PAPER, 4);
        var point = Vec3.atCenterOf(CHEST.east());
        var dropped = new ItemEntity(world, point.x, point.y, point.z, token.copy());
        check(world.addFreshEntity(dropped), "spawn actual target for sleight");
        cast(player, HexicalMain.id("sleight"), true, new EntityIota(dropped));
        check(dropped.isRemoved() && result(player, "wristpocket_item").equals(ItemStackIota.createFiltered(token)),
                "entity sleight stores the real drop");
        cast(player, HexicalMain.id("sleight"), true, new Vec3Iota(point));
        var released = world.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(point, 1, 1, 1));
        check(released.size() == 1 && ItemStack.matches(released.getFirst().getItem(), token)
                && result(player, "wristpocket_item").equals(ItemStackIota.createFiltered(ItemStack.EMPTY))
                && holder.withdrawMedia(-1, true) == 11_750, "position sleight releases once and charges original media");
    }

    private static void run(ServerLevel world) {
        var profile = FMLPaths.GAMEDIR.get();
        try {
            boolean restoring = Files.exists(profile.resolve("capture.txt"));
            exercise(world, restoring);
            if (!restoring) Files.writeString(profile.resolve("capture.txt"), "typed pattern and actual Hexpose pigment input");
            LOG.info(restoring ? "HEXICAL PROVIDER RESTART PASS" : "HEXICAL PROVIDER CAPTURE PASS");
            Files.writeString(profile.resolve("acceptance-result.txt"), "PASS " + Files.readString(profile.resolve("expected-token.txt")));
        } catch (Throwable failure) {
            LOG.error("HEXICAL ACCEPTANCE FAIL", failure);
        }
        world.getServer().halt(false);
    }
}
