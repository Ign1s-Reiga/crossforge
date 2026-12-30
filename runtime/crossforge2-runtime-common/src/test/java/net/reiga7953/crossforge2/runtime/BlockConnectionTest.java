package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.BlockShape;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Player;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ブロックどうしのつながり。形、隣の通知、レッドストーンの出力、クライアントに届く値、バニラのブロック。 */
class BlockConnectionTest {
    private static final BlockPosition POS = BlockPosition.of(1, 2, 3);
    private static final Map<Direction, BlockProperty<Boolean>> SIDES = new EnumMap<>(Direction.class);
    private static final DataField<Integer> POWER = DataField.of("power", DataType.INT, 0).validIf(n -> n >= 0 && n <= 15);
    private static final DataField<Integer> OTHER = DataField.of("other", DataType.INT, 0);

    static {
        for (Direction side : Direction.values()) {
            SIDES.put(side, BlockProperty.bool(side.name().toLowerCase(Locale.ROOT)));
        }
    }

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private final List<String> calls = new ArrayList<>();
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;

    private void init(Consumer<ModContext> mod) {
        runtime.initialize("examplemod", "2.0", mod::accept);
    }

    private void register(BlockDef block, BlockEntityDef def) {
        init(ctx -> {
            this.block = ctx.module(Registrar.class).block("conduit", block);
            type = ctx.module(BlockEntities.class).attach(this.block, def);
        });
    }

    private CrossBlockEntity at(BlockPosition pos) {
        return type.get().at(game.world, pos).get();
    }

    private void tick() {
        List.copyOf(game.blocks.values()).forEach(placed -> placed.core.serverTick());
    }

    private static BlockDef conduit() {
        BlockDef def = BlockDef.create(BlockMaterial.METAL);
        SIDES.values().forEach(def::property);
        return def;
    }

    // ---- 接続

    /** 何百本つながっていても、1 本の変化で計算し直すのは隣だけ。 */
    @Test
    void aChangeOnlyReachesTheNeighbors() {
        int length = 400;
        register(conduit(), BlockEntityDef.create().onLoad(this::connect).onNeighborChanged(this::connect));
        List<BlockPosition> line = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            line.add(BlockPosition.of(i, 0, 0));
            game.place(block, line.get(i));
        }
        for (int i = 0; i < 10; i++) {
            tick();
        }
        assertEquals("east", connected(line.get(0)));
        assertEquals("west,east", connected(line.get(200)));
        assertEquals("west", connected(line.get(length - 1)));
        calls.clear();
        tick();
        assertEquals(List.of(), calls, "落ち着いたあとは、何も呼ばれない");

        // 真ん中の 1 本を壊す
        game.world.setBlockState(line.get(200), SimpleBlockState.foreign(FakeGame.AIR, Map.of()));
        for (int i = 0; i < 10; i++) {
            tick();
        }
        assertEquals("west", connected(line.get(199)));
        assertEquals("east", connected(line.get(201)));
        // 隣の 2 本が 1 回ずつ。その 2 本の状態が変わったことを聞いた、さらに隣の 2 本が 1 回ずつ
        assertEquals(4, calls.size(), calls.toString());
    }

    /** 6 面をまとめて変えるので、隣への知らせは 1 回になる。 */
    private void connect(CrossBlockEntity be) {
        calls.add(be.position().toString());
        CrossBlockState state = be.state();
        for (Direction side : Direction.values()) {
            state = state.with(SIDES.get(side), type.get().at(be.world(), be.position().offset(side)).isPresent());
        }
        be.world().setBlockState(be.position(), state);
    }

    private String connected(BlockPosition pos) {
        CrossBlockState state = at(pos).state();
        return String.join(",", SIDES.values().stream().filter(state::get).map(BlockProperty::name).toList());
    }

    // ---- レッドストーンの出力

    /** 東にだけ、保存した強さで出す。 */
    private static BlockEntityDef emitter() {
        return BlockEntityDef.create().data(POWER, OTHER).redstoneOutput((be, side) -> side == Direction.EAST ? be.get(POWER) : 0);
    }

    @Test
    void emitsPerSideAndTellsTheNeighborsOnlyWhenItChanges() {
        register(BlockDef.create(BlockMaterial.METAL), emitter());
        assertTrue(game.factories.get(block.id()).emitsRedstone());
        FakeBlock placed = game.place(block, POS);
        // まだ誰も強さを聞いていなくても、変わったら知らせる
        at(POS).set(POWER, 7);
        assertEquals(1, placed.redstoneChanges);
        assertEquals(7, placed.toldEast, "ダストは、知らせを受けたその場で聞き返す");
        assertEquals(7, placed.core.redstoneOutput(Direction.EAST));
        assertEquals(0, placed.core.redstoneOutput(Direction.WEST));
        assertEquals(7, game.world.redstonePower(POS.offset(Direction.EAST)));
        assertEquals(0, game.world.redstonePower(POS.offset(Direction.WEST)));
        assertEquals(7, game.world.redstonePower(POS.offset(Direction.EAST), Direction.WEST));
        assertEquals(0, game.world.redstonePower(POS.offset(Direction.EAST), Direction.UP));
        at(POS).set(POWER, 7);
        at(POS).set(OTHER, 1);
        assertEquals(1, placed.redstoneChanges, "強さが変わらなければ、知らせない");

        FakeBlock loaded = placed.reload();
        loaded.core.serverTick();
        assertEquals(0, loaded.redstoneChanges, "読み込んだだけでは知らせない");
        at(POS).set(POWER, 0);
        assertEquals(1, loaded.redstoneChanges, "読み込んだときに出していた強さから変わった");
        at(POS).set(POWER, 3);
        loaded.core.removed();
        assertEquals(0, loaded.core.redstoneOutput(Direction.EAST), "壊れたあとは出さない");
    }

    /** 替えた先が強さを引き継いだことも、隣に知らせる。 */
    @Test
    void tellsTheNeighborsAfterReplacingTheBlock() {
        List<Handle<CrossBlock>> blocks = new ArrayList<>();
        init(ctx -> {
            for (String name : List.of("dim", "bright")) {
                blocks.add(ctx.module(Registrar.class).block(name, BlockDef.create(BlockMaterial.METAL)));
                type = ctx.module(BlockEntities.class).attach(blocks.get(blocks.size() - 1), emitter());
            }
        });
        game.place(blocks.get(1), POS);
        at(POS).set(POWER, 7);
        assertTrue(at(POS).replaceBlock(blocks.get(0).get().defaultState()));
        FakeBlock placed = game.blocks.get(POS);
        assertEquals(7, placed.core.redstoneOutput(Direction.EAST));
        assertEquals(1, placed.redstoneChanges);
    }

    @Test
    void outputsFollowTheBlockState() {
        BlockProperty<Boolean> lit = BlockProperty.bool("lit");
        register(BlockDef.create(BlockMaterial.METAL).property(lit), BlockEntityDef.create().redstoneOutput((be, side) -> {
            assertThrows(IllegalStateException.class, be::world, "自分の出した信号を読めると、止まらなくなる");
            return be.state().get(lit) ? 15 : 0;
        }));
        FakeBlock placed = game.place(block, POS);
        assertEquals(0, placed.core.redstoneOutput(Direction.UP));
        at(POS).setState(lit, true);
        assertEquals(15, placed.core.redstoneOutput(Direction.UP));
        assertEquals(1, placed.redstoneChanges);
    }

    /** 互いに受けた強さをそのまま返す 2 つを並べても、1 tick に 1 回ずつしか動かず、同じ tick の中で呼び合わない。 */
    @Test
    void signalsDoNotLoopInsideATick() {
        register(BlockDef.create(BlockMaterial.METAL), BlockEntityDef.create().data(POWER).redstoneOutput((be, side) -> be.get(POWER))
                .onNeighborChanged(be -> {
                    calls.add(be.position().toString());
                    be.set(POWER, Math.max(0, be.world().redstonePower(be.position()) - 1));
                }));
        game.place(block, POS);
        game.place(block, POS.offset(Direction.EAST));
        at(POS).set(POWER, 15);
        for (int i = 0; i < 40; i++) {
            calls.clear();
            tick();
            assertTrue(calls.size() <= 2, calls.toString());
        }
        assertEquals(List.of(), calls, "弱まって止まる");
        assertEquals(0, at(POS).get(POWER));
    }

    @Test
    void rejectsLevelsOutOfRange() {
        register(BlockDef.create(BlockMaterial.METAL), BlockEntityDef.create().data(OTHER).redstoneOutput((be, side) -> be.get(OTHER)));
        game.place(block, POS);
        assertThrows(IllegalStateException.class, () -> at(POS).set(OTHER, 16));
        assertThrows(IllegalStateException.class, () -> at(POS).set(OTHER, -1));
    }

    // ---- クライアントに届く値

    @Test
    void sendsOnlySyncedValues() {
        DataField<Integer> shown = DataField.of("shown", DataType.INT, 1).synced().validIf(n -> n >= 0 && n < 100);
        DataField<String> label = DataField.of("label", DataType.STRING, "-").validIf(text -> !text.isEmpty()).synced();
        register(BlockDef.create(BlockMaterial.METAL), BlockEntityDef.create().data(shown, label, OTHER));
        FakeBlock placed = game.place(block, POS);
        at(POS).set(OTHER, 5);
        assertEquals(0, placed.sends);
        at(POS).set(shown, 42);
        at(POS).set(shown, 42);
        assertEquals(1, placed.sends, "同じ値なら送らない");
        at(POS).set(label, "日本語");
        Save packet = new Save();
        placed.core.saveSynced(packet.writer());
        assertEquals(Map.of("shown", 42L, "label", "日本語"), packet.values);

        // 届いた側
        FakeBlock client = game.place(block, POS.offset(Direction.UP));
        at(client.position()).set(OTHER, 9);
        client.core.loadSynced(packet.with("other", 1000L).with("unknown", 1L));
        assertEquals(42, at(client.position()).get(shown));
        assertEquals("日本語", at(client.position()).get(label));
        assertEquals(9, at(client.position()).get(OTHER), "印の無い値は、届いても読まない");
        assertEquals(List.of(), game.warnings);
        assertEquals(0, client.sends, "届いた値を送り返さない");

        for (Save broken : List.of(new Save().with("shown", 100L).with("label", ""), new Save().with("shown", "42").with("label", 1L),
                new Save().with("shown", 1L << 40).with("label", "a".repeat(32768)))) {
            client.core.loadSynced(broken);
            assertEquals(1, at(client.position()).get(shown));
            assertEquals("-", at(client.position()).get(label));
        }
        assertEquals(1, game.warnings.size(), game.warnings.toString());
        assertTrue(game.warnings.get(0).startsWith("[CF2301]"), game.warnings.toString());
    }

    @Test
    void blocksWithoutSyncedValuesSendNothing() {
        register(BlockDef.create(BlockMaterial.METAL), emitter());
        Save packet = new Save();
        game.place(block, POS).core.saveSynced(packet.writer());
        assertEquals(Map.of(), packet.values);
    }

    // ---- 置いたプレイヤー

    @Test
    void passesThePlacerBeforeLoad() {
        DataField<String> owner = DataField.of("owner", DataType.STRING, "");
        register(BlockDef.create(BlockMaterial.METAL), BlockEntityDef.create().data(owner)
                .onPlaced((be, placer) -> be.set(owner, placer.name()))
                .onLoad(be -> calls.add("load " + be.get(owner))));
        FakeBlock placed = game.place(block, POS);
        placed.core.placed(new Player(game.world, POS.center()));
        placed.core.serverTick();
        FakeBlock dispensed = game.place(block, POS.offset(Direction.UP));
        dispensed.core.serverTick();
        assertEquals(List.of("load player", "load "), calls);
        placed.core.removed();
        placed.core.placed(new Player(game.world, POS.center()));
        assertEquals(List.of("load player", "load "), calls, "壊れたあとは呼ばない");
    }

    // ---- 形

    @Test
    void shapesFollowTheState() {
        BlockShape shape = BlockShape.box(5, 5, 5, 11, 11, 11).and(SIDES.get(Direction.NORTH), 5, 5, 0, 11, 11, 5).and(SIDES.get(Direction.UP), 5, 11, 5, 11, 16, 11);
        BlockDef def = conduit().shape(shape);
        CrossBlockState state = SimpleBlockState.initial(Id.of("examplemod", "conduit"), def.properties());
        assertEquals(List.of(new BlockShape.Box(5, 5, 5, 11, 11, 11)), shape.boxes(state));
        assertEquals(2, shape.boxes(state.with(SIDES.get(Direction.NORTH), true)).size());
        assertEquals(new BlockShape.Box(5, 11, 5, 11, 16, 11), shape.boxes(state.with(SIDES.get(Direction.UP), true)).get(1));
        assertEquals(Optional.of(shape), def.copy().shape());
        for (int[] bad : new int[][] {{-1, 0, 0, 1, 1, 1}, {0, 0, 0, 1, 17, 1}, {0, 0, 5, 1, 1, 5}, {2, 0, 0, 1, 1, 1}}) {
            assertThrows(IllegalArgumentException.class, () -> BlockShape.box(bad[0], bad[1], bad[2], bad[3], bad[4], bad[5]));
        }
        init(ctx -> {
            Registrar registrar = ctx.module(Registrar.class);
            ctx.module(BlockEntities.class).attach(registrar.block("conduit", def), BlockEntityDef.create());
            BlockDef other = BlockDef.create(BlockMaterial.METAL).shape(shape);
            CrossForgeException e = assertThrows(CrossForgeException.class, () -> registrar.block("other", other), "定義に無い項目で決まる形");
            assertEquals("CF2106", e.code());
        });
    }

    // ---- バニラのブロック

    @Test
    void vanillaBlocksAreComparedWithTheirVariant() {
        init(ctx -> {
            Registrar registrar = ctx.module(Registrar.class);
            CrossBlock bricks = registrar.vanillaBlock("cf:stone_bricks").get();
            assertEquals(Id.of("minecraft", "stone_bricks"), bricks.id());
            assertTrue(bricks.matches(bricks.defaultState()));
            assertFalse(bricks.matches(registrar.vanillaBlock("cf:nether_bricks").get().defaultState()));
            assertTrue(registrar.vanillaBlock("cf:oak_log").get().matches(SimpleBlockState.foreign(Id.of("minecraft", "oak_log"), Map.of("axis", "x"))));
            for (String unknown : new String[] {"cf:water", "minecraft:stone_bricks", "cf:stone_brick", null}) {
                assertEquals("CF2107", assertThrows(CrossForgeException.class, () -> registrar.vanillaBlock(unknown)).code());
            }
            Handle<CrossBlock> own = registrar.block("own", BlockDef.create(BlockMaterial.METAL).property(SIDES.get(Direction.UP)));
            assertTrue(own.get().matches(own.get().defaultState().with(SIDES.get(Direction.UP), true)));
        });
        // 1.12.2 は、登録名が同じ
        CrossBlock old = new BlockTable(Target.of("forge", "1.12.2")).resolve("cf:stone_bricks");
        assertEquals(Id.of("minecraft", "stonebrick"), old.id());
        assertTrue(old.matches(SimpleBlockState.foreign(old.id(), Map.of("variant", "stonebrick"))));
        assertFalse(old.matches(SimpleBlockState.foreign(old.id(), Map.of("variant", "mossy_stonebrick"))));
    }
}
