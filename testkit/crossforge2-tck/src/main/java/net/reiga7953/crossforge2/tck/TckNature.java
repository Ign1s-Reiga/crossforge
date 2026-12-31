package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Capabilities;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** クラフトで傷む道具、スタックを作ること、独自の液体、鉱脈、空、時刻、チャンクごとの値、値の表、ブロックを壊すこと、体の効果の手順。nature.json に書き出す。{@link TckLiving} のあとに、離れた場所で行う。 */
final class TckNature {
    private static final BlockPosition AREA = BlockPosition.of(224, 100, 96);
    private static final BlockPosition UNLOADED = BlockPosition.of(1616, 100, 1616);
    /** 座標が負の、読み込まれていないチャンク。 */
    private static final BlockPosition AWAY = BlockPosition.of(-1601, 100, -1617);
    private static final BlockPosition NETHER = BlockPosition.of(8, 100, 8);
    private static final BlockPosition TANK = at(2, 1, 2);
    private static final BlockPosition NEXT_TANK = at(3, 1, 2);
    private static final BlockPosition WATER_ONLY = at(5, 1, 2);
    private static final BlockPosition MIXER = at(7, 1, 2);
    private static final BlockPosition KEPT = at(11, 1, 2);
    private static final BlockPosition MADE = at(14, 1, 2);
    private static final BlockPosition BREAK = at(4, 1, 8);
    private static final BlockPosition STAND = at(8, 0, 12);
    private static final String BRINE = TckWand.MOD + ":brine";
    private static final String FILE = TckWand.MOD + ":file";
    private static final BlockPosition TABLE = at(12, 1, 6);
    private static final BlockPosition COW = at(2, 1, 13);
    /** 1.16 と 1.13 で ID の変わったものを含む。 */
    private static final String[] TYPES = {"cf:cow", "cf:zombified_piglin", "cf:snow_golem"};
    /** 作業台の画面の 9 マス。1 から 9 番。0 番はできたもの。 */
    private static final int GRID = 9;
    /** 作業台の画面の、手持ちの初めの番号。 */
    private static final int HOTBAR = 37;

    static Capabilities capabilities;

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;
    private TckPlayer player;
    private TckPlayer nether;
    /** 時刻を変える前の、ワールドが動いた tick の数。 */
    private long started;

    TckNature(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    /** 使えないターゲットでは、その手順を飛ばす。limited は使える。 */
    static boolean has(String capability) {
        return capabilities.isUsable(capability);
    }

    void firstRun(TckSteps steps) {
        steps.then(() -> world.force(AREA, true));
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        // チャンクの準備が終わるまで、落ちたものは見えない
        steps.then(() -> {
            set(TANK, "minecraft:dirt");
            world.breakBlock(TANK);
        });
        steps.until("落ちたものの読み込み", () -> !world.takeDrops(TANK).isEmpty());
        steps.then(() -> {
            world.command("fill " + TckWand.words(at(0, 1, 0)) + " " + TckWand.words(at(15, 15, 15)) + " minecraft:air");
            world.command("fill " + TckWand.words(at(0, 0, 0)) + " " + TckWand.words(at(15, 0, 15)) + " minecraft:stone");
        });
        if (has("item.damaged-by-crafting")) {
            steps.then(this::tool);
        }
        steps.then(this::context);
        steps.then(this::make);
        steps.then(this::clay);
        steps.then(this::worth);
        steps.then(this::chunks);
        if (has("registry.fluid")) {
            steps.then(this::fluid);
            mixed(steps);
        }
        steps.then(() -> TckContent.ores(world, TckWand.MOD + ":vein_ore", "vein", seen));
        if (has("world.break")) {
            steps.then(this::smash);
        }
        if (has("world.sky")) {
            sky(steps);
        }
        if (has("entity.effect")) {
            body(steps);
        }
        if (has("player.interval")) {
            steps.then(this::interval);
        }
        steps.then(this::summonTypes);
        steps.until("生き物の読み込み", () -> wand.ask("types", COW, "8").split(", ").length == TYPES.length);
        steps.then(this::useOnLiving);
        steps.then(() -> world.force(AREA, false));
    }

    void afterRestart(TckSteps steps) {
        steps.then(() -> world.force(AREA, true));
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        steps.then(() -> {
            if (has("registry.fluid")) {
                seen.put("fluid.kept", wand.ask("fluid", KEPT));
            }
            if (has("world.sky")) {
                seen.put("seed", wand.ask("seed", AREA));
            }
            seen.put("chunk.kept", wand.ask("field", AREA) + " " + wand.ask("field", AWAY));
            world.force(AREA, false);
        });
    }

    // ---- クラフトで傷む道具

    /** 耐久は 3。データも残り、最後の 1 回で無くなる。 */
    private void tool() {
        CrossItemStack file = TckBlockEntities.stack(FILE, 1);
        file.set(TckBlockEntities.number(), 7);
        CrossItemStack[] grid = grid(file, TckBlockEntities.stack("minecraft:gravel", 5));
        for (int time = 1; time <= 3; time++) {
            grid = craft("tool.craft." + time, grid);
        }
        // 傷んだ 2 つを合わせる修理は、2 つとも残って増えるので、できない
        CrossItemStack[] worn = new CrossItemStack[2];
        for (int i = 0; i < worn.length; i++) {
            worn[i] = craftAndTake(world, TABLE, grid(TckBlockEntities.stack(FILE, 1), TckBlockEntities.stack("minecraft:gravel", 1))).get(1);
        }
        craft("tool.repair", grid(worn));
    }

    private static CrossItemStack[] grid(CrossItemStack... stacks) {
        CrossItemStack[] grid = new CrossItemStack[GRID];
        Arrays.setAll(grid, i -> i < stacks.length ? stacks[i] : TckBlockEntities.stack("minecraft:stone", 0));
        return grid;
    }

    /** @return 残ったもの */
    private CrossItemStack[] craft(String name, CrossItemStack[] grid) {
        List<CrossItemStack> after = craftAndTake(world, TABLE, grid);
        seen.put(name, after.stream().filter(stack -> !stack.isEmpty()).map(TckNature::describe).collect(Collectors.toList()));
        return after.subList(1, GRID + 1).toArray(new CrossItemStack[0]);
    }

    /**
     * 作業台の画面で、できたものを 1 回だけ取る。素材は、ゲームが残したものになる。合わなければ何も減らない。
     *
     * @param table 作業台を置く場所
     * @param grid 3x3 の左上から順に並べた 9 個
     * @return できたものと、9 マスに残ったもの。合わせて 10 個で、空は空のスタック
     */
    static List<CrossItemStack> craftAndTake(TckWorld world, BlockPosition table, CrossItemStack... grid) {
        world.command("setblock " + TckWand.words(table) + " minecraft:crafting_table");
        TckPlayer crafter = world.join("TckCrafter");
        crafter.stand(at(table, 1, -1, 0));
        crafter.rightClick(table);
        for (int i = 0; i < GRID; i++) {
            if (!grid[i].isEmpty()) {
                crafter.setInventory(i, copy(grid[i]));
                crafter.click(HOTBAR + i, 0, "PICKUP");
                crafter.click(1 + i, 0, "PICKUP");
            }
        }
        crafter.click(0, 0, "PICKUP");
        List<CrossItemStack> after = new ArrayList<>();
        after.add(copy(crafter.carried()));
        for (int i = 1; i <= GRID; i++) {
            after.add(copy(crafter.slot(i)));
        }
        for (int i = GRID + 1; i < HOTBAR + GRID; i++) {
            if (!crafter.slot(i).isEmpty()) {
                throw new IllegalStateException("素材と違うものが、持ち物に返されました: " + crafter.slot(i).itemId());
            }
        }
        return after;
    }

    private static CrossItemStack copy(CrossItemStack stack) {
        return CrossForgeRuntime.get().backend().stacks().copy(stack, stack.count());
    }

    private static String describe(CrossItemStack stack) {
        return TckBlockEntities.describe(stack) + (stack.maxDamage() == 0 ? "" : " " + stack.damage() + "/" + stack.maxDamage());
    }

    /** サーバーは、ターゲットの名前のフォルダの中で動く。 */
    private void context() {
        String target = wand.ask("target", AREA);
        seen.put("context", wand.ask("modId", AREA) + ", own target: " + Arrays.asList(Paths.get("").toAbsolutePath().toString().split("[/\\\\]")).contains(target));
    }

    // ---- スタックを作る

    /** 白樺の板と木炭は、1.12.2 ではメタデータ値で分かれる。耐久を持つ file は 1 個まで。空のスタックの ID は air。 */
    private void make() {
        set(MADE, TckWand.MOD + ":chest");
        List<String> made = new ArrayList<>();
        for (String args : new String[] {"0 birch_planks 64", "1 oak_planks 1", "2 charcoal 3", "3 file 1", "4 charcoal 0", "4 charcoal -1", "4 birch_planks 65", "4 file 2",
                "4 wet_clay 17", "4 dry_clay 17", "4 dry_clay 16"}) {
            made.add(wand.ask("make", MADE, args.split(" ")));
        }
        seen.put("stack.made", made);
        seen.put("stack.contents", TckBlockEntities.contents(world, MADE));
        // 100 個を頼んでも、枠にある分だけ
        seen.put("stack.drop", wand.ask("drop", MADE, "0", "60") + " " + wand.ask("drop", MADE, "2", "100") + " | " + TckBlockEntities.drops(world, MADE)
                + " | " + TckBlockEntities.contents(world, MADE));
    }

    // ---- 粘土

    /** 湿った粘土は CONSUME、乾いた粘土は FAIL を返す。こねた回数はプレイヤーに保存する。 */
    private void clay() {
        player = world.join("TckClay");
        player.stand(STAND);
        host.drainSounds();
        seen.put("clay.wet", knead("wet_clay"));
        seen.put("clay.sounds", host.drainSounds());
        player.setInventory(0, TckBlockEntities.stack(TckWand.MOD + ":wet_clay", 1));
        seen.put("clay.side", player.tooltip(0).stream().filter(line -> line.startsWith("item.showyard.clay.")).collect(Collectors.toList()));
        seen.put("clay.dry", knead("dry_clay"));
        player = player.rejoin();
        player.stand(STAND);
        seen.put("clay.kept", TckWand.ask(player, "kneaded", STAND));
    }

    /** 3 回使う。 */
    private String knead(String clay) {
        player.setInventory(0, TckBlockEntities.stack(TckWand.MOD + ":" + clay, 1));
        for (int i = 0; i < 3; i++) {
            player.useItem();
        }
        return player.inventory(0).get(TckWand.<String>key("hand")) + ", " + TckWand.ask(player, "kneaded", STAND);
    }

    // ---- 値の表

    /** ID の行は総称の行より先。赤い砂は、1.12.2 ではメタデータ値で砂と分かれる。 */
    private void worth() {
        List<String> found = new ArrayList<>();
        for (String item : new String[] {"cf:oak_log", "cf:birch_log", "cf:sand", "cf:red_sand", "cf:coal"}) {
            found.add(wand.ask("worth", AREA, "item", TckSuite.itemId(item)));
        }
        found.add(wand.ask("worth", AREA, "living", "cf:zombified_piglin"));
        found.add(wand.ask("worth", AREA, "living", "cf:cow"));
        seen.put("worth", found);
    }

    // ---- チャンクごとの値

    /** 読み込まれていないチャンクにも書ける。既定値の 100 に戻すと、保存からは消える。 */
    private void chunks() {
        seen.put("chunk.values", wand.ask("field", AREA) + " " + wand.ask("field", AREA, "41") + " " + wand.ask("field", at(15, 90, 15)) + " " + wand.ask("field", at(16, 0, 0))
                + " " + wand.ask("field", AWAY, "7") + " " + wand.ask("field", UNLOADED, "8") + " " + wand.ask("field", UNLOADED, "100"));
    }

    // ---- 独自の液体

    private void fluid() {
        set(TANK, TckWand.MOD + ":chest");
        set(NEXT_TANK, TckWand.MOD + ":chest");
        set(WATER_ONLY, TckWand.MOD + ":machine[facing=north]");
        set(KEPT, TckWand.MOD + ":chest");
        wand.ask("fill", KEPT, BRINE, "77");
        TckFluidPort port = world.fluidPort(TANK, Direction.UP).get();
        seen.put("fluid.fill", wand.ask("fill", TANK, BRINE, "1234") + " " + wand.ask("fluid", TANK));
        seen.put("fluid.port", port.insert("minecraft:water", 100, true) + " " + port.insert(BRINE, 100, true) + " " + port.extract("minecraft:water", 100, true)
                + " " + port.extract(BRINE, 334, true) + " " + port.contents());
        seen.put("fluid.pour", wand.ask("pour", TANK, "EAST", "400") + " " + wand.ask("fluid", TANK) + ", " + wand.ask("fluid", NEXT_TANK));
        // accept に縛られるのは、外からの操作だけ
        TckFluidPort water = world.fluidPort(WATER_ONLY, Direction.UP).get();
        seen.put("fluid.refused", water.insert(BRINE, 10, true) + " " + water.insert("minecraft:water", 10, false) + " " + wand.ask("fluid", WATER_ONLY));

        // 壊したアイテムにも残る
        host.holdNew(Id.parse("minecraft:iron_pickaxe"));
        world.takeDrops(TANK);
        world.breakBlock(TANK);
        List<CrossItemStack> drops = world.takeDrops(TANK);
        host.holdNothing();
        host.hold(drops.get(0));
        world.rightClick(at(TANK, 0, -1, 0), Direction.UP, 0, 0);
        seen.put("fluid.placed", drops.size() + " " + wand.ask("fluid", TANK));
    }

    /** 独自の液体を使うレシピ。バケツは無いので、空のバケツではくめない。 */
    private void mixed(TckSteps steps) {
        steps.then(() -> {
            set(MIXER, TckWand.MOD + ":mixer");
            world.fluidPort(MIXER, Direction.UP).get().insert(BRINE, 1500, true);
            world.fluidPort(MIXER, Direction.UP).get().insert("minecraft:lava", 100, true);
        });
        steps.ticks(20);
        steps.then(() -> {
            seen.put("fluid.recipe", wand.ask("mixer", MIXER) + " | " + TckBlockEntities.contents(world, MIXER));
            host.holdNothing();
            host.hold(TckBlockEntities.stack("minecraft:bucket", 1));
            world.rightClick(MIXER, Direction.UP, 0, 0);
            seen.put("fluid.bucket", TckBlockEntities.describe(host.held()) + " | " + wand.ask("mixer", MIXER));
        });
    }

    // ---- ブロックを壊す

    /** 鉄のツルハシで壊したのと同じものを落とす。黒曜石は、壊れても落ちない。 */
    private void smash() {
        world.takeDrops(BREAK);
        for (String block : new String[] {"stone", "diamond_ore", "obsidian", "glass", "bedrock", "water", "air"}) {
            set(BREAK, "minecraft:" + block);
            seen.put("smash." + block, broken());
        }
        set(BREAK, "minecraft:chest");
        world.putItem(BREAK, 0, "minecraft:dirt", 5);
        seen.put("smash.chest", broken());
        set(BREAK, TckWand.MOD + ":machine[facing=north]");
        world.port(BREAK, Direction.UP).get().insert(1, TckBlockEntities.stack("minecraft:dirt", 5), true);
        seen.put("smash.machine", broken());
        seen.put("smash.unloaded", wand.ask("smash", UNLOADED));
    }

    private String broken() {
        String broken = wand.ask("smash", BREAK) + ", empty: " + world.stateAt(BREAK).equals("minecraft:air") + " | " + TckBlockEntities.drops(world, BREAK);
        set(BREAK, "minecraft:air");
        return broken;
    }

    // ---- 空

    private void sky(TckSteps steps) {
        steps.then(() -> {
            world.command("execute in minecraft:the_nether run forceload add 0 0");
            nether = world.nether().join("TckNatureNether");
        });
        steps.until("ネザーの読み込み", () -> !TckWand.ask(nether, "read", NETHER).equals("unloaded"));
        steps.then(() -> {
            seen.put("sky.open", wand.ask("sky", at(8, 1, 8)));
            // 昼と夜は、空が見えるかには関係しない
            started = Long.parseLong(wand.ask("now", AREA));
            world.command("time set 18000");
            seen.put("now.set", Long.parseLong(wand.ask("now", AREA)) - started);
            seen.put("sky.night", wand.ask("sky", at(8, 1, 8)) + " " + wand.ask("clock", AREA));
            set(at(8, 5, 8), "minecraft:glass");
        });
        // 光は、版によっては、別のスレッドで遅れて計算し直す
        steps.ticks(20);
        steps.then(() -> {
            seen.put("now.later", Long.parseLong(wand.ask("now", AREA)) - started >= 20);
            seen.put("sky.glass", wand.ask("sky", at(8, 1, 8)));
            set(at(8, 5, 8), "minecraft:stone");
        });
        steps.until("石の下が暗くなる", () -> wand.ask("sky", at(8, 1, 8)).startsWith("sky=false"));
        steps.then(() -> {
            seen.put("sky.stone", wand.ask("sky", at(8, 1, 8)) + ", above it: " + wand.ask("sky", at(8, 6, 8)));
            set(at(8, 5, 8), "minecraft:air");
            seen.put("sky.unloaded", wand.ask("sky", UNLOADED));
            seen.put("seed", wand.ask("seed", AREA));
        });
        // 遅れたサーバーが tick をまとめて進めると、雨のほうが、別のスレッドの光より先に来る
        steps.until("石を外すと明るくなる", () -> wand.ask("sky", at(8, 1, 8)).startsWith("sky=true"));
        steps.then(() -> world.command("weather rain"));
        // 雨は、少しずつ強くなる
        steps.until("雨が降る", () -> wand.ask("sky", at(8, 1, 8)).endsWith("rain=true"));
        steps.then(() -> {
            seen.put("sky.rain", wand.ask("sky", at(8, 1, 8)));
            seen.put("sky.nether", TckWand.ask(nether, "sky", NETHER) + ", same clock: "
                    + TckWand.ask(nether, "clock", NETHER).equals(wand.ask("clock", AREA)) + ", seed " + TckWand.ask(nether, "seed", NETHER));
            seen.put("chunk.nether", TckWand.ask(nether, "field", AREA) + " " + TckWand.ask(nether, "field", AREA, "42") + " " + wand.ask("field", AREA)
                    + ", same now: " + TckWand.ask(nether, "now", NETHER).equals(wand.ask("now", AREA)));
            world.command("weather clear");
            world.command("execute in minecraft:the_nether run forceload remove 0 0");
        });
        steps.until("雨がやむ", () -> wand.ask("sky", at(8, 1, 8)).endsWith("rain=false"));
        steps.then(() -> world.command("time set 6000"));
    }

    // ---- 体

    private void body(TckSteps steps) {
        steps.then(() -> {
            player = world.join("TckNature");
            player.stand(STAND);
            // 参加した直後の 60 tick は、ダメージを受けない
            ticks(70);
            world.command("summon minecraft:cow " + (STAND.x() + 3.5) + " " + (STAND.y() + 1) + " " + (STAND.z() + 0.5) + " {NoAI:1b}");
        });
        BlockPosition cow = at(STAND, 3, 1, 0);
        steps.until("生き物の読み込み", () -> !wand.ask("living", cow, "1").isEmpty());
        steps.then(() -> {
            seen.put("heal.cow", wand.ask("hurt", cow, "4") + ", " + wand.ask("cure", cow, "3", "near") + ", " + wand.ask("cure", cow, "100", "near"));
            seen.put("heal.player", TckWand.ask(player, "hurtMe", STAND, "10") + ", " + TckWand.ask(player, "cure", STAND, "4", "me")
                    + ", " + TckWand.ask(player, "cure", STAND, "1000", "me"));
            world.command("kill @e[type=cow,x=" + cow.x() + ",y=" + cow.y() + ",z=" + cow.z() + ",distance=..5]");
            world.takeDrops(cow);

            List<String> effects = new ArrayList<>();
            // 弱いものは、長くても、強いものを隠さない
            for (String effect : new String[] {"speed 200 2", "speed 400 1", "speed 100 3", "haste 20 1"}) {
                TckWand.ask(player, "affect", STAND, effect.split(" "));
                effects.add(player.effects().toString());
            }
            ticks(25);
            effects.add(player.effects().toString());
            seen.put("effects", effects);
        });
    }

    /** 版で ID の違うものを出し、{@code cf:} の名前で返るかを見る。 */
    private void summonTypes() {
        for (int i = 0; i < TYPES.length; i++) {
            world.command("summon " + local(TYPES[i]) + " " + (COW.x() + 3 * i + 0.5) + " " + COW.y() + " " + (COW.z() + 0.5) + " {NoAI:1b}");
        }
    }

    /** cf: の ID を、このターゲットの生き物の ID にする。 */
    private static String local(String type) {
        return local("ENTITY", type);
    }

    private static String local(String kind, String id) {
        try {
            return TckScenario.content().stream().filter(row -> row[0].equals(kind) && row[1].equals(id)).findFirst().get()[2];
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 手に持ったアイテムでの、生き物の右クリック。書いたデータが、手の実物に残るか。 */
    private void useOnLiving() {
        seen.put("types", wand.ask("types", COW, "8"));
        player = world.join("TckUse");
        player.stand(STAND);
        for (String answer : new String[] {"pass", "success", "consume", "fail"}) {
            for (boolean creative : new boolean[] {false, true}) {
                player.setInventory(0, prod(answer));
                boolean used = player.useOnLiving(COW, creative);
                seen.put("use." + answer + (creative ? ".creative" : ""), used + ", uses " + uses(player));
            }
        }
        seen.put("use.context", player.inventory(0).get(TckWand.<String>key("use_context")));
        for (String type : TYPES) {
            world.command("kill @e[type=" + local(type).replace("minecraft:", "") + ",x=" + COW.x() + ",y=" + COW.y() + ",z=" + COW.z() + ",distance=..10]");
        }
        world.takeDrops(COW);
    }

    /** 生き物を右クリックすると、answer のとおりに答えて、数えるアイテム。 */
    static CrossItemStack prod(String answer) {
        CrossItemStack prod = TckBlockEntities.stack(TckWand.MOD + ":prod", 1);
        prod.set(TckWand.<String>key("answer"), answer.toUpperCase(Locale.ROOT));
        return prod;
    }

    static int uses(TckPlayer player) {
        return player.inventory(0).get(TckWand.<Integer>key("uses"));
    }

    private void interval() {
        player = world.join("TckInterval");
        player.stand(STAND);
        TckWand.ask(player, "called", STAND);
        ticks(100);
        seen.put("interval", TckWand.ask(player, "called", STAND));
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) {
            player.tick();
            player.tickBody();
        }
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + block);
    }

    private static BlockPosition at(int x, int y, int z) {
        return at(AREA, x, y, z);
    }

    private static BlockPosition at(BlockPosition from, int x, int y, int z) {
        return TckBlockEntities.at(from, x, y, z);
    }
}
