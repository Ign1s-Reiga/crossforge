package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.projectile.CrossProjectile;
import net.reiga7953.crossforge2.api.projectile.CrossProjectileType;
import net.reiga7953.crossforge2.api.projectile.ProjectileDef;
import net.reiga7953.crossforge2.api.projectile.Projectiles;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import net.reiga7953.crossforge2.runtime.FakeGame.Shot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 弾の登録、1 tick の決まり、保存。 */
class ProjectilesTest {
    private static final DataField<Integer> CHARGE = DataField.of("charge", DataType.INT, 0).validIf(value -> value >= 0);
    private static final CrossBlockState AIR = SimpleBlockState.foreign(FakeGame.AIR, Map.of());
    private static final CrossBlockState STONE = SimpleBlockState.foreign(Id.of("minecraft", "stone"), Map.of());

    private final List<String> log = new ArrayList<>();
    private Projectiles projectiles;
    private Handle<CrossProjectileType> spark;
    private final FakeGame game = start(item -> ProjectileDef.create(item).data(CHARGE).lifetime(10)
            .onHitBlock((shot, hit) -> log.add("hit " + hit.position().x() + " " + hit.side() + " " + shot.get(CHARGE) + " " + shot.world().isClient())));

    private FakeGame start(Function<Handle<CrossItem>, ProjectileDef> def) {
        return FakeGame.start("shottest", ctx -> {
            projectiles = ctx.module(Projectiles.class);
            spark = projectiles.projectile("spark", def.apply(ctx.module(Registrar.class).item("ember", ItemDef.create())));
        });
    }

    /** x が 0 から length までの、まっすぐな空き。 */
    private void path(int length) {
        for (int x = 0; x <= length; x++) {
            game.put(BlockPosition.of(x, 0, 0), AIR);
        }
    }

    private boolean launch(double speed) {
        return projectiles.launch(game.world, spark.get(), Position.of(0.5, 0.5, 0.5), speed, 0, 0, shot -> shot.set(CHARGE, 7));
    }

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            List.copyOf(game.shots).forEach(shot -> shot.core.serverTick());
        }
    }

    @Test
    void refusesDefinitionsThatCannotWork() {
        List<Function<Handle<CrossItem>, ProjectileDef>> broken = List.of(
                item -> ProjectileDef.create(item).lifetime(0), item -> ProjectileDef.create(item).lifetime(1_201),
                item -> ProjectileDef.create(item).data(CHARGE, DataField.of("charge", DataType.BOOL, false)),
                item -> ProjectileDef.create(item).data(DataField.of("name", DataType.STRING, "").synced()),
                item -> ProjectileDef.create(item).data(DataField.of("name", DataType.STRING, "").keptOnItem()));
        broken.forEach(def -> assertEquals("CF2111", assertThrows(CrossForgeException.class, () -> start(def)).code()));
        assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> FakeGame.start("shottest", ctx -> {
            Handle<CrossItem> item = ctx.module(Registrar.class).item("ember", ItemDef.create());
            ctx.module(Projectiles.class).projectile("spark", ProjectileDef.create(item));
            ctx.module(Projectiles.class).projectile("spark", ProjectileDef.create(item));
        })).code());
    }

    @Test
    void hitsOnceAfterItIsGone() {
        path(20);
        game.put(BlockPosition.of(3, 0, 0), STONE);
        assertTrue(launch(0.5));
        assertEquals("shottest:spark", game.shots.get(0).core.kind());
        assertEquals("shottest:ember", game.runtime.projectileItem("shottest:spark").orElseThrow().toString());
        // 0.5 から始めて、4 回で 2.5。5 回目に 3.0 の面に届く
        tick(4);
        assertEquals(2.5, game.shots.get(0).position.x());
        assertEquals(List.of(), log);
        tick(1);
        assertEquals(List.of(), game.shots);
        assertEquals(List.of("hit 3 WEST 7 false"), log);
    }

    @Test
    void vanishesSilentlyAtTheEndOfItsLife() {
        path(5);
        assertTrue(launch(0.5));
        tick(10);
        assertEquals(5.5, game.shots.get(0).position.x());
        // 次の場所（x = 6）は動いていない。寿命が尽きているので、待たずに消える
        tick(1);
        assertEquals(List.of(), game.shots);
        assertEquals(List.of(), log);
    }

    @Test
    void waitsInFrontOfChunksThatDoNotRun() {
        path(4);
        assertFalse(launch(0.5), "道の終わりが動いていない");
        path(6);
        assertTrue(launch(0.5));
        tick(2);
        Map<BlockPosition, CrossBlockState> removed = game.unload(BlockPosition.of(2, 0, 0));
        tick(100);
        assertEquals(1.5, game.shots.get(0).position.x());
        removed.forEach(game::put);
        // 残りは 8 tick。待った分は減っていない
        tick(8);
        assertEquals(5.5, game.shots.get(0).position.x());
        tick(1);
        assertEquals(List.of(), game.shots);
    }

    @Test
    void refusesSpeedsAndPlacesThatAreNotNumbers() {
        path(40);
        for (double speed : new double[] {2.01, Double.NaN, Double.POSITIVE_INFINITY, 1e200}) {
            assertThrows(IllegalArgumentException.class, () -> launch(speed));
        }
        assertThrows(IllegalArgumentException.class, () -> projectiles.launch(game.world, spark.get(), Position.of(0, Double.NaN, 0), 1, 0, 0, shot -> { }));
        assertThrows(IllegalArgumentException.class, () -> projectiles.launch(game.world, () -> Id.of("a", "b"), Position.of(0, 0, 0), 1, 0, 0, shot -> { }));
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> projectiles.launch(game.world, spark.get(), Position.of(0.5, 0.5, 0.5), 1, 0, 0,
                shot -> shot.set(DataField.of("charge", DataType.INT, 0), 1))).code());
        assertEquals(List.of(), game.shots, "初めの処理が失敗したら、出さない");
        assertTrue(launch(2));
        game.world.client = true;
        assertFalse(launch(1));
    }

    @Test
    void keepsItsValuesAndItsRemainingLifeWhenSaved() {
        path(20);
        game.put(BlockPosition.of(4, 0, 0), STONE);
        assertTrue(launch(0.5));
        tick(3);
        Shot before = game.shots.remove(0);
        Save save = new Save();
        before.core.save(save.writer());
        assertEquals(Map.of("-kind", "shottest:spark", "-left", 7L, "charge", 7L), save.values);

        Shot after = load(before.position, save);
        assertEquals("shottest:spark", after.core.kind());
        tick(4);
        assertEquals(List.of("hit 4 WEST 7 false"), log);
        assertEquals(List.of(), game.warnings);
    }

    private Shot load(Position at, Save save) {
        Shot shot = game.new Shot(at, Position.of(0.5, 0, 0));
        shot.core.load(save);
        game.shots.add(shot);
        return shot;
    }

    @Test
    void repairsBrokenSavesAndRemovesUnknownKinds() {
        path(20);
        // 直したことの警告を、例外にしない
        game.runtime = new CrossForgeRuntime(game, false);
        game.runtime.initialize("shottest", "2.0", ctx -> ctx.module(Projectiles.class).projectile("spark",
                ProjectileDef.create(ctx.module(Registrar.class).item("ember", ItemDef.create())).data(CHARGE).lifetime(10)));
        Shot broken = load(Position.of(0.5, 0.5, 0.5), new Save().with("-kind", "shottest:spark").with("-left", 1L << 40).with("charge", -5L));
        assertEquals(1, game.warnings.size());
        assertTrue(game.warnings.get(0).contains("CF2402"));
        Save repaired = new Save();
        broken.core.save(repaired.writer());
        assertEquals(Map.of("-kind", "shottest:spark", "-left", 10L, "charge", 0L), repaired.values, "寿命は、定義より長くならない");
        game.shots.clear();

        for (Save unknown : List.of(new Save(), new Save().with("-kind", "gone:spark").with("-left", 5L), new Save().with("-kind", 3L))) {
            Shot shot = load(Position.of(0.5, 0.5, 0.5), unknown);
            assertEquals("", shot.core.kind());
            tick(1);
            assertEquals(List.of(), game.shots);
        }
        assertTrue(game.runtime.projectileItem("gone:spark").isEmpty());
        assertEquals(Set.of(), Set.copyOf(log));
    }

    /** 窓口は、処理が終わると使えない。 */
    @Test
    void closesTheWindowAfterTheHandler() {
        path(20);
        List<CrossProjectile> kept = new ArrayList<>();
        projectiles.launch(game.world, spark.get(), Position.of(0.5, 0.5, 0.5), 1, 0, 0, kept::add);
        assertThrows(CrossForgeException.class, () -> kept.get(0).get(CHARGE));
    }
}
