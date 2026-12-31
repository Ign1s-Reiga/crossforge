package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 長い運転の手順（soak.json）。普通の地形のワールドで、離れたチャンクを作ってから、検査用の MOD だけで組んだ工場を動かす。
 * 1,000 tick ごとに決まった量の材料を足し、動いている途中と、作り終えたあとに、中にある量の合計を、レシピから計算した量と比べる。
 *
 * <pre>
 *  鉱石の箱   石炭の箱       丸石の箱
 *  管         ホッパー       管
 *  電気炉  ←  蓄電の箱   →   粉砕機 1        集水の混合機
 *  ホッパー   粉砕機 2   ←   管              水のタンク
 *  箱 A       ホッパー                       黒曜石の混合機 ← 溶岩のタンク
 *             箱 B                           ホッパー、箱 C
 * </pre>
 */
final class TckSoak {
    /** 工場のチャンク。山にも、1.12.2 の高さの上限にも当たらない高さに浮かせる。 */
    private static final BlockPosition AREA = BlockPosition.of(32, 240, 0);
    private static final BlockPosition ORE = at(1, 4), ORE_PIPE = at(1, 3), FURNACE = at(1, 2), INGOTS = at(1, 0);
    private static final BlockPosition COAL = at(2, 4), BATTERY = at(2, 2), SECOND_CRUSHER = at(2, 1), FLINT = at(2, -1);
    private static final BlockPosition COBBLESTONE = at(3, 4), COBBLESTONE_PIPE = at(3, 3), CRUSHER = at(3, 2), GRAVEL_PIPE = at(3, 1);
    private static final BlockPosition COLLECTOR = at(5, 2), WATER = at(5, 1), MIXER = at(5, 0), OBSIDIAN = at(5, -2), LAVA = at(6, 0);
    private static final List<BlockPosition> HOPPERS = List.of(at(1, 1), at(2, 3), at(2, 0), at(5, -1));
    private static final List<BlockPosition> ITEMS = Stream.concat(HOPPERS.stream(), Stream.of(ORE, FURNACE, INGOTS, COAL, BATTERY, SECOND_CRUSHER, FLINT,
            COBBLESTONE, CRUSHER, COLLECTOR, WATER, MIXER, OBSIDIAN, LAVA)).collect(Collectors.toList());

    /** 1 回に足す量。どれも 1,000 tick のうちに使い切る。 */
    private static final int ORES = 48, COALS = 18, LAVAS = 10_000;
    private static final int CYCLE = 1000;
    /** 材料を足してから、動いている途中を調べるまで。 */
    private static final int MIDWAY = 300;

    /** 離れた場所に作るチャンクの、始まりと 1 辺の数。1.12.2 は、東と南のチャンクができてから中身を置くので、1 つ外側まで作る。 */
    private static final int FAR = 1500, CHUNKS = 20;

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    private final List<String> problems = new ArrayList<>();
    private long started;
    private int supplied;
    private int busy;
    /** 手順を始めたときの、ログの行の数。 */
    private long logged;
    /** 集水の混合機が作った水の合計と、最後に見たときの残り。 */
    private int waterMade, waterLeft;

    TckSoak(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void run(TckSteps steps, int ticks) {
        logged = log().size();
        terrain(steps);
        steps.then(() -> world.force(AREA, true));
        steps.until("工場のチャンクの読み込み", () -> world.isLoaded(AREA));
        steps.then(this::build);
        // CPU が混んでいると、読み込まれてから中のブロックが動き始めるまでに間が空く
        steps.until("工場が動き始める", () -> !fluids(COLLECTOR).isEmpty());
        steps.then(() -> {
            started = world.gameTime();
            world.fastForward(ticks);
        });
        // 終わりの 2 回は材料を足さない。止まった工場の中身も、減ったり増えたりしない
        int cycles = ticks / CYCLE;
        for (int cycle = 0; cycle < cycles; cycle++) {
            boolean supplies = cycle < cycles - 2;
            steps.then(() -> {
                if (supplies) {
                    supply();
                }
            });
            TckSuite.repeat(steps, MIDWAY, this::pump);
            steps.then(() -> {
                check();
                busy += world.stateAt(FURNACE).contains("active=true") ? 1 : 0;
            });
            TckSuite.repeat(steps, CYCLE - MIDWAY, this::pump);
            steps.then(this::checkFinished);
        }
        steps.then(() -> {
            seen.put("ticks", world.gameTime() - started);
            seen.put("supplied", supplied);
            seen.put("busy", busy);
            seen.put("problems", problems.subList(0, Math.min(problems.size(), 10)));
            seen.put("items", items().toString());
            seen.put("fluids", fluids().toString());
            seen.put("water.made", waterMade);
            seen.put("energy", energy());
            seen.put("log", warnings());
        });
    }

    // ---- 普通の地形

    /** 1.12.2 で、隣のチャンクを先に作らせる不具合は、ログに警告が出る。ほかの版が断った書き込みも、ログに出る。 */
    private void terrain(TckSteps steps) {
        for (int row = 0; row <= CHUNKS; row++) {
            int x = FAR + row;
            steps.then(() -> {
                for (int z = 0; z <= CHUNKS; z++) {
                    world.stateAt(BlockPosition.of(x << 4, AREA.y(), z << 4));
                }
            });
            steps.ticks(1);
        }
        steps.then(() -> {
            Map<String, Integer> found = new TreeMap<>();
            long seed = Long.parseLong(wand.ask("seed", AREA));
            for (int i = 0; i < CHUNKS * CHUNKS; i++) {
                CrossForgeRuntime.get().generateOres(new ChunkWriter() {
                    @Override
                    public boolean isStone(int x, int y, int z) {
                        return true;
                    }

                    /** 草花の高さは地形で決まるので、置かれたものを探す。 */
                    @Override
                    public boolean isOpenGrass(int x, int y, int z) {
                        return block(x, y, z).equals(TckWand.MOD + ":sprout");
                    }

                    @Override
                    public void set(int x, int y, int z, CrossBlockState state) {
                        String wanted = state.block().toString();
                        found.merge(wanted, block(x, y, z).equals(wanted) ? 1 : 0, Integer::sum);
                    }
                }, seed, FAR + i / CHUNKS, i % CHUNKS);
            }
            System.out.println("[TCK] " + CHUNKS * CHUNKS + " チャンクにあったもの: " + found);
            // 数は地形で違う
            for (String name : new String[] {"tin_ore", "vein_ore", "sprout"}) {
                seen.put("terrain." + name, found.getOrDefault(TckWand.MOD + ":" + name, 0) > 0);
            }
        });
    }

    /** 状態を除いた ID。 */
    private String block(int x, int y, int z) {
        return world.stateAt(BlockPosition.of(x, y, z)).replaceFirst("\\[.*", "");
    }

    /** ログにある、連鎖した生成の警告と、検査用の MOD か前提MODの名前がある警告とエラー。 */
    private List<String> warnings() {
        return log().stream().skip(logged).filter(line -> line.contains("cascading worldgen lag") || (line.contains("/WARN]") || line.contains("/ERROR]"))
                && line.toLowerCase(Locale.ROOT).matches(".*(" + TckWand.MOD + "|crossforge2).*")).limit(10).collect(Collectors.toList());
    }

    private static List<String> log() {
        // ログの文字コードは環境で違うので、ASCII の部分だけを見る
        try {
            return Files.readAllLines(Path.of("logs/latest.log"), StandardCharsets.ISO_8859_1);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---- 工場

    private void build() {
        world.command("fill " + TckWand.words(at(0, -5)) + " " + TckWand.words(at(8, 8)) + " minecraft:air");
        for (BlockPosition pos : List.of(ORE, COAL, COBBLESTONE, WATER, LAVA)) {
            place(pos, "chest");
        }
        for (BlockPosition pos : List.of(ORE_PIPE, COBBLESTONE_PIPE, GRAVEL_PIPE)) {
            place(pos, "pipe");
        }
        place(INGOTS, "vault");
        place(FLINT, "vault");
        place(OBSIDIAN, "crate");
        HOPPERS.forEach(pos -> world.command("setblock " + TckWand.words(pos) + " minecraft:hopper[facing=down]"));
        place(BATTERY, "battery");
        place(FURNACE, "electric_furnace");
        place(CRUSHER, "crusher");
        place(SECOND_CRUSHER, "crusher");
        place(COLLECTOR, "mixer");
        wand.ask("mode", COLLECTOR, "2");
        place(MIXER, "mixer");
        wand.ask("mode", MIXER, "1");
        // 鉄の粒は 2 回に 1 回できる。どの版でも同じ数にする
        CrossForgeRuntime.get().seedRecipes(42);
    }

    private void supply() {
        supplied++;
        put(ORE, "minecraft:iron_ore", ORES);
        put(COAL, "minecraft:coal", COALS);
        put(COBBLESTONE, "minecraft:cobblestone", 1);
        int lava = world.fluidPort(LAVA, Direction.UP).get().insert("minecraft:lava", LAVAS, true);
        expect("足した溶岩", LAVAS, lava);
    }

    private void put(BlockPosition pos, String item, int count) {
        expect("足した " + item, count, world.port(pos, Direction.UP).get().insert(0, TckBlockEntities.stack(item, count), true));
    }

    /** ホッパーのほかは、MOD の API で運ぶ。検査用の MOD のブロックは、自分では運ばない。 */
    private void pump() {
        wand.ask("burn", BATTERY);
        wand.ask("send", BATTERY, "WEST", "200");
        // 粉砕機は 1 tick に 1 しか使わない。たくさん送ると、電気炉が足りずに止まる
        wand.ask("send", BATTERY, "EAST", "2");
        wand.ask("send", BATTERY, "DOWN", "2");
        wand.ask("carry", ORE_PIPE, "UP", "DOWN", "4");
        wand.ask("carry", COBBLESTONE_PIPE, "UP", "DOWN", "4");
        wand.ask("carry", GRAVEL_PIPE, "UP", "WEST", "4");
        countWater();
        waterLeft -= Integer.parseInt(wand.ask("suck", WATER, "UP", "1000"));
        wand.ask("pour", WATER, "DOWN", "1000");
        wand.ask("pour", LAVA, "WEST", "1000");
    }

    /** 水は何も無い所からできるので、できた量を tick ごとに数える。 */
    private void countWater() {
        int water = fluids(COLLECTOR).getOrDefault("minecraft:water", 0);
        if (water != waterLeft) {
            expect("1 回にできた水", 750, water - waterLeft);
        }
        waterMade += water - waterLeft;
        waterLeft = water;
    }

    // ---- 合計

    /** いつでも成り立つこと。使った材料は、できたものから逆算する。 */
    private void check() {
        countWater();
        Map<String, Integer> items = items();
        int ingots = count(items, "iron_ingot");
        int gravel = count(items, "gravel");
        int flint = count(items, "flint");
        int obsidian = count(items, "obsidian");
        expect("鉄", 2 * ORES * supplied, 2 * count(items, "iron_ore") + ingots);
        expect("石", 64 * supplied, 64 * count(items, "cobblestone") + gravel + flint);
        expect("種類", List.of(), items.keySet().stream().filter(item -> !item.matches("minecraft:(iron_ore|iron_ingot|iron_nugget|coal|cobblestone|gravel|flint|obsidian)"))
                .collect(Collectors.toList()));
        Map<String, Integer> fluids = fluids();
        expect("溶岩", LAVAS * supplied, fluids.getOrDefault("minecraft:lava", 0) + 1000 * obsidian);
        expect("水", waterMade, fluids.getOrDefault("minecraft:water", 0) + 1000 * obsidian);
        // 鉄は 1 個 500、丸石は 4、砂利は 1。途中まで進めた分も使っている
        int used = 250 * ingots + 50 * progress(FURNACE) + (gravel + flint) / 64 * 4 + progress(CRUSHER) + flint;
        expect("エネルギー", 1600 * (COALS * supplied - count(items, "coal")), energy() + used);
    }

    private void checkFinished() {
        check();
        Map<String, Integer> items = items();
        expect("できた鉄", 2 * ORES * supplied, count(items, "iron_ingot"));
        expect("できた火打石", 64 * supplied, count(items, "flint"));
        expect("できた黒曜石", LAVAS / 1000 * supplied, count(items, "obsidian"));
        expect("残った石炭", 0, count(items, "coal"));
    }

    private void expect(String what, Object expected, Object actual) {
        if (!expected.equals(actual)) {
            problems.add(supplied + " 回目 " + what + ": " + actual + "（正しくは " + expected + "）");
        }
    }

    private static int count(Map<String, Integer> items, String name) {
        return items.getOrDefault("minecraft:" + name, 0);
    }

    private Map<String, Integer> items() {
        Map<String, Integer> counts = new TreeMap<>();
        for (BlockPosition pos : ITEMS) {
            TckPort port = world.port(pos, Direction.UP).get();
            for (int slot = 0; slot < port.size(); slot++) {
                CrossItemStack stack = port.get(slot);
                if (!stack.isEmpty()) {
                    counts.merge(TckNames.modern(stack.itemId().toString()), stack.count(), Integer::sum);
                }
            }
        }
        return counts;
    }

    private Map<String, Integer> fluids(BlockPosition... places) {
        Map<String, Integer> amounts = new TreeMap<>();
        for (BlockPosition pos : places.length > 0 ? places : new BlockPosition[] {COLLECTOR, WATER, MIXER, LAVA}) {
            for (String tank : world.fluidPort(pos, Direction.UP).get().contents().split(", *")) {
                String[] words = tank.split("[ /]");
                if (!words[0].equals("empty")) {
                    amounts.merge(words[0], Integer.parseInt(words[1]), Integer::sum);
                }
            }
        }
        return amounts;
    }

    private int energy() {
        return Stream.of(BATTERY, FURNACE, CRUSHER, SECOND_CRUSHER).mapToInt(pos -> world.energyPort(pos, Direction.UP).get().amount()).sum();
    }

    private int progress(BlockPosition pos) {
        return Integer.parseInt(wand.ask("get", pos, "progress").split("=")[1]);
    }

    private void place(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + TckWand.MOD + ":" + block);
    }

    private static BlockPosition at(int x, int y) {
        return TckBlockEntities.at(AREA, x, y, 1);
    }
}
