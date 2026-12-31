package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 隣とつながるブロックの手順。形、隣の知らせ、信号、アイテムの無いブロック、複数のブロックで組む形。 */
final class TckConnections {
    private static final BlockPosition AREA = BlockPosition.of(32, 100, 0);
    /** 再起動のあとまで残す、信号と、その東のランプ。 */
    private static final BlockPosition KEPT = at(12, 1, 13);
    /** まわりに、ほかに読み込むものの無い場所。 */
    private static final BlockPosition FAR = BlockPosition.of(3208, 100, 3208);
    private static final String[] SIDES = {"down", "up", "north", "south", "west", "east"};
    /** 1 辺がこの数の、管の格子。 */
    private static final int GRID = 10;

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;

    TckConnections(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        load(steps, AREA);
        pipes(steps);
        ownChange(steps);
        grid(steps);
        signals(steps);
        dust(steps);
        steps.then(this::placing);
        steps.then(this::withoutItem);
        steps.then(this::structure);
        load(steps, FAR);
        structureAtTheEdge(steps);
        steps.then(() -> world.force(FAR, false));
        steps.then(() -> signal(KEPT, 7));
    }

    void afterRestart(TckSteps steps) {
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        steps.ticks(10);
        steps.then(() -> {
            seen.put("signal", wand.ask("get", KEPT, "strength") + " " + lamp(KEPT, 1) + " " + lamp(KEPT, -1));
            seen.put("pipe", wand.ask("read", at(2, 1, 2), SIDES));
        });
    }

    private void load(TckSteps steps, BlockPosition pos) {
        steps.then(() -> world.force(pos, true));
        steps.until("チャンクの読み込み " + pos, () -> world.isLoaded(pos));
    }

    // ---- 形と接続

    /** 2 本の管。片方の隣に、バニラの入れ物を置いて壊す。 */
    private void pipes(TckSteps steps) {
        BlockPosition pipe = at(2, 1, 2);
        steps.then(() -> {
            set(pipe, "minecraft:stone");
            seen.put("shape.stone", world.shapeAt(pipe));
            set(at(1, 1, 2), "minecraft:stone");
            place(pipe, "pipe");
            place(at(3, 1, 2), "pipe");
        });
        steps.ticks(5);
        steps.then(() -> {
            seen.put("pipe.joined", wand.ask("read", pipe, SIDES) + " " + world.stateAt(at(3, 1, 2)));
            seen.put("pipe.shape", world.shapeAt(pipe));
            set(at(2, 1, 3), "minecraft:chest");
        });
        steps.ticks(5);
        steps.then(() -> {
            seen.put("pipe.chest.placed", wand.ask("read", pipe, SIDES));
            set(at(2, 1, 3), "minecraft:air");
        });
        steps.ticks(5);
        steps.then(() -> seen.put("pipe.chest.broken", wand.ask("read", pipe, SIDES)));
    }

    /** 自分の状態を変えても、自分には知らせが来ない。隣には来る。 */
    private void ownChange(TckSteps steps) {
        BlockPosition pipe = at(6, 1, 2);
        BlockPosition next = at(7, 1, 2);
        int[] before = new int[2];
        steps.then(() -> {
            place(pipe, "pipe");
            place(next, "pipe");
        });
        steps.ticks(5);
        steps.then(() -> {
            before[0] = calls(pipe);
            before[1] = calls(next);
            wand.ask("set", pipe, "up", "true");
        });
        steps.ticks(5);
        steps.then(() -> seen.put("pipe.ownChange", "self " + (calls(pipe) - before[0]) + " neighbor " + (calls(next) - before[1])
                + " " + wand.ask("read", pipe, "up")));
    }

    /** 管を並べても知らせ合いが止まり、1 本を壊しても、まわりだけが調べ直す。 */
    private void grid(TckSteps steps) {
        int[] before = new int[1];
        steps.then(() -> fill(at(3, 8, 3), at(2 + GRID, 8, 2 + GRID), TckWand.MOD + ":pipe"));
        steps.ticks(10);
        steps.then(() -> before[0] = gridCalls());
        steps.ticks(20);
        steps.then(() -> {
            seen.put("grid.settled", gridCalls() == before[0]);
            set(at(8, 8, 8), "minecraft:air");
        });
        steps.ticks(20);
        steps.then(() -> {
            // 壊した 1 本の 4 つの隣と、その隣まで
            int calls = gridCalls() - before[0];
            seen.put("grid.broken", calls >= 4 && calls <= 4 + 4 * 4 ? "near" : "calls " + calls);
            seen.put("grid.state", wand.ask("read", at(7, 8, 8), SIDES));
        });
    }

    /** 壊す場所を除いた合計。 */
    private int gridCalls() {
        int calls = 0;
        for (int i = 0; i < GRID * GRID; i++) {
            BlockPosition pos = at(3 + i / GRID, 8, 3 + i % GRID);
            calls += pos.equals(at(8, 8, 8)) ? 0 : calls(pos);
        }
        return calls;
    }

    private int calls(BlockPosition pos) {
        return Integer.parseInt(wand.ask("get", pos, "calls").split("=")[1]);
    }

    // ---- 信号

    /** 両側にランプを置く。ランプが消えるのは 4 tick あと。 */
    private void signals(TckSteps steps) {
        BlockPosition pos = at(3, 1, 6);
        steps.then(() -> signal(pos, 7));
        lamps(steps, pos, "signal.east");
        steps.then(() -> {
            BlockPosition lamp = at(4, 1, 6);
            seen.put("signal.power", wand.ask("redstone", lamp) + " " + wand.ask("redstone", lamp, "WEST") + " " + wand.ask("redstone", lamp, "UP")
                    + " " + wand.ask("redstone", at(2, 1, 6), "EAST"));
            wand.ask("set", pos, "direction", "west");
        });
        lamps(steps, pos, "signal.turned");
        steps.then(() -> seen.put("signal.replace", wand.ask("replace", pos, "signal_copy") + " " + world.stateAt(pos)));
        lamps(steps, pos, "signal.replaced");
        steps.then(() -> wand.ask("put", pos, "strength", "0"));
        lamps(steps, pos, "signal.zero");
        steps.then(() -> wand.ask("put", pos, "strength", "15"));
        lamps(steps, pos, "signal.on");
        steps.then(() -> set(pos, "minecraft:air"));
        lamps(steps, pos, "signal.broken");
    }

    private void signal(BlockPosition pos, int strength) {
        set(at(pos, -1), "minecraft:redstone_lamp");
        set(at(pos, 1), "minecraft:redstone_lamp");
        place(pos, "signal[direction=east]");
        wand.ask("put", pos, "strength", String.valueOf(strength));
    }

    private void lamps(TckSteps steps, BlockPosition pos, String name) {
        steps.ticks(8);
        steps.then(() -> seen.put(name, "east " + lamp(pos, 1) + " west " + lamp(pos, -1)));
    }

    private String lamp(BlockPosition pos, int side) {
        // 1.12.2 では、点いたランプは lit_redstone_lamp という別のブロック
        String state = world.stateAt(at(pos, side));
        return state.contains("lit=true") || state.contains(":lit_") ? "lit" : "dark";
    }

    /** 点いたままのダストの強さだけが変わっても、隣に知らせが来る。 */
    private void dust(TckSteps steps) {
        BlockPosition signal = at(1, 1, 10);
        BlockPosition pipe = at(4, 1, 10);
        int[] before = new int[1];
        steps.then(() -> {
            fill(at(1, 0, 10), at(4, 0, 10), "minecraft:stone");
            place(signal, "signal[direction=east]");
            set(at(2, 1, 10), "minecraft:redstone_wire");
            set(at(3, 1, 10), "minecraft:redstone_wire");
            place(pipe, "pipe");
            wand.ask("put", signal, "strength", "9");
        });
        steps.ticks(5);
        steps.then(() -> {
            seen.put("dust.strong", wand.ask("redstone", pipe, "WEST"));
            before[0] = calls(pipe);
            wand.ask("put", signal, "strength", "5");
        });
        steps.ticks(5);
        steps.then(() -> seen.put("dust.weak", wand.ask("redstone", pipe, "WEST") + " called " + (calls(pipe) > before[0])));
    }

    // ---- 置くことと壊すこと

    private void placing() {
        BlockPosition ground = at(8, 0, 6);
        BlockPosition pos = at(8, 1, 6);
        set(ground, "minecraft:stone");
        host.holdNew(Id.of(TckWand.MOD, "pipe"));
        world.rightClick(ground, Direction.UP, 0, 0);
        String owner = wand.ask("get", pos, "owner");
        seen.put("placed.player", owner.startsWith("owner=") && !owner.equals("owner=none") && !owner.equals("owner="));
        seen.put("placed.drops", drops(pos));
        place(pos, "pipe");
        seen.put("placed.command", wand.ask("get", pos, "owner"));
        set(pos, "minecraft:air");
        takeDrops(pos);
    }

    /** 壊したときに落ちるのは、中身だけ。どの面からも、面を言わなくても、中身は取り出せない。 */
    private void withoutItem() {
        BlockPosition pos = at(10, 1, 6);
        place(pos, "signal");
        host.hold(TckBlockEntities.stack("minecraft:stone", 3));
        world.rightClick(pos, Direction.UP, 0, 0);
        seen.put("hidden.held", TckBlockEntities.describe(host.held()));
        seen.put("hidden.unspecified", world.port(pos, null).map(port -> String.valueOf(port.extract(0, 3, false))).orElse("none"));
        String item;
        try {
            host.holdNew(Id.of(TckWand.MOD, "signal"));
            item = "registered";
        } catch (RuntimeException e) {
            item = "none";
        }
        seen.put("hidden.item", item);
        seen.put("hidden.drops", drops(pos));
    }

    private String drops(BlockPosition pos) {
        host.holdNew(Id.of("minecraft", "diamond_pickaxe"));
        world.breakBlock(pos);
        return takeDrops(pos);
    }

    private String takeDrops(BlockPosition pos) {
        return world.takeDrops(pos).stream().map(TckBlockEntities::describe).sorted().collect(Collectors.joining(" "));
    }

    // ---- 複数のブロックで組む形

    /** 正面は北。下から、れんがの床、中が空の段（1 か 2 回）、ネザーれんがの屋根。どこかに 1 つだけ金ブロックがあってよい。 */
    private void structure() {
        BlockPosition controller = at(12, 1, 6);
        build(controller, 1, 1);
        seen.put("structure.formed", wand.ask("structure", controller));
        fill(at(controller, -1, 2, 0), at(controller, 1, 2, 2), "minecraft:stone_bricks");
        set(at(controller, 0, 2, 1), "minecraft:air");
        fill(at(controller, -1, 3, 0), at(controller, 1, 3, 2), "minecraft:nether_bricks");
        seen.put("structure.tall", wand.ask("structure", controller));
        set(at(controller, 1, 0, 2), "minecraft:gold_block");
        seen.put("structure.gold", wand.ask("structure", controller));
        set(at(controller, -1, 0, 2), "minecraft:gold_block");
        seen.put("structure.twoGold", wand.ask("structure", controller));
        set(at(controller, -1, 0, 2), "minecraft:mossy_stone_bricks");
        seen.put("structure.mossy", wand.ask("structure", controller));
        set(at(controller, -1, 0, 2), "minecraft:stone_bricks");
        set(at(controller, 0, 3, 1), "minecraft:air");
        seen.put("structure.roof", wand.ask("structure", controller));
        // 屋根にはめた lamp は、点いているときだけ認める
        set(at(controller, 0, 3, 1), TckWand.MOD + ":lamp");
        seen.put("structure.lamp.off", wand.ask("structure", controller));
        wand.ask("set", at(controller, 0, 3, 1), "lit", "true");
        seen.put("structure.lamp.on", wand.ask("structure", controller));
    }

    /**
     * 東の列だけが、読み込まれていないチャンクに入る場所。ブロックを置くと、ゲームが隣のチャンクを少しの間だけ読み込む。
     * 外れなければ、まわりのチャンクがまだそろっていなかったので、もっと東の端で組み直す。
     */
    private void structureAtTheEdge(TckSteps steps) {
        BlockPosition[] controller = new BlockPosition[1];
        int[] waited = {0};
        steps.until("東のチャンクが外れる", () -> {
            if (waited[0]++ % 60 == 0) {
                int x = FAR.x();
                while (world.isLoaded(BlockPosition.of(x + 1, FAR.y(), FAR.z()))) {
                    x++;
                }
                controller[0] = BlockPosition.of(x, FAR.y(), FAR.z());
                build(controller[0], 1, 0);
                world.force(at(controller[0], 1), false);
                return false;
            }
            return !world.isLoaded(at(controller[0], 1));
        });
        steps.then(() -> {
            seen.put("edge.unknown", wand.ask("structure", controller[0]) + " " + world.isLoaded(at(controller[0], 1)));
            set(at(controller[0], 0, 2, 2), "minecraft:stone");
            world.force(at(controller[0], 1), false);
        });
        steps.until("東のチャンクが外れる", () -> !world.isLoaded(at(controller[0], 1)));
        steps.then(() -> seen.put("edge.broken", wand.ask("structure", controller[0]) + " " + world.isLoaded(at(controller[0], 1))));
    }

    /** @param east 東へ、どの列まで置くか */
    private void build(BlockPosition controller, int middle, int east) {
        fill(at(controller, -1, 0, 0), at(controller, east, middle, 2), "minecraft:stone_bricks");
        set(at(controller, 0, 1, 1), "minecraft:air");
        set(at(controller, 0, 1, 2), "minecraft:glass");
        fill(at(controller, -1, middle + 1, 0), at(controller, east, middle + 1, 2), "minecraft:nether_bricks");
    }

    // ---- 道具

    private static BlockPosition at(int x, int y, int z) {
        return at(AREA, x, y, z);
    }

    private static BlockPosition at(BlockPosition from, int x) {
        return at(from, x, 0, 0);
    }

    private static BlockPosition at(BlockPosition from, int x, int y, int z) {
        return TckBlockEntities.at(from, x, y, z);
    }

    private void place(BlockPosition pos, String block) {
        set(pos, TckWand.MOD + ":" + block);
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + block);
    }

    private void fill(BlockPosition from, BlockPosition to, String block) {
        world.command("fill " + TckWand.words(from) + " " + TckWand.words(to) + " " + block);
    }
}
