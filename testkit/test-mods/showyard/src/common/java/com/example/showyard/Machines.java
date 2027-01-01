package com.example.showyard;

import com.example.showyard.api.Guests;
import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CacheKey;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.EnergyStorage;
import net.reiga7953.crossforge2.api.blockentity.FluidStorage;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.BlockShape;
import net.reiga7953.crossforge2.api.registry.BlockSound;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** 適合性テストが置いて調べるブロック。TckMachines は、wand の command に命令を書いて右クリックし、result を読む。 */
public final class Machines implements ModInitializer {
    private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
    static final BlockProperty<Direction> DIRECTION = BlockProperty.direction("direction");
    static final BlockProperty<Boolean> LIT = BlockProperty.bool("lit");
    private static final BlockProperty<Integer> LEVEL = BlockProperty.integer("level", 1, 2);
    /** 6 面の接続。64 通り。 */
    private static final List<BlockProperty<Boolean>> CONNECTIONS = Arrays.stream(Direction.values())
            .map(side -> BlockProperty.bool(side.name().toLowerCase(Locale.ROOT))).collect(Collectors.toList());
    private static final List<BlockProperty<?>> PROPERTIES = new ArrayList<>(Arrays.asList(FACING, DIRECTION, LIT, LEVEL));

    static {
        PROPERTIES.addAll(CONNECTIONS);
    }

    static final DataField<String> LABEL = DataField.of("label", DataType.STRING, "none").keptOnItem();
    private static final DataField<Long> ENERGY = DataField.of("energy", DataType.LONG, 0L);
    private static final DataField<Integer> PERCENT = DataField.of("percent", DataType.INT, 1).validIf(value -> value >= 0 && value <= 100);
    private static final DataField<Boolean> CLOSED = DataField.of("closed", DataType.BOOL, false);
    private static final DataField<Integer> LOADS = DataField.of("loads", DataType.INT, 0);
    private static final DataField<Integer> TICKS = DataField.of("ticks", DataType.INT, 0);
    private static final DataField<Integer> NEIGHBORS = DataField.of("neighbors", DataType.INT, 0);
    private static final List<DataField<?>> FIELDS = Arrays.asList(LABEL, ENERGY, PERCENT, CLOSED, LOADS, TICKS, NEIGHBORS,
            PoweredMachine.PROGRESS, PoweredMachine.DURATION, PoweredMachine.RECIPE, Links.OWNER, Links.CALLS, Links.STRENGTH);
    private static final CacheKey<int[]> USES = CacheKey.of(() -> new int[1]);

    /** 面の扱いを決めない、ただの入れ物。 */
    private static final SlotsDef CHEST = SlotsDef.create("slots", 5);
    /** 0 番は丸石だけ、1 番は 16 個まで、2 番は取り出すだけ。正面は閉じ、下は取り出すだけ、ほかは入れるだけ。 */
    private static final SlotsDef MACHINE = SlotsDef.create("slots", 3)
            .accept(0, item -> item.toString().equals("minecraft:cobblestone"))
            .limit(1, 16)
            .output(2)
            .connect(Machines::machineSide);
    /** int に入らない量を蓄える。 */
    private static final EnergyDef CHEST_POWER = EnergyDef.create("power", 5_000_000_000L).keptOnItem();
    private static final EnergyDef MACHINE_POWER = EnergyDef.create("power", 10_000).maxInsert(200).maxExtract(50).connect(Machines::machineSide);
    private static final TankDef CHEST_TANK = TankDef.create("tank", 10_000).keptOnItem();
    private static final TankDef MACHINE_TANK = TankDef.create("tank", 4000).accept(fluid -> fluid.toString().equals("minecraft:water")).connect(Machines::machineSide);

    /** 画面だけで使う、54 枠と 108 枠の入れ物。 */
    private static final SlotsDef CRATE = SlotsDef.create("slots", 54);
    private static final SlotsDef VAULT = SlotsDef.create("slots", 108);

    static final List<Handle<CrossBlockEntityType>> TYPES = new ArrayList<>();
    static final Map<String, Handle<CrossBlock>> REPLACEMENTS = new HashMap<>();
    private static final List<Handle<CrossScreen>> SCREENS = new ArrayList<>();
    /** 呼ばれた処理の順。 */
    private static final List<String> LOG = new ArrayList<>();
    static Recipes recipes;
    private static Links links;
    /** 最後に画面を開いたプレイヤーが、その場所と、ワールドの境界の外を書き換えてよいか。 */
    private static String edit = "";

    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        r.block("pointer", block().facing(FACING, Placement.TOWARD_PLAYER).property(LIT).property(LEVEL).sound(BlockSound.WOOD));
        r.block("arrow", block().facing(DIRECTION, Placement.CLICKED_FACE).sound(BlockSound.GRASS));
        r.block("watcher", block().facing(DIRECTION, Placement.TOWARD_PLAYER).sound(BlockSound.GRAVEL));
        r.block("hook", block().shape(BlockShape.box(0, 4, 0, 16, 12, 16)).facing(FACING, Placement.CLICKED_FACE).sound(BlockSound.SAND).tool(ToolType.HOE));

        BlockEntities entities = ctx.module(BlockEntities.class);
        Handle<CrossBlock> chest = r.block("chest", block().creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).facing(FACING, Placement.TOWARD_PLAYER).property(LIT).onUse(Machines::useChest));
        TYPES.add(entities.attach(chest, BlockEntityDef.create().data(LABEL, ENERGY, PERCENT, CLOSED).items(CHEST).energy(CHEST_POWER).tank(CHEST_TANK)));

        Handle<CrossBlock> machine = r.block("machine", block().creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).facing(FACING, Placement.TOWARD_PLAYER).property(LIT).onUse(Machines::openScreen));
        TYPES.add(entities.attach(machine, BlockEntityDef.create().data(ENERGY, PERCENT, CLOSED, LOADS, TICKS, NEIGHBORS).items(MACHINE).energy(MACHINE_POWER).tank(MACHINE_TANK)
                .onLoad(be -> {
                    be.set(LOADS, be.get(LOADS) + 1);
                    log(be, "load");
                })
                .onNeighborChanged(be -> {
                    be.set(NEIGHBORS, be.get(NEIGHBORS) + 1);
                    log(be, "neighbor");
                })
                .onServerTick(Machines::tick)
                .onUnload(be -> log(be, "unload"))));
        REPLACEMENTS.put("chest", chest);
        REPLACEMENTS.put("machine", machine);

        for (String name : Arrays.asList("crate", "vault")) {
            Handle<CrossBlock> container = r.block(name, block().creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).facing(FACING, Placement.TOWARD_PLAYER).onUse(Machines::openScreen));
            TYPES.add(entities.attach(container, BlockEntityDef.create().items(name.equals("crate") ? CRATE : VAULT)));
        }
        Screens screens = ctx.module(Screens.class);
        SCREENS.add(screens.screen(TYPES.get(1), ScreenDef.create(176, 166)
                .slot(MACHINE, 0, 44, 35).slot(MACHINE, 1, 62, 35).slot(MACHINE, 2, 116, 35).playerInventory(8, 84)
                // 32 ビットに収まらない値と、閉じている間は最大値が 0 になる値
                .arrow(86, 35, be -> be.get(ENERGY), be -> 10_000_000_000L)
                .arrow(86, 55, be -> be.get(PERCENT), be -> be.get(CLOSED) ? 0 : 100)));
        SCREENS.add(screens.screen(TYPES.get(2), ScreenDef.create(176, 222).slots(CRATE, 0, 9, 6, 8, 18).playerInventory(8, 140)));
        SCREENS.add(screens.screen(TYPES.get(3), ScreenDef.create(230, 276).slots(VAULT, 0, 12, 9, 8, 18).playerInventory(35, 194)));

        BlockDef conduit = block().creativeTab(CreativeTab.FUNCTIONAL_BLOCKS);
        CONNECTIONS.forEach(conduit::property);
        // 光線は出さない。lens と合わせて 2 種類にし、描画を種類ごとに登録できることを、クライアントの起動で見る
        TYPES.add(entities.attach(r.block("conduit", conduit), BlockEntityDef.create().beams()));

        REPLACEMENTS.put("lamp", r.block("lamp", block().creativeTab(CreativeTab.FUNCTIONAL_BLOCKS).property(LIT).light(state -> state.get(LIT) ? 15 : 4)));
        r.block("tin_ore", block().creativeTab(CreativeTab.NATURAL_BLOCKS).tags("cf:ores/tin"));
        r.item("tin_ingot", ItemDef.create().tags("cf:ingots/tin"));
        Handle<CrossItem> gear = r.item("tin_gear", ItemDef.create().tags("cf:gears/tin"));

        recipes = ctx.module(Recipes.class);
        TYPES.add(new PoweredMachine(ctx, "electric_furnace", "electric_smelting", 1, 1, true).type);
        TYPES.add(new PoweredMachine(ctx, "crusher", "crushing", 2, 2, false).type);
        TYPES.add(new Battery(ctx).type);
        TYPES.add(new Ledger(ctx).type);
        Mixer mixer = new Mixer(ctx);
        if (mixer.type != null) {
            TYPES.add(mixer.type);
        }

        Map<Direction, BlockProperty<Boolean>> sides = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            sides.put(side, CONNECTIONS.get(side.ordinal()));
        }
        links = new Links(ctx, sides, LOG::add);

        DataKey<String> command = r.dataKey("command", DataType.STRING, "");
        DataKey<String> result = r.dataKey("result", DataType.STRING, "");
        Living living = new Living(ctx);
        Nature nature = new Nature(ctx);
        Flock flock = new Flock(ctx);
        Wyrm wyrm = new Wyrm(ctx, gear);
        new Tools(ctx);
        Garden.register(ctx);
        Shots shots = new Shots(ctx);
        Fighting fighting = new Fighting(ctx);
        Clay clay = new Clay(ctx, nature);
        new Catalogue(ctx, clay.squelch);
        new Counter(ctx, nature.items.get("file"));
        r.item("wand", ItemDef.create().creativeTab(CreativeTab.TOOLS_AND_UTILITIES).onUse(use -> {
            if (use.isClientWorld()) {
                return UseResult.SUCCESS;
            }
            String[] words = use.stack().get(command).split(" ");
            BlockPosition pos = position(words, 1);
            String[] args = Arrays.copyOfRange(words, 4, words.length);
            String answer = living.run(use, words[0], pos, args);
            if (answer == null) {
                answer = nature.run(use, words[0], pos, args);
            }
            if (answer == null) {
                answer = flock.run(use, words[0], pos, args);
            }
            if (answer == null) {
                answer = shots.run(use, words[0], pos, args);
            }
            if (answer == null) {
                answer = fighting.run(use.world(), words[0], pos);
            }
            if (answer == null) {
                answer = wyrm.run(use, words[0], pos, args);
            }
            if (answer == null) {
                answer = clay.run(use, words[0]);
            }
            use.stack().set(result, answer != null ? answer : run(use.world(), words[0], pos, args));
            return UseResult.SUCCESS;
        }).tooltip("item.showyard.wand.command", stack -> Arrays.asList(stack.get(command), stack.count()))
                .tooltip("item.showyard.wand.result", stack -> stack.get(result).isEmpty() ? null : Arrays.asList(stack.get(result))));
    }

    private static BlockDef block() {
        return BlockDef.create(BlockMaterial.STONE).strength(2.0f, 3.0f);
    }

    // ---- ブロックの処理

    private static PortMode machineSide(CrossBlockEntity be, Direction side) {
        return be.get(CLOSED) || side == be.state().get(FACING) ? PortMode.NONE : side == Direction.DOWN ? PortMode.EXTRACT : PortMode.INSERT;
    }

    private static UseResult openScreen(BlockUseContext use) {
        if (!use.isClientWorld()) {
            edit = use.player().mayEdit(use.position()) + " " + use.player().mayEdit(BlockPosition.of(30_000_000, 64, 0));
            Id block = use.world().blockState(use.position()).get().block();
            SCREENS.stream().filter(screen -> screen.id().equals(block)).forEach(screen -> screen.get().open(use.player(), use.position()));
        }
        return UseResult.SUCCESS;
    }

    /** 持っているものを入れる。素手なら、初めの 1 枠を受け取る。 */
    private static UseResult useChest(BlockUseContext use) {
        if (use.isClientWorld()) {
            return UseResult.SUCCESS;
        }
        ItemStorage items = find(use.world(), use.position()).items(CHEST);
        boolean taking = use.stack().isEmpty();
        for (int slot = 0; slot < items.size(); slot++) {
            if (!taking) {
                use.stack().shrink(items.insert(slot, use.stack()));
            } else if (items.giveTo(use.player(), slot) > 0) {
                break;
            }
        }
        return UseResult.SUCCESS;
    }

    /** lit の間は、上の入れ物から 1 個ずつ取り、output の枠から下の入れ物に 2 個ずつ出す。 */
    private static void tick(CrossBlockEntity be) {
        if (be.get(TICKS) == 0) {
            log(be, "tick");
        }
        be.set(TICKS, be.get(TICKS) + 1);
        if (be.state().get(LIT)) {
            ItemStorage items = be.items(MACHINE);
            be.itemPort(Direction.UP).ifPresent(up -> up.moveTo(items, 1, item -> true));
            be.itemPort(Direction.DOWN).ifPresent(down -> items.moveTo(down, 2, item -> true));
        }
    }

    private static void log(CrossBlockEntity be, String event) {
        LOG.add(event + "@" + be.position().x());
    }

    /** 処理に渡されたワールドが、どちら側のものか。 */
    static String side(CrossWorld world) {
        return world.isClient() ? "client" : "server";
    }

    // ---- wand の命令

    private static BlockPosition position(String[] words, int from) {
        return BlockPosition.of(Integer.parseInt(words[from]), Integer.parseInt(words[from + 1]), Integer.parseInt(words[from + 2]));
    }

    static CrossBlockEntity find(CrossWorld world, BlockPosition pos) {
        return TYPES.stream().map(type -> type.get().at(world, pos).orElse(null)).filter(be -> be != null).findFirst().orElse(null);
    }

    private static String run(CrossWorld world, String command, BlockPosition pos, String[] args) {
        if (command.equals("log")) {
            String log = String.join(" ", LOG);
            LOG.clear();
            return log;
        }
        if (command.equals("guests")) {
            return Guests.names();
        }
        if (command.equals("redstone")) {
            return String.valueOf(args.length == 0 ? world.redstonePower(pos) : world.redstonePower(pos, Direction.valueOf(args[0])));
        }
        if (command.equals("structure")) {
            return links.check(world, pos);
        }
        CrossBlockEntity be = find(world, pos);
        switch (command) {
            case "edit":
                return edit;
            case "at":
                return String.valueOf(be != null);
            case "get":
                return FIELDS.stream().filter(field -> Arrays.asList(args).contains(field.name()))
                        .map(field -> field + "=" + be.get(field)).collect(Collectors.joining(" "));
            case "put":
                return put(be, args[0], args[1]);
            case "cache":
                return String.valueOf(++be.cache(USES)[0]);
            case "replace":
                String facing = be.state().value("facing").isPresent() ? "facing" : "direction";
                return String.valueOf(be.replaceBlock(with(REPLACEMENTS.get(args[0]).get().defaultState(), facing, be.state().value(facing).get())));
            case "items":
                return items(be);
            case "drop":
                return String.valueOf(storage(be).drop(Integer.parseInt(args[0]), Integer.parseInt(args[1])));
            case "capacity":
                return power(be).capacity() + " " + tank(be).capacity();
            case "move":
                return move(be, args);
            case "peek":
                return be.itemPort(Direction.valueOf(args[0])).map(port -> port.contents() + " " + port.extractable()).orElse("none");
            case "orders":
                return be.get(Ledger.ORDERS);
            case "fuels":
                ItemStorage fuels = storage(be);
                return IntStream.range(0, fuels.size()).mapToObj(fuels::get)
                        .map(stack -> recipes.burnTime(stack) + (recipes.burnTime(stack) == recipes.burnTime(stack.itemId()) ? "" : "!")).collect(Collectors.joining(" "));
            case "power":
                return String.valueOf(power(be).stored());
            case "charge":
                return String.valueOf(power(be).add(Long.parseLong(args[0])));
            case "drain":
                return String.valueOf(power(be).consume(Long.parseLong(args[0])));
            case "send":
                return be.energyPort(Direction.valueOf(args[0])).map(to -> power(be).moveTo(to, Long.parseLong(args[1]))).map(String::valueOf).orElse("none");
            case "receive":
                return be.energyPort(Direction.valueOf(args[0])).map(from -> from.moveTo(power(be), Long.parseLong(args[1]))).map(String::valueOf).orElse("none");
            case "carry":
                // 管が、隣の入れ物から、別の隣に移す
                return be.itemPort(Direction.valueOf(args[0])).flatMap(from -> be.itemPort(Direction.valueOf(args[1])).map(to -> from.moveTo(to, Integer.parseInt(args[2]), item -> true)))
                        .map(String::valueOf).orElse("none");
            case "burn":
                return String.valueOf(Battery.burn(be));
            case "fluid":
                return tank(be).fluid().map(Id::path).orElse("empty") + " " + tank(be).amount();
            case "fill":
                return String.valueOf(tank(be).fill(Id.parse(args[0]), Integer.parseInt(args[1])));
            case "empty":
                return String.valueOf(tank(be).drain(Integer.parseInt(args[0])));
            case "pour":
                return be.fluidPort(Direction.valueOf(args[0])).map(to -> tank(be).moveTo(to, Integer.parseInt(args[1]), fluid -> true)).map(String::valueOf).orElse("none");
            case "suck":
                return be.fluidPort(Direction.valueOf(args[0])).map(from -> from.moveTo(tank(be), Integer.parseInt(args[1]), fluid -> true)).map(String::valueOf).orElse("none");
            case "mixer":
                return Mixer.describe(be);
            case "sample":
                return be.get(Mixer.SAMPLE);
            case "mode":
                be.set(Mixer.MODE, Integer.parseInt(args[0]));
                return "";
            default:
                return state(world, command, pos, args);
        }
    }

    private static String put(CrossBlockEntity be, String name, String value) {
        switch (name) {
            case "label": be.set(LABEL, value); break;
            case "energy": be.set(ENERGY, Long.parseLong(value)); break;
            case "percent": be.set(PERCENT, Integer.parseInt(value)); break;
            case "strength": be.set(Links.STRENGTH, Integer.parseInt(value)); break;
            case "calls": be.set(Links.CALLS, Integer.parseInt(value)); break;
            default: be.set(CLOSED, Boolean.parseBoolean(value));
        }
        return "";
    }

    static ItemStorage storage(CrossBlockEntity be) {
        return be.items(be.state().block().path().equals("chest") ? CHEST : MACHINE);
    }

    private static FluidStorage tank(CrossBlockEntity be) {
        return be.tank(be.state().block().path().equals("chest") ? CHEST_TANK : MACHINE_TANK);
    }

    private static EnergyStorage power(CrossBlockEntity be) {
        switch (be.state().block().path()) {
            case "chest": return be.energy(CHEST_POWER);
            case "machine": return be.energy(MACHINE_POWER);
            case "battery": return be.energy(Battery.POWER);
            default: return be.energy(PoweredMachine.ENERGY);
        }
    }

    private static String items(CrossBlockEntity be) {
        ItemStorage items = storage(be);
        List<String> filled = new ArrayList<>();
        for (int slot = 0; slot < items.size(); slot++) {
            CrossItemStack stack = items.get(slot);
            if (!stack.isEmpty()) {
                filled.add(slot + ":" + stack.itemId() + " x" + stack.count());
            }
        }
        return String.join(" ", filled);
    }

    /** 枠の中身を別の枠に移す。バニラの入れ物からは作れない置き方を用意するため。 */
    private static String move(CrossBlockEntity be, String[] args) {
        ItemStorage items = storage(be);
        int from = Integer.parseInt(args[0]);
        CrossItemStack stack = items.get(from);
        items.extract(from, stack.count());
        items.set(Integer.parseInt(args[1]), stack);
        return items(be);
    }

    private static String state(CrossWorld world, String command, BlockPosition pos, String[] args) {
        CrossBlockState state = world.blockState(pos).orElse(null);
        if (state == null) {
            return "unloaded";
        }
        switch (command) {
            case "read":
                return state.block() + Arrays.stream(args).map(name -> name + "=" + state.value(name).orElse("?"))
                        .collect(Collectors.joining(",", "[", "]"));
            case "set":
                return String.valueOf(world.setBlockState(pos, with(state, args[0], args[1])));
            case "copy":
                return String.valueOf(world.setBlockState(position(args, 0), state));
            default:
                throw new IllegalArgumentException(command);
        }
    }

    /** 名前と値の文字列から、定数の項目と値を選ぶ。 */
    private static CrossBlockState with(CrossBlockState state, String name, String value) {
        return PROPERTIES.stream().filter(property -> property.name().equals(name) && state.value(name).isPresent())
                .map(property -> with(state, property, value)).findFirst().get();
    }

    private static <T> CrossBlockState with(CrossBlockState state, BlockProperty<T> property, String value) {
        return property.values().stream().filter(choice -> choice.toString().equalsIgnoreCase(value))
                .map(choice -> state.with(property, choice)).findFirst().get();
    }
}
