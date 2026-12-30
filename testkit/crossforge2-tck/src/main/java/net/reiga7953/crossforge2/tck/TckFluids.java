package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 液体と、壊したときに中身を残すアイテムの手順。fluids.json に書き出す。chest のタンクは水も溶岩も 10,000 まで、machine のタンクは水だけを 4,000 まで入れる。
 * 場所は {@link TckBlockEntities} の試験場の中で、そちらの手順のあとに行う。
 */
final class TckFluids {
    private static final BlockPosition MACHINE = BlockPosition.of(17, 100, 31);
    private static final BlockPosition CHEST = BlockPosition.of(19, 101, 31);
    private static final BlockPosition RANDOM = BlockPosition.of(21, 100, 31);
    private static final BlockPosition KEPT = BlockPosition.of(23, 100, 31);
    private static final BlockPosition MIXER = BlockPosition.of(25, 100, 31);
    private static final BlockPosition KEPT_MIXER = BlockPosition.of(27, 100, 31);
    private static final BlockPosition UNTOUCHED = BlockPosition.of(29, 101, 31);
    /** 壊す場所と、その下の台。 */
    private static final BlockPosition BREAK = BlockPosition.of(56, 104, 24);
    private static final BlockPosition FLOOR = BlockPosition.of(56, 103, 24);
    private static final String WATER = "minecraft:water";
    private static final String LAVA = "minecraft:lava";

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final TckBlockEntities blocks;
    private final Map<String, Object> seen;

    TckFluids(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.blocks = new TckBlockEntities(host, seen);
        this.seen = seen;
    }

    /** 使えないターゲットの期待値は、ターゲットの名前のフォルダにある空の {@code fluids.json}。 */
    static boolean available;

    void firstRun(TckSteps steps) {
        steps.then(this::faces);
        steps.then(this::randomMoves);
        steps.then(this::neighbors);
        steps.then(this::hands);
        mixer(steps);
        steps.then(this::keptOnItem);
        steps.then(this::stacks);
        steps.then(this::replaced);
        exploded(steps);
        steps.then(() -> {
            blocks.place(KEPT, "chest");
            wand.ask("fill", KEPT, LAVA, "1234");
            blocks.place(KEPT_MIXER, "mixer");
            wand.ask("mode", KEPT_MIXER, "1");
            fluid(KEPT_MIXER, Direction.UP).insert(WATER, 999, true);
            fluid(KEPT_MIXER, Direction.UP).insert(LAVA, 4000, true);
            world.command("setblock " + TckWand.words(TckBlockEntities.at(UNTOUCHED, 0, -1, 0)) + " minecraft:stone");
            blocks.place(UNTOUCHED, "chest");
            wand.ask("fill", UNTOUCHED, LAVA, "77");
        });
        steps.ticks(3);
    }

    void afterRestart(TckSteps steps) {
        steps.then(() -> seen.put("fluid.kept", wand.ask("fluid", KEPT) + " | " + wand.ask("mixer", KEPT_MIXER)));
        // 読み込んだあとに触っていないブロックも、中身を残す
        steps.then(() -> {
            host.holdNew(Id.parse("minecraft:iron_pickaxe"));
            world.breakBlock(UNTOUCHED);
            seen.put("kept.untouched", placeHeld(chests(UNTOUCHED, new ArrayList<>()).get(0), TckBlockEntities.at(UNTOUCHED, 0, -1, 0)));
        });
    }

    // ---- 口

    /** machine は、正面が閉じ、下から取り出し、ほかから入れる。 */
    private void faces() {
        blocks.place(MACHINE, "machine");
        wand.ask("fill", MACHINE, WATER, "1000");
        seen.put("fluid.north", describeFaces());
        wand.ask("set", MACHINE, "facing", "east");
        seen.put("fluid.east", describeFaces());

        TckFluidPort up = fluid(MACHINE, Direction.UP);
        seen.put("fluid.accept", up.insert(LAVA, 10, true) + " " + up.insertWithData(WATER, 10) + " " + up.insert(WATER, 5000, true) + " " + up.contents());
        TckFluidPort down = fluid(MACHINE, Direction.DOWN);
        seen.put("fluid.extract", down.extract(LAVA, 10, true) + " " + down.extract(WATER, 3990, true) + " " + down.contents());

        boolean[] invalidated = {false};
        world.onFluidPortInvalidated(MACHINE, Direction.UP, () -> invalidated[0] = true);
        wand.ask("put", MACHINE, "closed", "true");
        seen.put("fluid.closed", describeFaces());
        seen.put("fluid.closed.kept", "invalidated=" + invalidated[0] + " insert " + up.insert(WATER, 100, true));
        wand.ask("put", MACHINE, "closed", "false");
    }

    /** 面ごとの、中身、入る量、出る量。試すだけで、中身は変えない。 */
    private List<String> describeFaces() {
        List<String> faces = new ArrayList<>();
        for (int i = 0; i <= Direction.values().length; i++) {
            Direction side = i == 0 ? null : Direction.values()[i - 1];
            faces.add((side == null ? "unspecified" : side) + " " + world.fluidPort(MACHINE, side).map(port ->
                    port.contents() + " insert " + port.insert(WATER, 9000, false) + " extract " + port.extract(WATER, 9000, false)).orElse("none"));
        }
        return faces;
    }

    /** 2 つの面から、確定と取り消しを混ぜて出し入れする。どの操作のあとも、種類ごとの合計は変わらない。 */
    private void randomMoves() {
        blocks.place(RANDOM, "chest");
        TckFluidPort[] ports = {fluid(RANDOM, Direction.UP), fluid(RANDOM, Direction.NORTH)};
        String[] fluids = {WATER, LAVA};
        Random random = new Random(7);
        int[] pool = {20_000, 20_000};
        int[] moves = new int[2];
        int problems = 0;
        for (int i = 0; i < 3000; i++) {
            TckFluidPort port = ports[random.nextInt(2)];
            int kind = random.nextInt(2);
            int amount = random.nextInt(8000);
            boolean commit = random.nextBoolean();
            boolean inserting = random.nextInt(5) < 2;
            int moved = inserting ? port.insert(fluids[kind], Math.min(amount, pool[kind]), commit) : port.extract(fluids[kind], amount, commit);
            if (commit) {
                pool[kind] += inserting ? -moved : moved;
                moves[kind] += moved > 0 ? 1 : 0;
            }
            String[] inside = wand.ask("fluid", RANDOM).split(" ");
            for (int k = 0; k < 2; k++) {
                int stored = fluids[k].endsWith(":" + inside[0]) ? Integer.parseInt(inside[1]) : 0;
                problems += moved >= 0 && moved <= amount && pool[k] + stored == 20_000 ? 0 : 1;
            }
        }
        seen.put("fluid.random.problems", problems);
        seen.put("fluid.random.used", moves[0] > 100 && moves[1] > 100);
    }

    /** MOD が自分で、隣のブロックとの間で移す。隣の口は、ほかの MOD のブロックと同じ問い合わせ方で見つかる。 */
    private void neighbors() {
        BlockPosition below = TckBlockEntities.at(CHEST, 0, -1, 0);
        BlockPosition above = TckBlockEntities.at(CHEST, 0, 1, 0);
        blocks.place(CHEST, "chest");
        wand.ask("fill", CHEST, WATER, "9000");
        seen.put("fluid.neighbor.none", wand.ask("pour", CHEST, "DOWN", "10"));
        blocks.place(below, "machine");
        blocks.place(above, "chest");
        seen.put("fluid.neighbor.pour", wand.ask("pour", CHEST, "DOWN", "5000") + " " + wand.ask("pour", CHEST, "UP", "1500") + " " + tanks(CHEST, below, above));
        // machine の上の面は、入れるだけ
        seen.put("fluid.neighbor.suck", wand.ask("suck", CHEST, "DOWN", "10") + " " + wand.ask("suck", CHEST, "UP", "700") + " " + tanks(CHEST, below, above));
        String[] sent = {"0"};
        world.inTransaction(() -> sent[0] = wand.ask("pour", CHEST, "UP", "10"));
        seen.put("fluid.neighbor.inTransaction", sent[0] + " " + tanks(CHEST, below, above));
        wand.ask("empty", above, "10000");
        wand.ask("fill", above, LAVA, "5");
        seen.put("fluid.neighbor.mixed", wand.ask("pour", CHEST, "UP", "10") + " " + wand.ask("suck", CHEST, "UP", "10") + " " + tanks(CHEST, below, above));
    }

    private String tanks(BlockPosition... positions) {
        List<String> tanks = new ArrayList<>();
        for (BlockPosition pos : positions) {
            tanks.add(wand.ask("fluid", pos));
        }
        return String.join(", ", tanks);
    }

    // ---- バケツとレシピ

    /** 手に持ったバケツで、タンクを右クリックする。 */
    private void hands() {
        blocks.place(MIXER, "mixer");
        List<String> steps = new ArrayList<>();
        for (String item : new String[] {"minecraft:water_bucket x1", "minecraft:lava_bucket x1", "minecraft:bucket x3", "minecraft:milk_bucket x1"}) {
            String[] words = item.split(" x");
            host.holdNothing();
            host.hold(TckBlockEntities.stack(words[0], Integer.parseInt(words[1])));
            world.rightClick(MIXER, Direction.UP, 0, 0);
            steps.add(TckBlockEntities.describe(host.held()) + " | " + wand.ask("mixer", MIXER));
        }
        seen.put("fluid.hand", steps);
    }

    private void mixer(TckSteps steps) {
        // 液体は 1000 ずつ。減らさないので、完成品の枠が埋まるまで続く
        steps.then(() -> fluid(MIXER, Direction.UP).insert(WATER, 1000, true));
        steps.ticks(12);
        steps.then(() -> {
            look("cobblestone");
            wand.ask("mode", MIXER, "1");
        });
        steps.ticks(20);
        steps.then(() -> {
            // 丸石が残っていて、置けない
            look("blocked");
            world.port(MIXER, Direction.UP).get().extract(4, 64, true);
        });
        steps.ticks(12);
        steps.then(() -> {
            look("obsidian");
            wand.ask("mode", MIXER, "2");
        });
        steps.ticks(40);
        steps.then(() -> {
            // 750 ずつ 5 回で 3750。6 回目は入りきらない
            look("collected");
            blocks.insert(MIXER, 0, TckBlockEntities.stack("minecraft:lava_bucket", 1));
            blocks.insert(MIXER, 2, TckBlockEntities.stack("minecraft:bucket", 1));
            wand.ask("mode", MIXER, "0");
        });
        steps.ticks(3);
        steps.then(() -> look("buckets"));
        steps.then(() -> seen.put("mixer.outside", fluid(MIXER, Direction.UP).contents() + " insert " + fluid(MIXER, Direction.UP).insert(LAVA, 9000, false)
                + " extract " + fluid(MIXER, Direction.UP).extract(LAVA, 9000, false) + " " + fluid(MIXER, Direction.UP).extract(WATER, 9000, false)));
    }

    private void look(String name) {
        seen.put("mixer." + name, wand.ask("mixer", MIXER) + " | " + blocks.contents(MIXER));
    }

    // ---- 壊したときに残す中身

    /** 残すのは、label、エネルギー、タンク。energy という名前のデータと、枠の中身は残さない。 */
    private void fill(String lava) {
        blocks.place(BREAK, "chest");
        wand.ask("put", BREAK, "label", "日本語");
        wand.ask("put", BREAK, "energy", "7");
        wand.ask("charge", BREAK, "3000000000");
        wand.ask("fill", BREAK, LAVA, lava);
        blocks.insert(BREAK, 1, TckBlockEntities.stack("minecraft:stone", 5));
    }

    private String describe(BlockPosition pos) {
        return wand.ask("get", pos, "label", "energy") + " | " + wand.ask("power", pos) + " | " + wand.ask("fluid", pos) + " | " + blocks.contents(pos);
    }

    private void breakIt() {
        host.holdNew(Id.parse("minecraft:iron_pickaxe"));
        world.breakBlock(BREAK);
    }

    /** 落ちたもののうち、chest。ほかは rest に入れる。 */
    private List<CrossItemStack> chests(List<String> rest) {
        return chests(BREAK, rest);
    }

    private List<CrossItemStack> chests(BlockPosition pos, List<String> rest) {
        List<CrossItemStack> chests = new ArrayList<>();
        for (CrossItemStack stack : world.takeDrops(pos)) {
            if (stack.itemId().path().equals("chest")) {
                chests.add(stack);
            } else {
                rest.add(TckBlockEntities.describe(stack));
            }
        }
        return chests;
    }

    /** 手に持って、台の上に置く。 @return 手に残った数と、置いたブロックの中身 */
    private String placeHeld(CrossItemStack stack, BlockPosition floor) {
        host.holdNothing();
        host.hold(stack);
        world.rightClick(floor, Direction.UP, 0, 0);
        int left = host.held().count();
        return left + " left, " + describe(TckBlockEntities.at(floor, 0, 1, 0));
    }

    private void keptOnItem() {
        world.command("setblock " + TckWand.words(FLOOR) + " minecraft:stone");
        world.takeDrops(BREAK);
        fill("2500");
        breakIt();
        List<String> rest = new ArrayList<>();
        List<CrossItemStack> chests = chests(rest);
        seen.put("kept.drops", chests.size() + " " + chests.get(0).count() + " " + rest);
        seen.put("kept.placed", placeHeld(chests.get(0), FLOOR));
        // 初めのままなら何も書かず、新品と重なる
        wand.ask("put", BREAK, "label", "none");
        wand.ask("drain", BREAK, "3000000000");
        wand.ask("empty", BREAK, "2500");
        breakIt();
        CrossItemStack plain = chests(rest).get(0);
        seen.put("kept.plain", CrossForgeRuntime.get().backend().stacks().sameItemAndData(plain, chest(1)));
        fill("2500");
        world.breakBlockInCreative(BREAK);
        seen.put("kept.creative", world.stateAt(BREAK) + " " + TckBlockEntities.drops(world, BREAK));
        fill("2500");
        breakIt();
        host.holdNothing();
        host.hold(chests(rest).get(0));
        // 中身の入ったアイテムも素材にでき、できたものは中身を引き継がない
        seen.put("kept.craft", host.craft(TckHost.HELD, "", "", "minecraft:stick", "", "", "", "", ""));
    }

    private static CrossItemStack chest(int count) {
        return TckBlockEntities.stack(TckWand.MOD + ":chest", count);
    }

    /** 中身の同じ 2 個は重なり、1 個ずつ置くと、それぞれが 1 個分を持つ。 */
    private void stacks() {
        List<CrossItemStack> drops = new ArrayList<>();
        for (String lava : new String[] {"2500", "2500", "2501"}) {
            fill(lava);
            breakIt();
            drops.addAll(chests(new ArrayList<>()));
        }
        blocks.place(BREAK, "chest");
        List<Integer> inserted = new ArrayList<>();
        drops.forEach(drop -> inserted.add(blocks.insert(BREAK, 0, drop)));
        inserted.add(blocks.insert(BREAK, 0, chest(1)));
        CrossItemStack two = TckBlockEntities.copy(world.port(BREAK, Direction.UP).get().get(0), 2);
        world.command("setblock " + TckWand.words(BREAK) + " minecraft:air");
        BlockPosition second = TckBlockEntities.at(FLOOR, 2, 0, 0);
        world.command("setblock " + TckWand.words(second) + " minecraft:stone");
        String first = placeHeld(two, FLOOR);
        String last = placeHeld(TckBlockEntities.copy(two, 1), second);
        seen.put("kept.stacks", Arrays.asList(inserted.toString(), first, last));
        for (BlockPosition floor : new BlockPosition[] {FLOOR, second}) {
            world.command("setblock " + TckWand.words(TckBlockEntities.at(floor, 0, 1, 0)) + " minecraft:air");
        }
    }

    /** 別のブロックに替えるときは、印に関係なく全部を引き継ぎ、何も落とさない。 */
    private void replaced() {
        blocks.place(BREAK, "machine");
        wand.ask("fill", BREAK, WATER, "700");
        wand.ask("charge", BREAK, "50");
        wand.ask("put", BREAK, "energy", "7");
        String replaced = wand.ask("replace", BREAK, "chest");
        seen.put("kept.replaced", replaced + " " + describe(BREAK) + " | " + TckBlockEntities.drops(world, BREAK));
        world.command("setblock " + TckWand.words(BREAK) + " minecraft:air");
    }

    private void exploded(TckSteps steps) {
        steps.then(() -> {
            fill("2500");
            world.command("setblock " + TckWand.words(TckBlockEntities.at(BREAK, 1, -1, 0)) + " minecraft:obsidian");
            world.command("summon minecraft:tnt " + TckWand.words(TckBlockEntities.at(BREAK, 1, 0, 0)) + " {Fuse:1s,fuse:1s}");
        });
        steps.until("爆発で壊れる", () -> !world.stateAt(BREAK).startsWith(TckWand.MOD));
        steps.ticks(3);
        steps.then(() -> {
            List<String> rest = new ArrayList<>();
            List<CrossItemStack> chests = chests(rest);
            world.command("setblock " + TckWand.words(FLOOR) + " minecraft:stone");
            seen.put("kept.explosion", chests.size() + " " + placeHeld(chests.get(0), FLOOR));
            world.command("setblock " + TckWand.words(BREAK) + " minecraft:air");
        });
    }

    private TckFluidPort fluid(BlockPosition pos, Direction side) {
        return world.fluidPort(pos, side).get();
    }
}
