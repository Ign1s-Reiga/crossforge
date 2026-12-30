package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.worlddata.ChunkData;
import net.reiga7953.crossforge2.api.worlddata.OwnerData;
import net.reiga7953.crossforge2.api.worlddata.WorldData;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 持ち主ごとの値の、保存と修復。 */
class WorldDataTest {
    private static final UUID ALICE = new UUID(1, 1);
    private static final UUID BOB = new UUID(2, 2);

    private FakeGame game;
    private OwnerData<Integer> blood;
    private OwnerData<String> title;
    private OwnerData<Boolean> joined;
    private OwnerData<Long> time;
    private ChunkData<Integer> field;

    private void start(Save saved, boolean strict) {
        game = new FakeGame();
        game.savedWorldData = saved;
        new CrossForgeRuntime(game, strict).initialize("examplemod", "2.0", ctx -> {
            WorldData data = ctx.module(WorldData.class);
            blood = data.perOwner("blood", DataType.INT, 0);
            title = data.perOwner("title", DataType.STRING, "none");
            joined = data.perOwner("joined", DataType.BOOL, false);
            time = data.perOwner("time", DataType.LONG, -1L);
            field = data.perChunk("field", DataType.INT, 100);
        });
    }

    private Save save() {
        Save save = new Save();
        game.worldData.save(save.writer());
        return save;
    }

    @Test
    void keepsAValuePerOwner() {
        start(null, true);
        assertEquals(0, blood.get(game.world, ALICE));
        assertEquals(0, game.worldDataChanges);
        blood.set(game.world, ALICE, 100);
        blood.set(game.world, BOB, 7);
        title.set(game.world, ALICE, "mage");
        joined.set(game.world, ALICE, true);
        time.set(game.world, BOB, 1L << 40);
        assertEquals(5, game.worldDataChanges);
        blood.set(game.world, BOB, 7);
        assertEquals(5, game.worldDataChanges, "同じ値なら保存し直さない");
        assertEquals("examplemod:blood", blood.id().toString());

        Save saved = save();
        assertEquals("{examplemod:blood={" + ALICE + "=100, " + BOB + "=7}, examplemod:joined={" + ALICE + "=1}, examplemod:time={" + BOB
                + "=1099511627776}, examplemod:title={" + ALICE + "=mage}}", saved.toString(), "この形は変えられない");
        start(saved, true);
        assertEquals(List.of(100, 7, "mage", true, 1L << 40), List.of(blood.get(game.world, ALICE), blood.get(game.world, BOB),
                title.get(game.world, ALICE), joined.get(game.world, ALICE), time.get(game.world, BOB)));
        assertEquals("none", title.get(game.world, BOB));
    }

    /** 壊れた値だけを捨てる。知らない MOD の値は、読めない中身も含めて残す。 */
    @Test
    void repairsOnlyWhatIsBroken() {
        Save other = new Save().with("not-a-uuid", new Object());
        Save saved = new Save()
                .with("examplemod:blood", new Save().with(ALICE.toString(), 5L).with(BOB.toString(), 1L << 40).with("1-1-1-1-1", 3L).with("x", 3L))
                .with("examplemod:title", 3L)
                .with("examplemod:joined", new Save().with(ALICE.toString(), "yes").with(BOB.toString(), 1L))
                .with("removedmod:mana", other)
                .with("broken", "text");
        start(saved, false);
        assertEquals(5, blood.get(game.world, ALICE));
        assertEquals(0, blood.get(game.world, BOB), "INT に入らない");
        assertTrue(joined.get(game.world, BOB));
        assertEquals("none", title.get(game.world, ALICE));
        assertEquals(1, game.warnings.size(), game.warnings.toString());
        for (String part : List.of("CF2402", "examplemod:blood の " + BOB, "1-1-1-1-1", "examplemod:title", "examplemod:joined の " + ALICE, "broken")) {
            assertTrue(game.warnings.get(0).contains(part), part);
        }
        blood.set(game.world, BOB, 9);
        assertEquals("{examplemod:blood={" + ALICE + "=5, " + BOB + "=9}, examplemod:joined={" + BOB + "=1}, removedmod:mana=" + other + "}",
                save().toString());
    }

    /** strict でも、読み込みの途中では投げない。そこで投げると、ゲームは保存を捨てて作り直す。 */
    @Test
    void strictModeKeepsTheOtherValues() {
        start(new Save().with("examplemod:blood", new Save().with(ALICE.toString(), "?").with(BOB.toString(), 3L)), true);
        assertThrows(CrossForgeException.class, () -> blood.get(game.world, BOB));
        assertEquals(3, blood.get(game.world, BOB));
    }

    @Test
    void refusesOtherThreadsAndTheClient() {
        start(null, false);
        blood.set(game.world, ALICE, 3);
        game.onServerThread = false;
        assertTrue(assertThrows(CrossForgeException.class, () -> blood.get(game.world, ALICE)).getMessage().contains("CF2205"));
        assertThrows(CrossForgeException.class, () -> blood.set(game.world, ALICE, 4));
        game.onServerThread = true;
        game.world.client = true;
        assertThrows(CrossForgeException.class, () -> blood.set(game.world, ALICE, 4));
        game.world.client = false;
        assertEquals(3, blood.get(game.world, ALICE));
    }

    @Test
    void refusesValuesThatCannotBeSaved() {
        start(null, false);
        assertThrows(NullPointerException.class, () -> blood.set(game.world, ALICE, null));
        assertThrows(NullPointerException.class, () -> blood.get(game.world, null));
        assertThrows(IllegalArgumentException.class, () -> title.set(game.world, ALICE, "x".repeat(40_000)));
        assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            ctx.module(WorldData.class).perOwner("a", DataType.INT, 0);
            ctx.module(WorldData.class).perOwner("a", DataType.INT, 0);
        }), "CF2102");
    }

    @Test
    void keepsAValuePerChunk() {
        start(null, true);
        assertEquals(100, field.get(game.world, BlockPosition.of(0, 0, 0)));
        field.set(game.world, BlockPosition.of(15, 200, -1), 7);
        field.set(game.world, BlockPosition.of(-1, 0, -17), 8);
        game.world.dimension = "minecraft:the_nether";
        assertEquals(100, field.get(game.world, BlockPosition.of(0, 0, -1)), "次元が違えば別");
        field.set(game.world, BlockPosition.of(0, 0, -16), 9);
        assertEquals(3, game.worldDataChanges);
        field.set(game.world, BlockPosition.of(3, 5, -2), 9);
        field.set(game.world, BlockPosition.of(64, 0, 0), 100);
        assertEquals(3, game.worldDataChanges, "同じ値なら保存し直さない");

        Save saved = save();
        assertEquals(Map.of("minecraft:the_nether", Map.of("0,-1", 9L), "minecraft:overworld", Map.of("0,-1", 7L, "-1,-2", 8L)),
                plain(saved.values.get("examplemod:field")), "この形は変えられない");
        start(saved, true);
        assertEquals(List.of(7, 8, 100), List.of(field.get(game.world, BlockPosition.of(0, 0, -16)), field.get(game.world, BlockPosition.of(-16, 0, -32)),
                field.get(game.world, BlockPosition.of(0, 0, 0))));
        field.set(game.world, BlockPosition.of(0, 0, -16), 100);
        field.set(game.world, BlockPosition.of(-16, 0, -32), 100);
        assertEquals("{examplemod:field={minecraft:the_nether={0,-1=9}}}", save().toString(), "既定値に戻すと消える");
        assertEquals(2, game.worldDataChanges);
        game.world.dimension = "minecraft:the_nether";
        field.set(game.world, BlockPosition.of(0, 0, -16), 100);
        assertEquals("{}", save().toString());
    }

    /** 並びは Java の版で違うので、文字にせずに比べる。 */
    private static Map<String, Object> plain(Object dimensions) {
        Map<String, Object> plain = new HashMap<>();
        ((Save) dimensions).values.forEach((dimension, chunks) -> plain.put(dimension, ((Save) chunks).values));
        return plain;
    }

    @Test
    void repairsOnlyTheBrokenChunks() {
        start(new Save().with("examplemod:field", new Save()
                .with("minecraft:overworld", new Save().with("1,2", 5L).with("1,-0", 5L).with("01,2", 5L).with("3", 5L).with("4,4", "x"))
                .with("minecraft:the_end", 3L)), false);
        assertEquals(5, field.get(game.world, BlockPosition.of(16, 0, 32)));
        assertEquals(1, game.warnings.size(), game.warnings.toString());
        for (String part : List.of("CF2402", "の 1,-0 の", "の 01,2 の", "の 3 の", "の 4,4 の", "examplemod:field の minecraft:the_end の値すべて")) {
            assertTrue(game.warnings.get(0).contains(part), part + " " + game.warnings);
        }
        assertEquals("{examplemod:field={minecraft:overworld={1,2=5}}}", save().toString());
    }

    @Test
    void chunksShareTheNamesAndTheRulesOfOwners() {
        start(null, false);
        game.onServerThread = false;
        assertTrue(assertThrows(CrossForgeException.class, () -> field.get(game.world, BlockPosition.of(0, 0, 0))).getMessage().contains("CF2205"));
        assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            ctx.module(WorldData.class).perOwner("a", DataType.INT, 0);
            ctx.module(WorldData.class).perChunk("a", DataType.INT, 0);
        })).code());
    }
}
