package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * 飛んでいく弾の手順。projectiles.json に書き出す。{@link TckPlants} のあとに、離れた場所で行う。使えないターゲットでは何もしない。
 * 弾の寿命は 60 tick。読み込むのは東西に並ぶ 3 つのチャンクだけで、弾の道は、その中か、わざと外に向ける。
 */
final class TckProjectiles {
    private static final BlockPosition AREA = BlockPosition.of(608, 100, 96);
    /** 1 tick に進む距離。10 ブロック先の壁には 24 tick 目に当たり、ちょうど面の上で止まることは無い。 */
    private static final String SPEED = "0.4";
    /** 水をためる溝。水は 7 ブロックしか流れないので、口からはあふれない。 */
    private static final BlockPosition TROUGH = at(8, 1, 8);
    /** ポータルと爆発の横を通る道。 */
    private static final BlockPosition HARSH = at(8, 21, 8);
    /** 次のチャンクの壁に当たる道。 */
    private static final BlockPosition BORDER = at(8, 41, 8);

    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;

    TckProjectiles(TckHost host, Map<String, Object> seen) {
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    // ---- 1 回目の起動

    void firstRun(TckSteps steps) {
        if (!TckNature.has("projectile")) {
            return;
        }
        load(steps);
        steps.then(() -> {
            fill(at(8, 0, 7), at(18, 1, 9), "minecraft:stone");
            fill(at(8, 1, 8), at(17, 1, 8), "minecraft:air");
            fill(TckBlockEntities.at(BORDER, 12, -1, -1), TckBlockEntities.at(BORDER, 12, 1, 1), "minecraft:stone");
        });
        // ブロックが読めても、実体が動き始めるまでには間があり、それまでは撃てない
        steps.until("弾を撃てる", () -> shoot(TROUGH, SPEED + " 0 0", 7).equals("true"));
        // 20 tick ではまだ飛んでいて、30 tick では当たっている
        steps.ticks(20);
        steps.then(() -> seen.put("flying", world.projectiles().size() + " " + hits()));
        hit(steps, "hit", 10);
        if (TckNature.has("block.plant")) {
            steps.then(() -> {
                set(at(12, 0, 8), "minecraft:dirt");
                set(at(12, 1, 8), TckPlants.SPROUT);
                shoot(TROUGH, SPEED + " 0 0", 8);
            });
            hit(steps, "throughPlant", 30);
            steps.then(() -> seen.put("throughPlant.plant", world.stateAt(at(12, 1, 8))));
        }
        steps.then(() -> set(at(17, 1, 8), "minecraft:water"));
        steps.ticks(40);
        steps.then(() -> shoot(TROUGH, SPEED + " 0 0", 9));
        hit(steps, "throughWater", 30);
        steps.then(() -> fill(at(8, 1, 8), at(17, 1, 8), "minecraft:air"));

        steps.then(() -> shoot(at(8, 5, 8), "0 " + SPEED + " 0", 1));
        steps.ticks(55);
        steps.then(() -> seen.put("lifetime.55", world.projectiles().size()));
        steps.ticks(10);
        steps.then(() -> {
            seen.put("lifetime.65", world.projectiles().size() + " " + hits());
            // 120 ブロック先までの道
            seen.put("unloaded", shoot(TROUGH, "-2 0 0", 1) + " " + world.projectiles().size());
        });
        harsh(steps);
        border(steps);
        steps.then(() -> {
            world.command("summon crossforge2:projectile " + TckWand.words(at(8, 5, 8)));
            world.command("summon crossforge2:projectile " + TckWand.words(at(8, 6, 8)) + " {crossforge2:{\"-kind\":\"removedmod:bolt\"}}");
        });
        steps.ticks(3);
        steps.then(() -> {
            seen.put("unknown", world.projectiles().size());
            shoot(BORDER, SPEED + " 0 0", 11);
        });
        steps.ticks(5);
        steps.then(() -> {
            seen.put("kept", world.projectiles().size());
            area().forEach(chunk -> world.force(chunk, false));
        });
    }

    /** ポータルを通り、横で爆発が起きても、曲がらず、別の次元にも移らない。 */
    private void harsh(TckSteps steps) {
        steps.then(() -> {
            fill(TckBlockEntities.at(HARSH, 10, -1, -1), TckBlockEntities.at(HARSH, 10, 1, 1), "minecraft:obsidian");
            fill(TckBlockEntities.at(HARSH, 5, -2, -1), TckBlockEntities.at(HARSH, 5, 2, 2), "minecraft:obsidian");
            fill(TckBlockEntities.at(HARSH, 5, -1, 0), TckBlockEntities.at(HARSH, 5, 1, 1), "minecraft:air");
            set(TckBlockEntities.at(HARSH, 5, -1, 0), "minecraft:fire");
        });
        steps.ticks(3);
        steps.then(() -> {
            seen.put("harsh.portal", world.stateAt(TckBlockEntities.at(HARSH, 5, 0, 0)).contains("portal"));
            shoot(HARSH, SPEED + " 0 0", 10);
        });
        // ポータルを過ぎてから。爆発はポータルも消す
        steps.ticks(14);
        steps.then(() -> {
            seen.put("harsh.passed", world.projectiles().size());
            // 名前は 1.20.3 で変わった
            world.command("summon minecraft:tnt " + (HARSH.x() + 7) + " " + HARSH.y() + " " + (HARSH.z() + 1.5) + " {Fuse:0,fuse:0}");
        });
        hit(steps, "harsh", 16);
    }

    /** 弾の先のチャンクだけが外れたときと、弾のいるチャンクも外れたとき。どちらも寿命より長く待ってから戻す。 */
    private void border(TckSteps steps) {
        steps.then(() -> {
            seen.put("border.shoot", shoot(BORDER, SPEED + " 0 0", 12));
            area().skip(1).forEach(chunk -> world.force(chunk, false));
        });
        steps.ticks(100);
        steps.then(() -> {
            seen.put("border.waiting", positions() + " " + hits());
            area().skip(1).forEach(chunk -> world.force(chunk, true));
        });
        steps.until("弾の先のチャンクの読み込み", () -> area().allMatch(world::isLoaded) && world.projectiles().isEmpty());
        hit(steps, "border", 1);
        steps.then(() -> seen.put("unload.shoot", shoot(BORDER, SPEED + " 0 0", 13)));
        steps.ticks(5);
        steps.then(() -> area().forEach(chunk -> world.force(chunk, false)));
        steps.until("弾のいるチャンクが外れる", () -> !world.isLoaded(AREA));
        steps.ticks(100);
        steps.then(() -> {
            seen.put("unload.waiting", world.isLoaded(AREA) + " " + hits());
            area().forEach(chunk -> world.force(chunk, true));
        });
        landed(steps, "unload");
    }

    // ---- 2 回目の起動

    void afterRestart(TckSteps steps) {
        if (!TckNature.has("projectile")) {
            return;
        }
        load(steps);
        landed(steps, "kept");
        steps.then(() -> area().forEach(chunk -> world.force(chunk, false)));
    }

    // ---- 部品

    private void load(TckSteps steps) {
        steps.then(() -> area().forEach(chunk -> world.force(chunk, true)));
        steps.until("試験場の読み込み", () -> area().allMatch(world::isLoaded));
        steps.ticks(5);
    }

    private static Stream<BlockPosition> area() {
        return IntStream.range(0, 3).mapToObj(i -> at(i * 16, 0, 0));
    }

    private void hit(TckSteps steps, String name, int ticks) {
        steps.ticks(ticks);
        steps.then(() -> seen.put(name, hits() + ", flying " + world.projectiles().size()));
    }

    /** 戻したチャンクの実体は、ブロックより遅れて見える。当たるまで待ち、2 回目が無いことも見る。 */
    private void landed(TckSteps steps, String name) {
        String[] first = {""};
        steps.until("弾が当たる", () -> !(first[0] = hits()).isEmpty());
        steps.ticks(60);
        steps.then(() -> seen.put(name, first[0] + hits() + ", flying " + world.projectiles().size()));
    }

    /** ブロックの真ん中から撃つ。 */
    private String shoot(BlockPosition from, String step, int power) {
        return wand.ask("shoot", from, (step + " " + power).split(" "));
    }

    /** 前に聞いたあとで当たったもの。 */
    private String hits() {
        return wand.ask("hits", AREA);
    }

    private String positions() {
        List<Position> found = world.projectiles();
        return found.stream().map(pos -> String.format(Locale.ROOT, "%.1f %.1f %.1f", pos.x(), pos.y(), pos.z())).collect(Collectors.joining(", "));
    }

    private void fill(BlockPosition from, BlockPosition to, String block) {
        world.command("fill " + TckWand.words(from) + " " + TckWand.words(to) + " " + block);
    }

    private void set(BlockPosition pos, String block) {
        world.command("setblock " + TckWand.words(pos) + " " + block);
    }

    private static BlockPosition at(int x, int y, int z) {
        return TckBlockEntities.at(AREA, x, y, z);
    }
}
