package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/** データとインベントリを持つブロックの手順。中身の出し入れは、ホッパーやほかの MOD と同じ口を通す。 */
final class TckBlockEntities {
    private static final BlockPosition AREA = BlockPosition.of(16, 100, 16);
    /** 壊す場所。爆発がほかの試験に届かないように離す。 */
    private static final BlockPosition BREAK = BlockPosition.of(56, 100, 24);
    /** 読み込んだり外したりするチャンク。 */
    private static final BlockPosition FAR = BlockPosition.of(648, 100, 8);
    private static final BlockPosition KEPT_CHEST = at(1, 0, 1);
    private static final BlockPosition KEPT_MACHINE = at(14, 0, 1);

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    private final List<String> log = new ArrayList<>();

    TckBlockEntities(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        load(steps, AREA);
        load(steps, BREAK);
        steps.then(this::data);
        steps.then(this::use);
        hoppers(steps);
        steps.then(this::faces);
        steps.then(this::stacking);
        steps.then(this::randomMoves);
        transfers(steps);
        breaking(steps);
        unloading(steps);
        damagedSaves(steps);
        steps.then(this::conduits);
    }

    void afterRestart(TckSteps steps) {
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        // チャンクが読めても、隣が揃うまで tick は来ない
        steps.until("読み直した machine の tick", () -> !wand.ask("get", KEPT_MACHINE, "loads").equals("loads=1"));
        steps.ticks(5);
        steps.then(() -> {
            seen.put("chest", wand.ask("get", KEPT_CHEST, "label", "energy", "percent", "closed") + " | " + contents(KEPT_CHEST));
            seen.put("chest.state", world.stateAt(KEPT_CHEST));
            seen.put("machine.loads", wand.ask("get", KEPT_MACHINE, "loads"));
            seen.put("conduits.changed", changedConduits());
        });
    }

    private void load(TckSteps steps, BlockPosition pos) {
        steps.then(() -> world.force(pos, true));
        steps.until("チャンクの読み込み " + pos, () -> world.isLoaded(pos));
        steps.ticks(5);
    }

    // ---- データと状態

    private void data() {
        place(KEPT_CHEST, "chest");
        String[] names = {"label", "energy", "percent", "closed"};
        seen.put("data.default", wand.ask("get", KEPT_CHEST, names));
        wand.ask("put", KEPT_CHEST, "label", "日本語");
        wand.ask("put", KEPT_CHEST, "energy", "5000000000");
        wand.ask("put", KEPT_CHEST, "percent", "70");
        wand.ask("put", KEPT_CHEST, "closed", "true");
        insert(KEPT_CHEST, 0, stack("minecraft:stone", 40));
        insert(KEPT_CHEST, 3, probe(1, 2));
        seen.put("data.set", wand.ask("get", KEPT_CHEST, names));
        seen.put("cache", wand.ask("cache", KEPT_CHEST) + " " + wand.ask("cache", KEPT_CHEST));

        // 状態が変わっただけでは、中身は残る
        seen.put("state.changed", wand.ask("set", KEPT_CHEST, "facing", "east") + " " + wand.ask("set", KEPT_CHEST, "lit", "true")
                + " " + world.stateAt(KEPT_CHEST));
        seen.put("state.contents", wand.ask("get", KEPT_CHEST, names) + " | " + contents(KEPT_CHEST));
        seen.put("state.drops", drops(KEPT_CHEST));

        place(KEPT_MACHINE, "machine");
    }

    /** 右クリックで入れて、素手で取り出す。 */
    private void use() {
        BlockPosition pos = at(5, 0, 1);
        place(pos, "chest");
        host.holdNothing();
        host.hold(stack("minecraft:stone", 10));
        click(pos);
        seen.put("use.insert", contents(pos) + " | held " + describe(host.held()));
        host.holdNothing();
        click(pos);
        seen.put("use.take", contents(pos) + " | held " + describe(host.held()));
        for (int slot = 0; slot < 5; slot++) {
            insert(pos, slot, stack("minecraft:stone", slot == 4 ? 60 : 64));
        }
        click(pos);
        seen.put("use.full", contents(pos) + " | held " + describe(host.held()));
        host.holdNothing();
    }

    private void click(BlockPosition pos) {
        world.rightClick(pos, Direction.UP, 0, 0);
    }

    // ---- 出し入れ

    private void hoppers(TckSteps steps) {
        BlockPosition through = at(3, 1, 5);
        BlockPosition into = at(7, 1, 5);
        BlockPosition full = at(11, 1, 5);
        steps.then(() -> {
            for (BlockPosition pos : List.of(through, into, full)) {
                place(pos, "chest");
                world.command("setblock " + words(up(pos)) + " minecraft:hopper[facing=down]");
                world.putItem(up(pos), 0, "minecraft:stone", 3);
            }
            world.command("setblock " + words(down(through)) + " minecraft:hopper[facing=down]");
            for (int slot = 0; slot < 5; slot++) {
                insert(full, slot, stack("minecraft:ender_pearl", 16));
            }
        });
        steps.ticks(60);
        steps.then(() -> {
            seen.put("hopper.through", contents(up(through)) + " | " + contents(through) + " | " + contents(down(through)));
            seen.put("hopper.into", contents(up(into)) + " | " + contents(into));
            seen.put("hopper.full", contents(up(full)) + " | " + contents(full));
        });
    }

    /** 枠と面の決まり。machine は、正面が閉じ、下から取り出し、ほかから入れる。 */
    private void faces() {
        BlockPosition pos = at(3, 0, 9);
        place(pos, "machine");
        insert(pos, 1, stack("minecraft:stone", 5));
        wand.ask("move", pos, "1", "2");
        seen.put("faces.north", describeFaces(pos));
        wand.ask("set", pos, "facing", "east");
        seen.put("faces.east", describeFaces(pos));

        TckPort kept = world.port(pos, Direction.UP).get();
        boolean[] invalidated = {false};
        world.onPortInvalidated(pos, Direction.UP, () -> invalidated[0] = true);
        wand.ask("put", pos, "closed", "true");
        seen.put("faces.closed", describeFaces(pos));
        seen.put("faces.closed.kept", "invalidated=" + invalidated[0] + " insert " + kept.insert(1, stack("minecraft:stone", 1), true));
        wand.ask("put", pos, "closed", "false");
        seen.put("faces.opened", describeFaces(pos));
        seen.put("faces.contents", wand.ask("items", pos));
    }

    /** 面ごとに、入れられる数（0 番に丸石、0 番に石、1 番に石、2 番に石）と、出せる数（2 番）。試すだけで、中身は変えない。 */
    private List<String> describeFaces(BlockPosition pos) {
        List<String> faces = new ArrayList<>();
        for (int i = 0; i <= Direction.values().length; i++) {
            Direction side = i == 0 ? null : Direction.values()[i - 1];
            faces.add((side == null ? "unspecified" : side) + " " + world.port(pos, side).map(port ->
                    port.size() + " insert " + port.insert(0, stack("minecraft:cobblestone", 64), false)
                            + " " + port.insert(0, stack("minecraft:stone", 64), false)
                            + " " + port.insert(1, stack("minecraft:stone", 64), false)
                            + " " + port.insert(2, stack("minecraft:stone", 64), false)
                            + " extract " + port.extract(2, 64, false)).orElse("none"));
        }
        return faces;
    }

    private void stacking() {
        BlockPosition pos = at(7, 0, 9);
        place(pos, "chest");
        seen.put("stacking.first", insert(pos, 0, probe(1, 1)));
        seen.put("stacking.otherData", insert(pos, 0, probe(2, 1)));
        seen.put("stacking.noData", insert(pos, 0, stack(TckMod.PROBE.toString(), 1)));
        seen.put("stacking.sameData", insert(pos, 0, probe(1, 1)));
        seen.put("stacking.contents", contents(pos));
    }

    /** 2 つの面から、確定と取り消しを混ぜて出し入れする。どの操作のあとも、手元と中身の合計は変わらない。 */
    private void randomMoves() {
        BlockPosition pos = at(11, 0, 9);
        place(pos, "chest");
        List<CrossItemStack> kinds = List.of(stack("minecraft:stone", 1), stack("minecraft:ender_pearl", 1), probe(1, 1), probe(2, 1));
        int[] pool = {1000, 1000, 1000, 1000};
        int problems = 0;
        int moved = 0;
        Random random = new Random(42);
        for (int i = 0; i < 2000; i++) {
            TckPort port = world.port(pos, random.nextBoolean() ? Direction.UP : Direction.NORTH).get();
            int slot = random.nextInt(port.size());
            int count = random.nextInt(70) + 1;
            boolean commit = random.nextBoolean();
            String before = contents(pos);
            if (random.nextBoolean()) {
                int kind = random.nextInt(kinds.size());
                int inserted = port.insert(slot, copy(kinds.get(kind), count), commit);
                pool[kind] -= commit ? inserted : 0;
                moved += commit ? inserted : 0;
            } else {
                CrossItemStack stack = port.get(slot);
                int extracted = port.extract(slot, count, commit);
                if (commit && extracted > 0) {
                    pool[kindOf(kinds, stack)] += extracted;
                    moved += extracted;
                }
            }
            if (!commit && !contents(pos).equals(before)) {
                problems++;
            }
            int[] total = pool.clone();
            for (int s = 0; s < port.size(); s++) {
                if (!port.get(s).isEmpty()) {
                    total[kindOf(kinds, port.get(s))] += port.get(s).count();
                }
            }
            for (int sum : total) {
                problems += sum == 1000 ? 0 : 1;
            }
        }
        seen.put("random.problems", problems);
        seen.put("random.moved", moved);
        seen.put("random.contents", contents(pos));
        world.checkTransactions(pos, Direction.UP, Direction.NORTH);
    }

    static int kindOf(List<CrossItemStack> kinds, CrossItemStack stack) {
        for (int kind = 0; kind < kinds.size(); kind++) {
            if (describe(copy(kinds.get(kind), stack.count())).equals(describe(stack))) {
                return kind;
            }
        }
        throw new IllegalStateException("入れていないものが入っています: " + describe(stack));
    }

    /** MOD が自分で、上のバニラのチェストから取り、下のチェストに入れる。 */
    private void transfers(TckSteps steps) {
        BlockPosition pos = at(3, 1, 13);
        steps.then(() -> {
            place(pos, "machine");
            world.command("setblock " + words(up(pos)) + " minecraft:chest");
            world.putItem(up(pos), 0, "minecraft:cobblestone", 5);
            world.putItem(up(pos), 1, "minecraft:dirt", 20);
            place(down(pos), "chest");
            insert(pos, 1, stack("minecraft:stone", 10));
            wand.ask("move", pos, "1", "2");
            wand.ask("set", pos, "lit", "true");
        });
        steps.ticks(40);
        // 丸石は 0 番、土は 1 番に 16 個まで
        steps.then(() -> {
            seen.put("transfer", contents(up(pos)) + " | " + wand.ask("items", pos) + " | " + contents(down(pos)));
            // 機械の下の面からは、完成品だけを取り出せる。上の箱は、バニラのもの
            wand.ask("set", pos, "lit", "false");
            insert(down(pos), 1, stack("minecraft:stone", 3));
            seen.put("transfer.read", wand.ask("peek", pos, "UP") + " | " + wand.ask("peek", pos, "DOWN") + " | " + wand.ask("peek", pos, "NORTH")
                    + " | " + wand.ask("peek", down(pos), "UP"));
            seen.put("transfer.read.after", contents(up(pos)) + " | " + wand.ask("items", pos) + " | " + contents(down(pos)));
        });
    }

    // ---- 壊れたとき

    private void breaking(TckSteps steps) {
        breakBy(steps, "hand", () -> {
            host.holdNew(Id.parse("minecraft:iron_pickaxe"));
            world.breakBlock(BREAK);
        });
        breakBy(steps, "explosion", () -> {
            world.command("setblock " + words(at(BREAK, 1, -1, 0)) + " minecraft:obsidian");
            world.command("summon minecraft:tnt " + words(at(BREAK, 1, 0, 0)) + " {Fuse:1s,fuse:1s}");
        });
        breakBy(steps, "setblock", () -> world.command("setblock " + words(BREAK) + " minecraft:air destroy"));
        breakBy(steps, "replaced", () -> world.command("setblock " + words(BREAK) + " minecraft:stone destroy"));
        breakBy(steps, "api", () -> wand.ask("copy", at(BREAK, 0, 5, 0), words(BREAK).split(" ")));
        // バニラのチェストと同じく、destroy を付けない /setblock は中身も消す
        breakBy(steps, "setblock.replace", () -> world.command("setblock " + words(BREAK) + " minecraft:air"));

        BlockPosition moved = at(BREAK, 3, 0, 0);
        steps.then(() -> {
            fillChest();
            world.command("clone " + words(BREAK) + " " + words(BREAK) + " " + words(moved) + " replace move");
        });
        steps.ticks(3);
        steps.then(() -> {
            seen.put("break.clone.move", world.stateAt(BREAK) + " | " + contents(moved) + " | " + contentDrops());
            world.command("setblock " + words(moved) + " minecraft:air");
        });

        // ブロックエンティティを持つブロックは、どの版のピストンでも動かない
        steps.then(() -> {
            fillChest();
            world.command("setblock " + words(at(BREAK, -1, 0, 0)) + " minecraft:piston[facing=east]");
            world.command("setblock " + words(at(BREAK, -2, 0, 0)) + " minecraft:redstone_block");
        });
        steps.ticks(10);
        steps.then(() -> {
            seen.put("break.piston", world.stateAt(at(BREAK, -1, 0, 0)) + " " + contents(BREAK) + " | " + contentDrops());
            for (int x = -2; x <= 0; x++) {
                world.command("setblock " + words(at(BREAK, x, 0, 0)) + " minecraft:air");
            }
        });
    }

    private void fillChest() {
        place(BREAK, "chest");
        insert(BREAK, 0, stack("minecraft:stone", 64));
        insert(BREAK, 1, stack("minecraft:ender_pearl", 16));
        insert(BREAK, 4, probe(1, 3));
    }

    private void breakBy(TckSteps steps, String name, Runnable action) {
        BooleanSupplier broken = () -> !world.stateAt(BREAK).startsWith(TckWand.MOD);
        steps.then(() -> {
            fillChest();
            action.run();
        });
        steps.until(name + " で壊れる", broken);
        steps.ticks(3);
        steps.then(() -> {
            seen.put("break." + name, contentDrops());
            world.command("setblock " + words(BREAK) + " minecraft:air");
        });
    }

    /** 落ちたもの。ブロック自身が落ちるかは壊し方で違うので除く。 */
    private String contentDrops() {
        return drops(BREAK).replaceAll(TckWand.MOD + ":chest x1(, )?", "").replaceAll(", $", "");
    }

    // ---- 読み込みと保存

    private void unloading(TckSteps steps) {
        BlockPosition chest = at(FAR, 4, 0, 0);
        load(steps, FAR);
        steps.then(() -> {
            place(FAR, "machine");
            place(chest, "chest");
            wand.ask("put", chest, "label", "far");
            insert(chest, 2, probe(2, 7));
            wand.ask("cache", chest);
        });
        steps.until("置いた machine の tick", () -> logged("tick@"));
        steps.then(() -> {
            seen.put("lifecycle.placed", takeLog() + " | " + wand.ask("get", FAR, "loads", "neighbors"));
            world.command("setblock " + words(up(FAR)) + " minecraft:stone");
            world.command("setblock " + words(at(FAR, 0, 0, 1)) + " minecraft:stone");
        });
        steps.until("隣の変化の通知", () -> logged("neighbor@"));
        steps.ticks(3);
        steps.then(() -> {
            seen.put("lifecycle.neighbors", takeLog() + " | " + wand.ask("get", FAR, "loads", "neighbors"));
            world.force(FAR, false);
        });
        // ゲームは、チャンクを使えなくしてから、手の空いたときに外す
        steps.until("チャンクが外れる", () -> logged("unload@"));
        steps.then(() -> {
            seen.put("lifecycle.unloaded", takeLog() + " | " + wand.ask("at", FAR) + " " + !world.isLoaded(FAR));
            world.force(FAR, true);
        });
        steps.until("読み直した machine の tick", () -> logged("load@"));
        steps.ticks(3);
        steps.then(() -> {
            seen.put("lifecycle.reloaded", takeLog() + " | " + wand.ask("get", FAR, "loads", "neighbors"));
            seen.put("lifecycle.contents", wand.ask("get", chest, "label") + " | " + contents(chest) + " | cache " + wand.ask("cache", chest)
                    + " | " + drops(FAR));
            world.command("setblock " + words(FAR) + " minecraft:air destroy");
            seen.put("lifecycle.broken", takeLog() + " | " + wand.ask("at", FAR));
            world.force(FAR, false);
        });
    }

    /** machine の処理が呼ばれた順のうち、FAR に置いたものの分をためる。 */
    private boolean logged(String event) {
        for (String entry : wand.ask("log", FAR).split(" ")) {
            if (entry.endsWith("@" + FAR.x())) {
                log.add(entry);
            }
        }
        return log.contains(event + FAR.x());
    }

    private String takeLog() {
        logged("");
        String taken = String.join(" ", log);
        log.clear();
        return taken;
    }

    /** コマンドで書き換えた、おかしな内容。アイテムの個数の名前は版で違うので、両方を書く。 */
    private void damagedSaves(TckSteps steps) {
        BlockPosition pos = at(9, 0, 1);
        steps.then(() -> {
            place(pos, "chest");
            insert(pos, 3, stack("minecraft:stone", 5));
            wand.ask("put", pos, "label", "kept");
            merge(pos, "data:{percent:500L,energy:\"x\",closed:7b}");
            seen.put("damaged.data", wand.ask("get", pos, "label", "energy", "percent", "closed") + " | " + contents(pos));
            merge(pos, "items:{slots:{\"0\":{id:\"minecraft:ender_pearl\",Count:64b,count:64},\"1\":{id:\"nosuch:item\",Count:1b,count:1},"
                    + "\"2\":\"text\",\"99\":{id:\"minecraft:dirt\",Count:5b,count:5}}}");
            seen.put("damaged.items", contents(pos));
        });
        steps.ticks(3);
        steps.then(() -> {
            seen.put("damaged.drops", drops(pos));
            merge(pos, "version:99L");
            seen.put("damaged.newerVersion", wand.ask("at", pos) + " " + world.port(pos, Direction.UP).isPresent());
        });
        steps.ticks(3);
        steps.then(() -> {
            merge(pos, "version:1L");
            seen.put("damaged.restored", wand.ask("get", pos, "label") + " | " + contents(pos) + " | " + drops(pos));
        });
    }

    private void merge(BlockPosition pos, String contents) {
        world.command("data merge block " + words(pos) + " {crossforge2:{" + contents + "}}");
    }

    // ---- 16 通りを超える状態

    private static final String[] CONNECTIONS = {"down", "east", "north", "south", "up", "west"};

    private static BlockPosition conduit(int bits) {
        return at(1 + bits % 8, 6, 1 + bits / 8);
    }

    private void conduits() {
        for (int bits = 0; bits < 64; bits++) {
            place(conduit(bits), "conduit");
            for (int i = 0; i < CONNECTIONS.length; i++) {
                wand.ask("set", conduit(bits), CONNECTIONS[i], String.valueOf((bits >> i & 1) != 0));
            }
        }
        seen.put("conduits.changed", changedConduits());
    }

    private List<String> changedConduits() {
        List<String> changed = new ArrayList<>();
        for (int bits = 0; bits < 64; bits++) {
            List<String> values = new ArrayList<>();
            for (int i = 0; i < CONNECTIONS.length; i++) {
                values.add(CONNECTIONS[i] + "=" + ((bits >> i & 1) != 0));
            }
            String expected = TckWand.MOD + ":conduit[" + String.join(",", values) + "]";
            String read = wand.ask("read", conduit(bits), CONNECTIONS);
            if (!read.equals(expected) || !world.stateAt(conduit(bits)).equals(expected)) {
                changed.add(expected + " -> " + read + " " + world.stateAt(conduit(bits)));
            }
        }
        return changed;
    }

    // ---- 道具

    private static BlockPosition at(int x, int y, int z) {
        return at(AREA, x, y, z);
    }

    static BlockPosition at(BlockPosition from, int x, int y, int z) {
        return BlockPosition.of(from.x() + x, from.y() + y, from.z() + z);
    }

    private static BlockPosition up(BlockPosition pos) {
        return at(pos, 0, 1, 0);
    }

    private static BlockPosition down(BlockPosition pos) {
        return at(pos, 0, -1, 0);
    }

    private static String words(BlockPosition pos) {
        return TckWand.words(pos);
    }

    void place(BlockPosition pos, String block) {
        world.command("setblock " + words(pos) + " " + TckWand.MOD + ":" + block);
    }

    int insert(BlockPosition pos, int slot, CrossItemStack stack) {
        return world.port(pos, Direction.UP).get().insert(slot, stack, true);
    }

    String contents(BlockPosition pos) {
        return contents(world, pos);
    }

    /** 上の面の口から見た中身。 */
    static String contents(TckWorld world, BlockPosition pos) {
        Optional<TckPort> port = world.port(pos, Direction.UP);
        if (!port.isPresent()) {
            return "none";
        }
        List<String> filled = new ArrayList<>();
        for (int slot = 0; slot < port.get().size(); slot++) {
            if (!port.get().get(slot).isEmpty()) {
                filled.add(slot + ":" + describe(port.get().get(slot)));
            }
        }
        return filled.isEmpty() ? "empty" : String.join(" ", filled);
    }

    static CrossItemStack stack(String id, int count) {
        return CrossForgeRuntime.get().backend().stacks().create(Id.parse(TckNames.local(id)), count).get();
    }

    static CrossItemStack copy(CrossItemStack stack, int count) {
        return CrossForgeRuntime.get().backend().stacks().copy(stack, count);
    }

    /** 同じアイテムでも、number が違えば重ならない。 */
    static CrossItemStack probe(int number, int count) {
        CrossItemStack stack = stack(TckMod.PROBE.toString(), count);
        stack.set(number(), number);
        return stack;
    }

    @SuppressWarnings("unchecked")
    static DataKey<Integer> number() {
        return (DataKey<Integer>) CrossForgeRuntime.get().dataKey(Id.of(TckMod.MOD_ID, "number"));
    }

    static String describe(CrossItemStack stack) {
        int number = stack.isEmpty() ? 0 : stack.get(number());
        return TckNames.modern(stack.itemId().toString()) + (number == 0 ? "" : "#" + number) + " x" + stack.count();
    }

    private String drops(BlockPosition pos) {
        return drops(world, pos);
    }

    /** 落ちたものを取り除き、種類ごとの合計を並べる。 */
    static String drops(TckWorld world, BlockPosition pos) {
        Map<String, Integer> counts = new TreeMap<>();
        for (CrossItemStack stack : world.takeDrops(pos)) {
            counts.merge(describe(stack).replaceAll(" x\\d+$", ""), stack.count(), Integer::sum);
        }
        List<String> lines = new ArrayList<>();
        counts.forEach((name, count) -> lines.add(name + " x" + count));
        return String.join(", ", lines);
    }
}
