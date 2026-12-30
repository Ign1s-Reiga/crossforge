package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.structure.BlockMatch;
import net.reiga7953.crossforge2.api.structure.StructurePattern;
import net.reiga7953.crossforge2.api.structure.StructureResult;
import net.reiga7953.crossforge2.api.structure.StructureResult.Status;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 構造の判定。偽のワールドで調べる。 */
class StructurePatternTest {
    private static final CrossBlockState AIR = SimpleBlockState.foreign(Id.of("minecraft", "air"), Map.of());
    private static final BlockPosition CONTROLLER = BlockPosition.of(100, 64, -100);

    private Handle<CrossBlock> bricks;
    private Handle<CrossBlock> gold;
    private final FakeGame game = FakeGame.start("examplemod", ctx -> {
        bricks = ctx.module(Registrar.class).vanillaBlock("cf:stone_bricks");
        gold = ctx.module(Registrar.class).vanillaBlock("cf:gold_block");
    });
    private final BlockMatch wall = BlockMatch.block(bricks).or(BlockMatch.block(gold));
    /** 前後と左右を見分けられる、小さな炉。左の奥の g だけが金。 */
    private final StructurePattern furnace = StructurePattern.create()
            .layer("bbb", "bbb", "gbb")
            .layer("bCb", "b b", "b?b")
            .layer("bbb", "bbb", "bbb")
            .where('b', wall).where('g', BlockMatch.block(gold)).where(' ', BlockMatch.air()).where('?', BlockMatch.any())
            .controller('C');

    /** 正面が front の炉の、制御ブロックから見た位置。right は、正面を上にした図の右。 */
    private static BlockPosition at(Direction front, int right, int up, int back) {
        BlockPosition pos = CONTROLLER;
        for (int i = 0; i < Math.abs(right); i++) {
            pos = pos.offset(right > 0 ? front.clockwise() : front.clockwise().opposite());
        }
        for (int i = 0; i < Math.abs(up); i++) {
            pos = pos.offset(up > 0 ? Direction.UP : Direction.DOWN);
        }
        for (int i = 0; i < Math.abs(back); i++) {
            pos = pos.offset(back > 0 ? front.opposite() : front);
        }
        return pos;
    }

    private void build(Direction front, int height) {
        for (int up = -1; up <= height; up++) {
            for (int right = -1; right <= 1; right++) {
                for (int back = 0; back <= 2; back++) {
                    boolean inside = up >= 0 && up < height && right == 0 && back == 1;
                    game.put(at(front, right, up, back), inside ? AIR : bricks.get().defaultState());
                }
            }
        }
        game.put(at(front, -1, -1, 2), gold.get().defaultState());
    }

    @ParameterizedTest
    @EnumSource(names = {"NORTH", "EAST", "SOUTH", "WEST"})
    void formsInEveryDirection(Direction front) {
        build(front, 1);
        StructureResult result = furnace.check(game.world, CONTROLLER, front);
        assertEquals(Status.FORMED, result.status());
        assertEquals(List.of(at(front, -1, -1, 2)), result.positions().get('g'));
        assertEquals(List.of(at(front, 0, 0, 1)), result.positions().get(' '));
        assertEquals(23, result.positions().get('b').size());
        assertEquals(at(front, -1, -1, 0), result.positions().get('b').get(0), "図に書いた順");
        assertEquals(3, result.positions().size(), "any の記号と制御ブロックは入らない");
        assertEquals(Status.BROKEN, furnace.check(game.world, CONTROLLER, front.clockwise()).status());

        // 鏡写し。金を右の奥に移す
        game.put(at(front, -1, -1, 2), bricks.get().defaultState());
        game.put(at(front, 1, -1, 2), gold.get().defaultState());
        StructureResult mirrored = furnace.check(game.world, CONTROLLER, front);
        assertEquals(Status.BROKEN, mirrored.status());
        assertEquals(Optional.of(at(front, -1, -1, 2)), mirrored.mismatch());
        assertTrue(mirrored.positions().isEmpty());
    }

    @Test
    void aWrongBlockWinsOverUnloadedPlaces() {
        build(Direction.NORTH, 1);
        FakeGame partly = new FakeGame();
        // 初めに調べる角だけが読み込まれていない
        BlockPosition corner = at(Direction.NORTH, -1, -1, 0);
        for (int x = -1; x <= 1; x++) {
            for (int up = -1; up <= 1; up++) {
                for (int back = 0; back <= 2; back++) {
                    BlockPosition pos = at(Direction.NORTH, x, up, back);
                    if (!pos.equals(corner)) {
                        partly.put(pos, game.world.blockState(pos).get());
                    }
                }
            }
        }
        StructureResult unknown = furnace.check(partly.world, CONTROLLER, Direction.NORTH);
        assertEquals(new StructureResult(Status.UNKNOWN, Optional.empty(), Map.of()), unknown);
        BlockPosition roof = at(Direction.NORTH, 1, 1, 2);
        partly.put(roof, AIR);
        assertEquals(new StructureResult(Status.BROKEN, Optional.of(roof), Map.of()), furnace.check(partly.world, CONTROLLER, Direction.NORTH));
    }

    @Test
    void repeatsALayerAndCountsParts() {
        StructurePattern tower = StructurePattern.create()
                .layer("bbb", "bbb", "bbb")
                .layer("bCb", "b b", "bbb")
                .layer("bbb", "b b", "bbb").repeat(1, 3)
                .layer("bbb", "bbb", "bbb")
                .where('b', wall).where(' ', BlockMatch.air())
                .count(BlockMatch.block(gold), 1, 2)
                .controller('C');
        for (int height = 1; height <= 6; height++) {
            build(Direction.SOUTH, height);
            StructureResult result = tower.check(game.world, CONTROLLER, Direction.SOUTH);
            assertEquals(height >= 2 && height <= 4 ? Status.FORMED : Status.BROKEN, result.status(), "高さ " + height);
            if (height >= 2 && height <= 4) {
                assertEquals(height, result.positions().get(' ').size());
            }
        }
        // 違う場所は、いちばん先まで合っていた回数のもの。高さ 6 では、3 回繰り返したあとの天井の真ん中
        assertEquals(Optional.of(at(Direction.SOUTH, 0, 4, 1)), tower.check(game.world, CONTROLLER, Direction.SOUTH).mismatch());

        build(Direction.SOUTH, 3);
        game.put(at(Direction.SOUTH, 1, 1, 0), gold.get().defaultState());
        assertEquals(Status.FORMED, tower.check(game.world, CONTROLLER, Direction.SOUTH).status());
        game.put(at(Direction.SOUTH, 1, 1, 1), gold.get().defaultState());
        assertEquals(new StructureResult(Status.BROKEN, Optional.empty(), Map.of()), tower.check(game.world, CONTROLLER, Direction.SOUTH), "多すぎる");
        build(Direction.SOUTH, 3);
        game.put(at(Direction.SOUTH, -1, -1, 2), bricks.get().defaultState());
        assertEquals(Status.BROKEN, tower.check(game.world, CONTROLLER, Direction.SOUTH).status(), "足りない");
    }

    /** 繰り返す段が制御ブロックより下にあると、いちばん下の段の高さが変わる。 */
    @Test
    void repeatsALayerBelowTheController() {
        StructurePattern chimney = StructurePattern.create().layer("g").layer("b").repeat(1, 4).layer("C")
                .where('g', BlockMatch.block(gold)).where('b', BlockMatch.block(bricks)).controller('C');
        game.put(at(Direction.NORTH, 0, -1, 0), bricks.get().defaultState());
        game.put(at(Direction.NORTH, 0, -2, 0), bricks.get().defaultState());
        game.put(at(Direction.NORTH, 0, -3, 0), gold.get().defaultState());
        game.put(at(Direction.NORTH, 0, -4, 0), AIR);
        game.put(at(Direction.NORTH, 0, -5, 0), AIR);
        assertEquals(2, chimney.check(game.world, CONTROLLER, Direction.EAST).positions().get('b').size());
    }

    @Test
    void rejectsBadDrawings() {
        StructurePattern.Builder one = StructurePattern.create().layer("bC").where('b', wall);
        assertThrows(IllegalArgumentException.class, () -> one.controller('X'), "制御ブロックが無い");
        assertThrows(IllegalArgumentException.class, () -> StructurePattern.create().layer("CbC").where('b', wall).controller('C'), "2 つある");
        assertThrows(IllegalArgumentException.class, () -> StructurePattern.create().layer("bC").controller('C'), "知らない記号");
        assertThrows(IllegalArgumentException.class, () -> one.layer("bbb"), "行の長さ");
        assertThrows(IllegalArgumentException.class, () -> one.layer("bb", "bb"), "行の数");
        assertThrows(IllegalArgumentException.class, () -> one.where('b', wall));
        assertThrows(IllegalArgumentException.class, () -> StructurePattern.create().layer("bC").repeat(1, 2).where('b', wall).controller('C'));
        assertThrows(IllegalArgumentException.class, () -> StructurePattern.create().layer("b").repeat(2, 1));
        assertThrows(IllegalArgumentException.class, () -> StructurePattern.create().layer("b").repeat(1, 2).layer("b").repeat(1, 2));
        String row = "b".repeat(64);
        StructurePattern.Builder big = StructurePattern.create().where('b', wall).layer(row).repeat(1, 63);
        big.layer("C" + "b".repeat(63)).controller('C');
        assertThrows(IllegalArgumentException.class, () -> big.layer(row).controller('C'), "4,096 ブロックを超える");
        assertThrows(IllegalArgumentException.class, () -> furnace.check(game.world, CONTROLLER, Direction.UP));
    }
}
