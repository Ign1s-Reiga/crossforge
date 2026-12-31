package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** 独自の生き物の手順。mobs.json に書き出す。{@link TckNature} のあとに、離れた場所の、壁で囲んだ所で行う。使えないターゲットでは何もしない。 */
final class TckMobs {
    private static final BlockPosition AREA = BlockPosition.of(320, 100, 96);
    private static final BlockPosition UNLOADED = BlockPosition.of(1616, 100, 1616);
    private static final BlockPosition MIDDLE = at(8, 1, 8);
    /** 繁殖の手順で、餌をやる 2 か所。 */
    private static final BlockPosition FIRST = at(4, 1, 4);
    private static final BlockPosition SECOND = at(6, 1, 4);
    private static final BlockPosition KEPT = at(3, 1, 12);
    private static final BlockPosition KEPT_CHILD = at(12, 1, 12);
    private static final String FOWL = TckWand.MOD + ":fowl";
    private static final String LIZARD = TckWand.MOD + ":lizard";

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    private TckPlayer player;

    TckMobs(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    // ---- 1 回目の起動

    void firstRun(TckSteps steps) {
        if (!TckNature.has("mob.register")) {
            return;
        }
        load(steps);
        steps.then(() -> {
            world.command("fill " + TckWand.words(at(0, 0, 0)) + " " + TckWand.words(at(15, 3, 15)) + " minecraft:stone");
            world.command("fill " + TckWand.words(at(1, 1, 1)) + " " + TckWand.words(at(14, 3, 14)) + " minecraft:air");
            player = world.join("TckMobs");
            summon(FOWL, MIDDLE, "NoAI:1b");
        });
        // ブロックが読めるようになっても、生き物が見えるまでには、まだ何 tick かかかる。1.16 では、見えてから動き始めるまでにもかかる
        steps.until("生き物が動き始める", () -> mobs().contains("ticking=true"));
        steps.ticks(3);
        steps.then(() -> {
            seen.put("summon", mobs());
            seen.put("summon.below", wand.ask("mobStands", MIDDLE));
            clear();
            seen.put("spawn", wand.ask("mobSpawn", MIDDLE, "fowl", "5"));
        });
        steps.ticks(3);
        steps.then(() -> {
            seen.put("spawn.mob", mobs());
            clear();
            refused();
            seen.put("spawns", world.spawns(AREA).stream().filter(spawn -> spawn.startsWith(TckWand.MOD + ":")).collect(Collectors.toList()));
        });
        breed(steps);
        grow(steps);
        steps.then(this::leave);
        keep(steps);
    }

    /** 体が入らない場所。となり合う壁の間は 1 ブロックなので、幅 0.6 の fowl だけが入る。 */
    private void refused() {
        String stone = " minecraft:stone";
        world.command("setblock " + TckWand.words(at(7, 1, 8)) + stone);
        world.command("setblock " + TckWand.words(at(9, 1, 8)) + stone);
        seen.put("spawn.narrow", wand.ask("mobSpawn", MIDDLE, "fowl", "1") + " " + wand.ask("mobSpawn", MIDDLE, "lizard", "1"));
        clear();
        world.command("setblock " + TckWand.words(at(7, 1, 8)) + " minecraft:air");
        world.command("setblock " + TckWand.words(at(9, 1, 8)) + " minecraft:air");
        seen.put("spawn.inStone", wand.ask("mobSpawn", at(8, 0, 8), "fowl", "1"));
        seen.put("spawn.unloaded", wand.ask("mobSpawn", UNLOADED, "fowl", "1") + ", loaded: " + world.isLoaded(UNLOADED));
        seen.put("spawn.tooHigh", wand.ask("mobSpawn", BlockPosition.of(MIDDLE.x(), world.top() + 20, MIDDLE.z()), "fowl", "1"));
        seen.put("spawn.refused", mobs());
    }

    private void breed(TckSteps steps) {
        steps.then(() -> {
            wand.ask("mobSpawn", FIRST, "fowl", "3");
            wand.ask("mobSpawn", SECOND, "fowl", "4");
            seen.put("breed.fed", feed());
        });
        steps.until("子が生まれる", () -> mobs().contains(" child "));
        steps.ticks(3);
        steps.then(() -> {
            seen.put("breed", mobs());
            clear();
        });
        // 消したものは、次の tick まで右クリックの相手に見つかる
        steps.ticks(1);
        steps.then(() -> {
            // 種類が違えば、餌を食べても、子はできない
            wand.ask("mobSpawn", FIRST, "fowl", "3");
            wand.ask("mobSpawn", SECOND, "lizard", "4");
            seen.put("mixed.fed", feed());
        });
        steps.ticks(200);
        steps.then(() -> {
            seen.put("mixed", mobs());
            clear();
        });
    }

    /** @return 2 体が餌を受け取ったかと、残りの餌の数 */
    private String feed() {
        player.setInventory(0, TckBlockEntities.stack("minecraft:wheat_seeds", 5));
        return player.useOnLiving(FIRST, false) + " " + player.useOnLiving(SECOND, false) + ", left " + player.inventory(0).count();
    }

    private void grow(TckSteps steps) {
        steps.then(() -> {
            summon(FOWL, MIDDLE, "NoAI:1b");
            wand.ask("mobAge", MIDDLE, "-20");
            seen.put("grow.before", mobs());
        });
        steps.ticks(40);
        steps.then(() -> seen.put("grow.after", mobs()));
    }

    /** 落とす、消す、倒される。 */
    private void leave() {
        world.takeDrops(MIDDLE);
        wand.ask("mobDrop", MIDDLE);
        seen.put("drop", TckBlockEntities.drops(world, MIDDLE));
        wand.ask("mobRemove", MIDDLE);
        seen.put("remove", mobs() + " | " + TckBlockEntities.drops(world, MIDDLE));
        summon(FOWL, MIDDLE, "NoAI:1b");
        world.command("kill @e[type=" + FOWL + "]");
        seen.put("killed", TckBlockEntities.drops(world, MIDDLE));
    }

    private void keep(TckSteps steps) {
        // 倒れたものが消えるまで
        steps.ticks(30);
        steps.then(() -> {
            summon(LIZARD, KEPT, "NoAI:1b");
            summon(FOWL, KEPT_CHILD, "NoAI:1b,CustomName:\"\\\"Kept\\\"\"");
            wand.ask("mobCoat", KEPT_CHILD, "clay");
            wand.ask("mobAge", KEPT_CHILD, "-100000");
        });
        steps.ticks(3);
        steps.then(() -> {
            seen.put("kept", mobs());
            area().forEach(chunk -> world.force(chunk, false));
        });
    }

    // ---- 2 回目の起動

    void afterRestart(TckSteps steps) {
        if (!TckNature.has("mob.register")) {
            return;
        }
        load(steps);
        steps.until("生き物が動き始める", () -> mobs().contains(FOWL) && mobs().contains(LIZARD) && !mobs().contains("ticking=false"));
        steps.ticks(3);
        steps.then(() -> {
            seen.put("kept", mobs());
            int age = Integer.parseInt(wand.ask("mobAge", KEPT_CHILD));
            seen.put("kept.age", age > -100_000 && age < -90_000 ? "kept" : String.valueOf(age));
            area().forEach(chunk -> world.force(chunk, false));
        });
    }

    // ---- 部品

    private void load(TckSteps steps) {
        steps.then(() -> area().forEach(chunk -> world.force(chunk, true)));
        steps.until("試験場の読み込み", () -> area().allMatch(world::isLoaded));
        steps.ticks(5);
    }

    private static Stream<BlockPosition> area() {
        return IntStream.range(0, 9).mapToObj(i -> at((i % 3 - 1) * 16, 0, (i / 3 - 1) * 16));
    }

    private String mobs() {
        return wand.ask("mobs", MIDDLE, "12");
    }

    /** 落とさずに消す。 */
    private void clear() {
        for (int i = mobs().split(", ").length; i > 0 && !mobs().isEmpty(); i--) {
            wand.ask("mobRemove", MIDDLE, "12");
        }
    }

    private void summon(String type, BlockPosition pos, String data) {
        world.command("summon " + type + " " + (pos.x() + 0.5) + " " + pos.y() + " " + (pos.z() + 0.5) + " {" + data + "}");
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
