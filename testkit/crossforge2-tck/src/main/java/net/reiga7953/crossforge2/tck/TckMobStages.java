package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** 育つ生き物の段、指示、戦い、湧く場所の手順。{@link TckMobs} のあとに、離れた場所で行い、同じ mobs.json に {@code wyrm.} を付けて書き出す。 */
final class TckMobStages {
    private static final BlockPosition AREA = BlockPosition.of(320, 100, 240);
    private static final BlockPosition MIDDLE = at(8, 1, 8);
    private static final BlockPosition KEPT = at(4, 1, 12);
    /** 歩き始める所から 17 ブロック。古い版は、16 より遠い所への道を探せない。角（14, 14）には、体の幅が 1 だと着けない版がある。 */
    private static final BlockPosition FAR = at(13, 1, 13);
    /** 先に見つかったものを使う。1.18 と 1.13 で名前が変わった。 */
    private static final String[] MOUNTAINS = {"minecraft:stony_peaks", "minecraft:mountains", "minecraft:extreme_hills"};
    private static final String[] SNOWY = {"minecraft:snowy_plains", "minecraft:snowy_tundra", "minecraft:ice_flats"};

    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    private TckPlayer player;
    private double[] from;

    TckMobStages(TckHost host, Map<String, Object> seen) {
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    // ---- 1 回目の起動

    void firstRun(TckSteps steps) {
        if (!TckNature.has("mob.stages")) {
            return;
        }
        load(steps);
        steps.then(() -> {
            world.command("weather clear 100000");
            world.command("difficulty easy");
            fill(at(0, 0, 0), at(15, 3, 15), "stone");
            fill(at(1, 1, 1), at(14, 3, 14), "air");
            player = world.join("TckStages");
            summon("wyrm", MIDDLE);
        });
        steps.until("生き物が見える", () -> !ask("wyrm").equals("none"));
        steps.ticks(3);
        steps.then(this::stages);
        orders(steps);
        combat(steps);
        drops(steps);
        spawns(steps);
        steps.then(() -> {
            wand.ask("wyrmSpawn", KEPT, "2");
            ask("wyrmHeal", "28");
        });
        steps.ticks(3);
        steps.then(() -> {
            // 体力の最大より先に体力を読む作りだと、再起動で減る
            seen.put("wyrm.kept", ask("wyrm"));
            area().forEach(chunk -> world.force(chunk, false));
        });
    }

    private void stages() {
        seen.put("wyrm.new", state(MIDDLE));
        seen.put("wyrm.stage2", ask("wyrmStage", "2") + ", " + world.body(MIDDLE));
        seen.put("wyrm.stage1", ask("wyrmStage", "1") + ", " + world.body(MIDDLE));
        seen.put("wyrm.unknown", ask("wyrmStage", "7"));

        ask("wyrmStage", "0");
        seen.put("wyrm.room", rooms());
        set(at(9, 1, 8), "stone");
        seen.put("wyrm.room.wall", rooms());
        set(at(9, 1, 8), "air");
        set(at(8, 2, 8), "stone");
        seen.put("wyrm.room.low", rooms());
        set(at(8, 2, 8), "air");
        // 段が上がっても、すぐ横の壁に押されたり、壁の向こうへ出たりしない
        set(at(10, 1, 8), "stone");
        ask("wyrmStage", "2");
        seen.put("wyrm.beside", world.body(MIDDLE));
        set(at(10, 1, 8), "air");
        ask("wyrmStage", "1");
        // 子が大人になるときは、1.16.5 までのバニラが、体の箱を横に 0.25 ずらす。バニラの動物と同じなので、大きさだけを見る
        ask("wyrmAge", "-20000");
        seen.put("wyrm.child", size(world.body(MIDDLE)));
        ask("wyrmAge", "0");
        seen.put("wyrm.adult", size(world.body(MIDDLE)));
        ask("wyrmRemove");

        set(at(7, 1, 8), "stone");
        set(at(9, 1, 8), "stone");
        String small = ask("wyrmSpawn", "0");
        ask("wyrmRemove");
        seen.put("wyrm.spawn.narrow", small + " " + ask("wyrmSpawn", "2") + " " + ask("wyrm"));
        set(at(7, 1, 8), "air");
        set(at(9, 1, 8), "air");
    }

    private String rooms() {
        return ask("wyrmRoom", "0") + " " + ask("wyrmRoom", "1") + " " + ask("wyrmRoom", "2");
    }

    private void orders(TckSteps steps) {
        steps.then(() -> {
            wand.ask("wyrmSpawn", at(1, 1, 1), "1");
            ask("wyrmWalk", TckWand.words(FAR), "1.5");
        });
        steps.until("指示した場所に着く", () -> distance(where(), target()) < 1.5);
        steps.ticks(40);
        steps.then(() -> {
            seen.put("wyrm.walk", distance(where(), target()) < 1.5 ? "waits" : ask("wyrmAt"));
            ask("wyrmStay");
            // 燃えると、逃げる動きが始まる。指示のほうが優先。出したときの体力は 5 で、合わせて 8 秒の火で倒れるので、先に治す
            ask("wyrmHeal", "15");
            ask("wyrmBurn", "3");
            from = where();
        });
        steps.ticks(60);
        steps.then(() -> {
            seen.put("wyrm.stay", distance(where(), from) < 0.5 ? "stays" : ask("wyrmAt"));
            ask("wyrmRoam");
            ask("wyrmBurn", "5");
        });
        steps.until("指示をやめると、自分で動く", () -> distance(where(), from) > 1);
        steps.then(() -> {
            seen.put("wyrm.roam", "runs");
            ask("wyrmRemove");
            // 深さ 3 の水
            fill(at(10, 1, 2), at(13, 3, 5), "stone");
            fill(at(11, 1, 3), at(12, 3, 4), "water");
            wand.ask("wyrmSpawn", at(11, 1, 3), "0");
            ask("wyrmStay");
        });
        steps.ticks(100);
        steps.then(() -> {
            seen.put("wyrm.swim", where()[1] > AREA.y() + 2.5 ? "swims" : ask("wyrmAt"));
            ask("wyrmRemove");
            fill(at(10, 1, 2), at(13, 3, 5), "air");
        });
    }

    private void combat(TckSteps steps) {
        BlockPosition cow = at(12, 1, 8);
        steps.then(() -> {
            world.command("summon minecraft:cow " + feet(cow) + " {NoAI:1b}");
            summon("wyrm", MIDDLE);
        });
        steps.until("生き物が見える", () -> !ask("wyrm").equals("none") && !wand.ask("living", cow, "1").isEmpty());
        steps.ticks(3);
        steps.then(() -> {
            String open = ask("wyrmSees", "OTHER");
            fill(at(10, 1, 6), at(10, 3, 10), "stone");
            seen.put("wyrm.sees", open + ", behind a wall " + ask("wyrmSees", "OTHER"));
            fill(at(10, 1, 6), at(10, 3, 10), "air");
            player.stand(at(8, 0, 5));
            String survival = TckWand.ask(player, "wyrmSeesMe", MIDDLE);
            world.command("difficulty peaceful");
            seen.put("wyrm.sees.player", survival + ", peaceful " + TckWand.ask(player, "wyrmSeesMe", MIDDLE));
            world.command("difficulty easy");
            seen.put("wyrm.bite", ask("wyrmBite", "OTHER", "4"));
            seen.put("wyrm.bite.again", ask("wyrmBite", "OTHER", "4"));
        });
        steps.ticks(20);
        steps.then(() -> {
            seen.put("wyrm.bite.kill", ask("wyrmBite", "OTHER", "100"));
            seen.put("wyrm.bite.dead", wand.ask("living", cow, "1"));
        });
        // 倒れたものが消えるまで
        steps.ticks(30);
    }

    private void drops(TckSteps steps) {
        steps.then(() -> {
            world.takeDrops(MIDDLE);
            ask("wyrmStage", "1");
            world.command("kill @e[type=" + TckWand.MOD + ":wyrm]");
            seen.put("wyrm.drops", TckBlockEntities.drops(world, MIDDLE));
        });
        steps.ticks(30);
        steps.then(() -> {
            ask("wyrmSpawn", "1");
            ask("wyrmAge", "-20000");
        });
        steps.ticks(3);
        steps.then(() -> {
            world.command("kill @e[type=" + TckWand.MOD + ":wyrm]");
            seen.put("wyrm.drops.child", TckBlockEntities.drops(world, MIDDLE));
        });
        steps.ticks(30);
    }

    private void spawns(TckSteps steps) {
        steps.then(() -> {
            seen.put("wyrm.spawns.mountains", own(MOUNTAINS));
            seen.put("wyrm.spawns.snowy", own(SNOWY));
            summon("wyrm", MIDDLE);
            summon("fowl", at(4, 1, 4));
        });
        steps.until("生き物が見える", () -> !world.body(MIDDLE).isEmpty() && !world.body(at(4, 1, 4)).isEmpty());
        // 光が届くまで
        steps.ticks(20);
        steps.then(() -> {
            for (String ground : new String[] {"grass_block", "stone", "snow_block", "ice", "packed_ice", "gravel"}) {
                set(at(8, 0, 8), ground);
                set(at(4, 0, 4), ground);
                seen.put("wyrm.ground." + ground, world.spawnable(MIDDLE) + ", fowl " + world.spawnable(at(4, 1, 4)));
            }
            set(at(8, 0, 8), "grass_block");
            set(at(4, 0, 4), "grass_block");
            fill(at(0, 4, 0), at(15, 4, 15), "stone");
        });
        steps.ticks(20);
        steps.then(() -> {
            seen.put("wyrm.ground.dark", world.spawnable(MIDDLE) + ", fowl " + world.spawnable(at(4, 1, 4)));
            fill(at(0, 4, 0), at(15, 4, 15), "air");
            ask("wyrmRemove");
            wand.ask("mobRemove", at(4, 1, 4));
        });
    }

    /** 雪原を平原にも数えるタグがあるので、平原に湧く fowl は除く。 */
    private List<String> own(String[] biomes) {
        for (String biome : biomes) {
            List<String> found = world.spawnsIn(biome, at(24, 0, 8));
            if (!found.isEmpty()) {
                return found.stream().filter(spawn -> spawn.startsWith(TckWand.MOD + ":wyrm")).collect(Collectors.toList());
            }
        }
        throw new IllegalStateException("湧くもののあるバイオームがありません: " + String.join(", ", biomes));
    }

    // ---- 2 回目の起動

    void afterRestart(TckSteps steps) {
        if (!TckNature.has("mob.stages")) {
            return;
        }
        load(steps);
        steps.until("生き物が見える", () -> !wand.ask("wyrm", KEPT).equals("none"));
        steps.ticks(3);
        steps.then(() -> {
            seen.put("wyrm.kept", wand.ask("wyrm", KEPT));
            String body = world.body(BlockPosition.of((int) Math.floor(where()[0]), (int) Math.floor(where()[1] + 0.1), (int) Math.floor(where()[2])));
            seen.put("wyrm.kept.body", size(body));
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

    private String ask(String command, String... args) {
        return wand.ask(command, MIDDLE, args);
    }

    private String state(BlockPosition pos) {
        return ask("wyrm") + ", " + world.body(pos);
    }

    private static String size(String body) {
        return body.substring(0, body.indexOf(" at "));
    }

    private double[] where() {
        return Stream.of(ask("wyrmAt").split(" ")).mapToDouble(Double::parseDouble).toArray();
    }

    private static double[] target() {
        return new double[] {FAR.x() + 0.5, FAR.y(), FAR.z() + 0.5};
    }

    private static double distance(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " minecraft:" + block);
    }

    private void fill(BlockPosition first, BlockPosition last, String block) {
        world.command("fill " + TckWand.words(first) + " " + TckWand.words(last) + " minecraft:" + block);
    }

    private void summon(String type, BlockPosition pos) {
        world.command("summon " + TckWand.MOD + ":" + type + " " + feet(pos) + " {NoAI:1b}");
    }

    private static String feet(BlockPosition pos) {
        return (pos.x() + 0.5) + " " + pos.y() + " " + (pos.z() + 0.5);
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
