package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * レシピ、タグ、明るさ、レッドストーン、鉱石の手順。
 * 場所は {@link TckBlockEntities} の試験場の中で、そちらの手順のあとに行う。
 */
final class TckContent {
    private static final BlockPosition FURNACE = BlockPosition.of(17, 104, 29);
    /** ほかの光が届かないように、火の点いたかまどから 15 ブロック以上離す。 */
    private static final BlockPosition LAMP = BlockPosition.of(29, 110, 17);
    private static final BlockPosition POWERED = BlockPosition.of(27, 104, 27);
    /** どこからも読み込まれないチャンクの端の、すぐ内側。 */
    private static final BlockPosition UNLOADED = BlockPosition.of(1616, 100, 1616);
    private static final Id ORE = Id.of(TckWand.MOD, "tin_ore");
    /** 鉱石を調べるチャンクの、1 辺の数。 */
    private static final int CHUNKS = 8;

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;

    TckContent(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        steps.then(this::crafting);
        steps.then(this::tags);
        smelting(steps);
        light(steps);
        steps.then(this::redstone);
        steps.then(() -> ores(world, ORE.toString(), "content.ores", seen));
    }

    private void crafting() {
        String ingot = TckWand.MOD + ":tin_ingot";
        seen.put("content.shapeless", host.craft("", "", ingot, "", "minecraft:stick", "", ingot, "", ""));
        seen.put("content.shapeless.any", host.craft(ingot, ingot, "minecraft:iron_ore", "", "", "", "", "", ""));
        seen.put("content.shapeless.missing", host.craft(ingot, "minecraft:stick", "", "", "", "", "", "", ""));
        // 候補が 2 つある文字
        List<String> choices = new ArrayList<>();
        for (String item : new String[] {TckWand.MOD + ":tile", "minecraft:clay_ball", "minecraft:stone"}) {
            choices.add(host.craft(item, "", "", "minecraft:chest", "", "", item, "", ""));
        }
        seen.put("content.shaped.choices", choices);
    }

    /** ゲームのレジストリから見たタグ。総称の名前空間はローダーで違うので、cf: に戻して比べる。 */
    private void tags() {
        List<String> tags = world.registered(TckWand.MOD).stream().filter(name -> name.contains("#") && name.contains(":tin_"))
                .map(name -> name.replaceAll("#(forge|c):", "#cf:")).collect(Collectors.toList());
        seen.put("content.tags", tags);
    }

    /** バニラのかまどで焼く。 */
    private void smelting(TckSteps steps) {
        steps.then(() -> {
            world.command("setblock " + TckWand.words(FURNACE) + " minecraft:furnace");
            world.putItem(FURNACE, 0, ORE.toString(), 1);
            world.putItem(FURNACE, 1, "minecraft:coal", 1);
        });
        steps.ticks(210);
        steps.then(() -> seen.put("content.smelted", world.port(FURNACE, null).map(port -> TckBlockEntities.describe(port.get(2))).orElse("none")));
    }

    private void light(TckSteps steps) {
        // 明るさは、別のスレッドで遅れて計算し直す
        BlockPosition above = BlockPosition.of(LAMP.x(), LAMP.y() + 1, LAMP.z());
        steps.then(() -> world.command("setblock " + TckWand.words(LAMP) + " " + TckWand.MOD + ":lamp"));
        // 1.14 から、明るさは別のスレッドが計算する。遅れたサーバーは tick をまとめて進めるので、tick の数では待てない
        steps.until("ランプを置いたあとの明るさ", () -> world.blockLight(above) == 3);
        steps.then(() -> {
            seen.put("content.light.off", world.blockLight(above));
            wand.ask("set", LAMP, "lit", "true");
        });
        steps.until("ランプをつけたあとの明るさ", () -> world.blockLight(above) == 14);
        steps.then(() -> {
            seen.put("content.light.on", world.blockLight(above));
            world.command("setblock " + TckWand.words(LAMP) + " minecraft:air");
        });
        steps.until("ランプを消したあとの明るさ", () -> world.blockLight(above) == 0);
        steps.then(() -> seen.put("content.light.removed", world.blockLight(above)));
    }

    private void redstone() {
        String beside = (POWERED.x() + 1) + " " + POWERED.y() + " " + POWERED.z();
        world.command("setblock " + TckWand.words(POWERED) + " " + TckWand.MOD + ":lamp");
        seen.put("content.redstone.none", wand.ask("redstone", POWERED));
        world.command("setblock " + beside + " minecraft:redstone_block");
        seen.put("content.redstone.block", wand.ask("redstone", POWERED));
        // 石を通して届く、レバーの強い信号
        world.command("setblock " + beside + " minecraft:stone");
        seen.put("content.redstone.stone", wand.ask("redstone", POWERED));
        world.command("setblock " + (POWERED.x() + 1) + " " + (POWERED.y() + 1) + " " + POWERED.z() + " minecraft:lever[face=floor,facing=north,powered=true]");
        seen.put("content.redstone.lever", wand.ask("redstone", POWERED));
        seen.put("content.redstone.unloaded", wand.ask("redstone", UNLOADED) + " " + world.isLoaded(UNLOADED));
    }

    /**
     * 石の上に草ブロックを 1 段だけ敷いた平らなワールドを作り、実際に置かれた場所を、共通部の計算と比べる。草ブロックは高さ 126 にある。
     * バニラの鉱石や土の塊に先を越された場所には置かれないので、数は計算より少なくなる。
     */
    static void ores(TckWorld world, String block, String name, Map<String, Object> seen) {
        Set<BlockPosition> expected = new HashSet<>();
        for (int x = 0; x < CHUNKS; x++) {
            for (int z = 0; z < CHUNKS; z++) {
                CrossForgeRuntime.get().generateOres(new ChunkWriter() {
                    @Override
                    public boolean isStone(int x, int y, int z) {
                        return true;
                    }

                    @Override
                    public boolean isOpenGrass(int x, int y, int z) {
                        return y == 127;
                    }

                    @Override
                    public void set(int x, int y, int z, CrossBlockState state) {
                        if (state.block().toString().equals(block)) {
                            expected.add(BlockPosition.of(x, y, z));
                        }
                    }
                }, world.oreSeed(), x, z);
            }
        }
        Set<BlockPosition> placed = world.ores(block, CHUNKS);
        System.out.println("[TCK] " + block + ": 計算 " + expected.size() + "、実際 " + placed.size());
        seen.put(name + ".expected", expected.size());
        seen.put(name + ".elsewhere", placed.stream().filter(pos -> !expected.contains(pos)).count());
        seen.put(name + ".most", placed.size() >= expected.size() * 0.8);
    }
}
