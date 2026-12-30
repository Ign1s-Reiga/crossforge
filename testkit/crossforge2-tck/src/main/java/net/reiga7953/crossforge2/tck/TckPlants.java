package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 草花の手順。plants.json に書き出す。{@link TckGear} のあとに、離れた場所で行う。使えないターゲットでは何もしない。 */
final class TckPlants {
    private static final BlockPosition AREA = BlockPosition.of(512, 100, 96);
    private static final BlockPosition PLANT = at(2, 1, 5);
    private static final BlockPosition POOL = at(7, 1, 5);
    private static final BlockPosition PUSHED = at(12, 1, 5);
    private static final BlockPosition KEPT = at(3, 1, 12);
    static final String SPROUT = TckWand.MOD + ":sprout";
    static final String BLOOM = TckWand.MOD + ":bloom";

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;

    TckPlants(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    // ---- 1 回目の起動

    void firstRun(TckSteps steps) {
        if (!TckNature.has("block.plant")) {
            return;
        }
        load(steps);
        // チャンクの準備が終わるまで、落ちたものは見えない
        steps.then(() -> {
            set(PLANT, "minecraft:dirt");
            world.breakBlock(PLANT);
        });
        steps.until("落ちたものの読み込み", () -> !world.takeDrops(PLANT).isEmpty());
        steps.then(() -> {
            world.command("fill " + TckWand.words(at(0, -1, 0)) + " " + TckWand.words(at(15, 0, 15)) + " minecraft:stone");
            soil();
            plant(PLANT, SPROUT);
            seen.put("shape", world.shapeAt(PLANT));
            set(down(PLANT), "minecraft:air");
        });
        dropped(steps, "soilGone", PLANT);
        steps.then(() -> {
            // API は土を確かめずに置く。隣が変わると落ちる
            set(down(PLANT), "minecraft:stone");
            plant(POOL, SPROUT);
            seen.put("copied", wand.ask("copy", POOL, TckWand.words(PLANT).split(" ")) + " " + id(PLANT));
            set(at(3, 1, 5), "minecraft:stone");
        });
        dropped(steps, "copied", PLANT);
        steps.then(() -> {
            // 水が広がらないように、周りを囲む
            world.command("fill " + TckWand.words(at(6, 1, 4)) + " " + TckWand.words(at(9, 1, 6)) + " minecraft:stone");
            set(at(8, 1, 5), "minecraft:air");
            set(POOL, "minecraft:air");
            plant(POOL, SPROUT);
            set(at(8, 1, 5), "minecraft:water");
            // 1.12.2 の水は、隣が変わるまで流れ出さない
            set(at(8, 2, 5), "minecraft:stone");
        });
        dropped(steps, "washed", POOL);
        steps.then(() -> {
            plant(PUSHED, SPROUT);
            set(at(11, 1, 5), "minecraft:piston[facing=east]");
            set(at(10, 1, 5), "minecraft:redstone_block");
        });
        dropped(steps, "pushed", PUSHED);
        if (TckNature.has("worldgen.plant")) {
            steps.then(() -> TckContent.ores(world, SPROUT, "patch", seen));
        }
        steps.then(() -> {
            plant(KEPT, BLOOM);
            wand.ask("put", KEPT, "label", "kept");
            seen.put("kept", id(KEPT) + " " + wand.ask("get", KEPT, "label"));
            world.force(AREA, false);
        });
    }

    /** 上の面に置けたか。砂が落ちないように、床の下も石にしてある。 */
    private void soil() {
        List<String> results = new ArrayList<>();
        int x = 1;
        for (String block : new String[] {"grass_block", "dirt", "stone", "sand"}) {
            BlockPosition soil = at(x += 2, 0, 1);
            set(soil, "minecraft:" + block);
            host.hold(TckBlockEntities.stack(SPROUT, 2));
            world.rightClick(soil, Direction.UP, 0, 90);
            results.add(block + " " + id(TckBlockEntities.at(soil, 0, 1, 0)) + " left " + host.held().count());
        }
        seen.put("soil", results);
    }

    private void dropped(TckSteps steps, String name, BlockPosition pos) {
        steps.ticks(10);
        steps.then(() -> seen.put(name + ".dropped", !id(pos).equals(SPROUT) + " " + TckBlockEntities.drops(world, pos)));
    }

    // ---- 2 回目の起動

    void afterRestart(TckSteps steps) {
        if (!TckNature.has("block.plant")) {
            return;
        }
        load(steps);
        steps.then(() -> {
            seen.put("kept", id(KEPT) + " " + wand.ask("get", KEPT, "label"));
            world.force(AREA, false);
        });
    }

    // ---- 部品

    private void load(TckSteps steps) {
        steps.then(() -> world.force(AREA, true));
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
    }

    private void plant(BlockPosition pos, String plant) {
        set(down(pos), "minecraft:dirt");
        set(pos, plant);
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + block);
    }

    /** 状態を除いた ID。 */
    private String id(BlockPosition pos) {
        return world.stateAt(pos).replaceFirst("\\[.*", "");
    }

    private static BlockPosition down(BlockPosition pos) {
        return TckBlockEntities.at(pos, 0, -1, 0);
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
