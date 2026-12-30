package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CacheKey;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ブロックの状態と、ブロックエンティティの寿命と保存。 */
class BlockEntityTest {
    private static final BlockPosition POS = BlockPosition.of(1, 2, 3);
    private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
    private static final BlockProperty<Boolean> ACTIVE = BlockProperty.bool("active");
    private static final DataField<Integer> NUMBER = DataField.of("number", DataType.INT, 5).validIf(n -> n >= 0);
    private static final DataField<Long> BIG = DataField.of("big", DataType.LONG, 0L);
    private static final DataField<String> TEXT = DataField.of("text", DataType.STRING, "none");
    private static final DataField<Boolean> FLAG = DataField.of("flag", DataType.BOOL, false);
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 3).limit(1, 10);

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private final List<String> calls = new ArrayList<>();
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;

    private void init(Consumer<ModContext> mod) {
        runtime.initialize("examplemod", "2.0", mod::accept);
    }

    private void register(BlockEntityDef def) {
        init(ctx -> {
            block = ctx.module(Registrar.class).block("machine", BlockDef.create(BlockMaterial.METAL).facing(FACING, Placement.TOWARD_PLAYER).property(ACTIVE));
            type = ctx.module(BlockEntities.class).attach(block, def);
        });
    }

    private BlockEntityDef full() {
        return BlockEntityDef.create().data(NUMBER, BIG, TEXT, FLAG).items(SLOTS);
    }

    private CrossBlockEntity at(BlockPosition pos) {
        return type.get().at(game.world, pos).get();
    }

    private static String contents(ItemStorage items) {
        StringBuilder text = new StringBuilder();
        for (int slot = 0; slot < items.size(); slot++) {
            text.append(slot == 0 ? "" : ", ").append(items.get(slot));
        }
        return text.toString();
    }

    private static String code(Runnable action) {
        return assertThrows(CrossForgeException.class, action::run).code();
    }

    // ---- 状態

    @Test
    void statesAreCheckedValues() {
        CrossBlockState state = SimpleBlockState.initial(Id.of("examplemod", "machine"), List.of(FACING, ACTIVE));
        assertEquals(Direction.NORTH, state.get(FACING));
        assertEquals(false, state.get(ACTIVE));
        CrossBlockState east = state.with(FACING, Direction.EAST);
        assertEquals(Direction.NORTH, state.get(FACING), "元の状態は変わらない");
        assertEquals(Optional.of("east"), east.value("facing"));
        assertEquals(Optional.of("false"), east.value("active"));
        assertEquals(Optional.empty(), east.value("other"));
        assertEquals(state, east.with(FACING, Direction.NORTH));
        assertEquals(state.hashCode(), east.with(FACING, Direction.NORTH).hashCode());

        assertThrows(IllegalArgumentException.class, () -> state.with(FACING, Direction.UP));
        assertThrows(IllegalArgumentException.class, () -> state.with(FACING, null));
        assertThrows(IllegalArgumentException.class, () -> state.with(BlockProperty.bool("active"), true), "名前が同じだけの、別のブロックの項目");
        assertThrows(IllegalArgumentException.class, () -> state.get(BlockProperty.bool("other")));

        CrossBlockState lever = SimpleBlockState.foreign(Id.of("minecraft", "lever"), Map.of("powered", "true"));
        assertEquals(Optional.of("true"), lever.value("powered"));
        assertThrows(IllegalArgumentException.class, () -> lever.get(ACTIVE));
    }

    @Test
    void blocksWithManyStatesNeedABlockEntity() {
        BlockDef sixteen = BlockDef.create(BlockMaterial.METAL).property(BlockProperty.integer("level", 0, 15));
        BlockDef many = sixteen.copy().property(ACTIVE);
        init(ctx -> ctx.module(Registrar.class).block("sixteen", sixteen));
        CrossForgeException e = assertThrows(CrossForgeException.class,
                () -> runtime.initialize("bad", "2.0", ctx -> ctx.module(Registrar.class).block("many", many)));
        assertEquals("CF2105", e.code());
        assertTrue(e.getMessage().contains("bad:many") && e.getMessage().contains("32"), e.getMessage());
        runtime.initialize("good", "2.0", ctx -> ctx.module(BlockEntities.class)
                .attach(ctx.module(Registrar.class).block("many", many), BlockEntityDef.create()));

        BlockDef huge = BlockDef.create(BlockMaterial.METAL).property(BlockProperty.integer("a", 0, 1023));
        runtime.initialize("huge", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            ctx.module(BlockEntities.class).attach(r.block("a", huge), BlockEntityDef.create());
            assertEquals("CF2106", code(() -> r.block("b", huge.copy().property(ACTIVE))));
        });
    }

    // ---- 登録

    @Test
    void rejectsBadDefinitions() {
        init(ctx -> {
            Registrar r = ctx.module(Registrar.class);
            BlockEntities entities = ctx.module(BlockEntities.class);
            block = r.block("machine", BlockDef.create(BlockMaterial.METAL));
            entities.attach(block, BlockEntityDef.create());
            assertEquals("CF2102", code(() -> entities.attach(block, BlockEntityDef.create())));
            assertEquals("CF2106", code(() -> entities.attach(new DeferredHandle<>(Id.of("examplemod", "missing")), BlockEntityDef.create())));
            assertEquals("CF2106", code(() -> entities.attach(new DeferredHandle<>(Id.of("minecraft", "chest")), BlockEntityDef.create())));
            assertEquals("CF2106", code(() -> entities.attach(r.block("a", BlockDef.create(BlockMaterial.METAL)),
                    BlockEntityDef.create().data(NUMBER, DataField.of("number", DataType.BOOL, true)))));
            assertEquals("CF2106", code(() -> entities.attach(r.block("b", BlockDef.create(BlockMaterial.METAL)),
                    BlockEntityDef.create().items(SLOTS).items(SlotsDef.create("slots", 1)))));
        });
    }

    @Test
    void backendsWithoutBlockEntitiesRefuseTheModules() {
        CrossForgeBackend old = new CrossForgeRuntimeTest.FakeBackend(CrossForgeBackend.SPI_LEVEL);
        new CrossForgeRuntime(old, false).initialize("examplemod", "2.0", ctx -> {
            assertEquals("CF2004", code(() -> ctx.module(BlockEntities.class)));
            assertEquals("CF2004", code(() -> ctx.module(Screens.class)));
        });
    }

    // ---- 呼ばれる時期

    @Test
    void callsHandlersInOrder() {
        CacheKey<List<String>> notes = CacheKey.of(ArrayList::new);
        register(BlockEntityDef.create().data(NUMBER)
                .onLoad(be -> {
                    be.cache(notes).add("kept");
                    calls.add("load " + be.position());
                })
                .onNeighborChanged(be -> calls.add("neighbor"))
                .onServerTick(be -> calls.add("tick"))
                .onUnload(be -> {
                    calls.add("unload " + be.get(NUMBER) + be.cache(notes) + be.position());
                    assertThrows(IllegalStateException.class, be::world);
                    assertThrows(IllegalStateException.class, be::state);
                    assertThrows(IllegalStateException.class, () -> be.set(NUMBER, 1));
                    assertThrows(IllegalStateException.class, () -> be.setState(ACTIVE, true));
                    assertThrows(IllegalStateException.class, () -> be.items(SLOTS));
                    assertThrows(IllegalStateException.class, () -> be.itemPort(Direction.UP));
                    assertThrows(IllegalStateException.class, () -> be.energyPort(Direction.UP));
                }));
        assertTrue(game.factories.get(block.id()).ticks());
        FakeBlock placed = game.place(block, POS);
        assertEquals(List.of(), calls, "置いた時点では呼ばない");
        placed.core.serverTick();
        placed.core.neighborChanged();
        placed.core.neighborChanged();
        assertEquals(List.of("load (1, 2, 3)", "tick"), calls, "隣の通知の中では呼ばない");
        placed.core.serverTick();
        placed.core.serverTick();
        assertEquals(List.of("load (1, 2, 3)", "tick", "neighbor", "tick", "tick"), calls);

        calls.clear();
        placed.core.unloaded();
        placed.core.unloaded();
        placed.core.removed();
        placed.core.neighborChanged();
        placed.core.serverTick();
        assertEquals(List.of("unload 5[kept](1, 2, 3)"), calls, "1 回だけ呼び、そのあとは何も呼ばない");
        assertEquals(Optional.empty(), type.get().at(game.world, POS));
    }

    @Test
    void unloadIsNotCalledBeforeLoad() {
        register(BlockEntityDef.create().onLoad(be -> calls.add("load")).onUnload(be -> calls.add("unload")));
        assertFalse(game.factories.get(block.id()).ticks(), "最初の tick だけでよい");
        game.place(block, POS).core.unloaded();
        assertEquals(List.of(), calls);
    }

    @Test
    void stopsWhenAHandlerRemovesItsOwnBlock() {
        CrossBlockState air = SimpleBlockState.foreign(FakeGame.AIR, Map.of());
        register(BlockEntityDef.create().items(SLOTS)
                .onLoad(be -> {
                    ItemStorage items = be.items(SLOTS);
                    items.set(0, stack("iron", 7));
                    be.world().setBlockState(be.position(), air);
                    assertEquals(0, items.insert(0, stack("iron", 1)), "壊れたあとに入れると消えてしまう");
                    assertEquals(0, items.extract(0, 1));
                    assertThrows(IllegalStateException.class, () -> items.set(0, stack("iron", 1)));
                    be.setState(ACTIVE, true);
                })
                .onServerTick(be -> calls.add("tick")));
        FakeBlock placed = game.place(block, POS);
        placed.core.serverTick();
        assertEquals(List.of(), calls);
        assertEquals(false, placed.state.get(ACTIVE), "壊れたブロックを置き直さない");
        assertEquals("[7 iron]", placed.drops.toString());
    }

    @Test
    void passesExceptionsToTheGame() {
        register(BlockEntityDef.create().onServerTick(be -> {
            throw new UnsupportedOperationException("mod");
        }));
        assertThrows(UnsupportedOperationException.class, game.place(block, POS).core::serverTick);
    }

    @Test
    void reportsBlockEntitiesUsedAfterTheHandler() {
        game.development = true;
        CrossForgeRuntime checked = new CrossForgeRuntime(game, false);
        List<Object> kept = new ArrayList<>();
        checked.initialize("examplemod", "2.0", ctx -> {
            block = ctx.module(Registrar.class).block("machine", BlockDef.create(BlockMaterial.METAL));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().data(NUMBER).items(SLOTS).onServerTick(be -> {
                // 窓口を渡しても、backend には元のものが届く
                CrossBlockEntity self = type.get().at(be.world(), be.position()).get();
                kept.addAll(List.of(be, be.world(), be.items(SLOTS), self));
                self.items(SLOTS).set(0, stack("iron", 2));
                assertEquals(2, be.items(SLOTS).extract(0, 5));
            }));
        });
        game.place(block, POS).core.serverTick();
        assertEquals(List.of(), game.warnings);
        ((CrossBlockEntity) kept.get(0)).position();
        ((CrossWorld) kept.get(1)).isClient();
        ((ItemStorage) kept.get(2)).size();
        ((CrossBlockEntity) kept.get(3)).position();
        assertEquals(4, game.warnings.size(), game.warnings.toString());
        assertTrue(game.warnings.stream().allMatch(warning -> warning.startsWith("[CF2203]")), game.warnings.toString());
    }

    // ---- 値

    @Test
    void keepsDataAndMarksChanges() {
        register(full());
        FakeBlock placed = game.place(block, POS);
        CrossBlockEntity be = at(POS);
        be.set(NUMBER, 5);
        assertEquals(0, placed.changes, "同じ値なら、保存の対象にしない");
        be.set(NUMBER, 6);
        assertEquals(1, placed.changes);
        assertEquals("CF2204", code(() -> be.get(DataField.of("number", DataType.INT, 5))));
        assertEquals("CF2204", code(() -> be.set(DataField.of("other", DataType.INT, 5), 1)));
        assertEquals("CF2204", code(() -> be.items(SlotsDef.create("slots", 3))));
        assertThrows(IllegalArgumentException.class, () -> be.set(TEXT, "a".repeat(32768)));
        assertThrows(NullPointerException.class, () -> be.set(TEXT, null));

        be.setState(ACTIVE, true);
        assertEquals(true, be.state().get(ACTIVE));
        assertEquals(6, be.get(NUMBER), "状態を変えても中身は残る");
        assertEquals(List.of(), placed.drops);
    }

    @Test
    void cachesBelongToOneBlockEntity() {
        register(BlockEntityDef.create());
        CacheKey<List<String>> key = CacheKey.of(ArrayList::new);
        BlockPosition other = POS.offset(Direction.EAST);
        game.place(block, POS);
        game.place(block, other);
        at(POS).cache(key).add("x");
        assertSame(at(POS).cache(key), at(POS).cache(key));
        assertEquals(List.of(), at(other).cache(key));
        game.blocks.get(POS).reload();
        assertEquals(List.of(), at(POS).cache(key), "保存しない");
    }

    @Test
    void findsOnlyItsOwnType() {
        register(full());
        runtime.initialize("othermod", "2.0", ctx -> {
            Handle<CrossBlock> other = ctx.module(Registrar.class).block("other", BlockDef.create(BlockMaterial.METAL));
            ctx.module(BlockEntities.class).attach(other, BlockEntityDef.create());
            game.place(other, POS);
        });
        assertEquals(Optional.empty(), type.get().at(game.world, POS));
        assertEquals(Optional.empty(), type.get().at(game.world, POS.offset(Direction.UP)));
    }

    // ---- 保存

    @Test
    void savesAndLoads() {
        register(full());
        FakeBlock placed = game.place(block, POS);
        CrossBlockEntity be = at(POS);
        be.set(NUMBER, 12);
        be.set(BIG, Long.MAX_VALUE);
        be.set(TEXT, "日本語");
        be.set(FLAG, true);
        be.items(SLOTS).set(0, stack("iron", 64));
        be.items(SLOTS).set(2, stack("tool", 1, "+sharp"));
        Save save = new Save();
        placed.core.save(save.writer());
        // 保存の形は、公開したあとは変えられない（設計書 26 章）
        assertEquals(1L, save.values.get("version"));
        assertEquals(Map.of("number", 12L, "big", Long.MAX_VALUE, "text", "日本語", "flag", 1L), ((Save) save.values.get("data")).values);
        assertEquals("{slots={0=64 iron, 2=1 tool+sharp}}", save.values.get("items").toString());

        placed.reload();
        CrossBlockEntity loaded = at(POS);
        assertEquals(12, loaded.get(NUMBER));
        assertEquals(Long.MAX_VALUE, loaded.get(BIG));
        assertEquals("日本語", loaded.get(TEXT));
        assertEquals(true, loaded.get(FLAG));
        assertEquals("64 iron, -, 1 tool+sharp", contents(loaded.items(SLOTS)));
        assertEquals(List.of(), game.warnings);
    }

    /** 読み込んだブロックエンティティ。 */
    private FakeBlock load(Save save) {
        FakeBlock placed = game.place(block, POS);
        placed.core.load(save);
        return placed;
    }

    private void assertOneProblem(String text) {
        assertEquals(1, game.warnings.size(), game.warnings.toString());
        assertTrue(game.warnings.get(0).startsWith("[CF2402] examplemod:machine (1, 2, 3)") && game.warnings.get(0).contains(text), game.warnings.toString());
        game.warnings.clear();
    }

    @Test
    void emptySaveMeansDefaults() {
        register(full());
        load(new Save());
        assertEquals(5, at(POS).get(NUMBER));
        assertEquals("-, -, -", contents(at(POS).items(SLOTS)));
        assertEquals(List.of(), game.warnings);
    }

    @Test
    void brokenDataBecomesTheDefault() {
        register(full());
        for (Object broken : new Object[] {-1L, 1L << 40, "7", new Save()}) {
            load(new Save().with("data", new Save().with("number", broken).with("text", "ok")));
            assertEquals(5, at(POS).get(NUMBER), broken.toString());
            assertEquals("ok", at(POS).get(TEXT), "ほかの値は残る");
        }
        // 同じ内容の警告は 1 回だけ出る
        assertOneProblem("number");
        load(new Save().with("data", new Save().with("flag", 2L)));
        assertEquals(false, at(POS).get(FLAG));
        assertOneProblem("flag");
        load(new Save().with("data", new Save().with("text", 1L)));
        assertEquals("none", at(POS).get(TEXT));
        assertOneProblem("text");
        // 違う型の data と items は、無いのと同じ
        load(new Save().with("data", 1L).with("items", "x"));
        assertEquals(5, at(POS).get(NUMBER));
    }

    @Test
    void itemsThatDoNotFitAreDroppedOnTheNextTick() {
        register(full());
        Save slots = new Save().with("0", stack("iron", 150)).with("1", stack("gold", 64)).with("2", stack("pearl", 3))
                .with("3", stack("coal", 5)).with("-1", stack("coal", 6)).with("02", stack("coal", 7)).with("x", stack("coal", 8)).with("4", "broken");
        FakeBlock placed = load(new Save().with("items", new Save().with("slots", slots).with("old", new Save().with("0", stack("tool", 2)))));
        assertEquals("64 iron, 10 gold, 3 pearl", contents(at(POS).items(SLOTS)));
        assertOneProblem("枠 4 のアイテムを読めません");
        assertEquals(List.of(), placed.drops, "読み込みの途中では落とさない");

        // 落とす前に保存されても、消えも増えもしない
        placed = placed.reload();
        assertEquals("64 iron, 10 gold, 3 pearl", contents(at(POS).items(SLOTS)));
        placed.core.serverTick();
        assertEquals("[64 iron, 22 iron, 54 gold, 5 coal, 6 coal, 7 coal, 8 coal, 1 tool, 1 tool]", placed.drops.toString());
        placed.core.serverTick();
        assertEquals(9, placed.drops.size());
        assertEquals(List.of(), game.warnings);

        // 落とす前に壊れたら、中身と一緒に落とす
        placed = load(new Save().with("items", new Save().with("slots", new Save().with("0", stack("iron", 65)))));
        assertEquals("[1 iron, 64 iron]", placed.core.removed().toString());
    }

    @Test
    void unknownVersionsAreKeptAsTheyAre() {
        register(full().onLoad(be -> calls.add("load")).onServerTick(be -> calls.add("tick")));
        for (Object version : new Object[] {2L, "1", 0L}) {
            Save save = new Save().with("version", version).with("items", new Save().with("future", 1L)).with("new", "x");
            FakeBlock placed = load(save);
            placed.core.serverTick();
            assertEquals(Optional.empty(), type.get().at(game.world, POS), "使わせると、変更が保存されずに消える");
            assertEquals(Optional.empty(), placed.core.itemPort(Direction.UP));
            assertEquals(Optional.empty(), placed.core.itemPort(null));
            Save saved = new Save();
            placed.core.save(saved.writer());
            assertEquals(save.values, saved.values);
            assertEquals(List.of(), placed.core.removed());
        }
        assertOneProblem("知らない版");
        assertEquals(List.of(), calls);
    }

    @Test
    void removedReturnsTheContentsOnce() {
        register(full());
        FakeBlock placed = game.place(block, POS);
        at(POS).items(SLOTS).set(0, stack("iron", 3));
        at(POS).items(SLOTS).set(2, stack("gold", 4));
        placed.core.unloaded();
        Save save = new Save();
        placed.core.save(save.writer());
        assertEquals("{slots={0=3 iron, 2=4 gold}}", save.values.get("items").toString(), "外れたあとに保存する版もある");
        assertEquals("[3 iron, 4 gold]", placed.core.removed().toString());
        assertEquals(List.of(), placed.core.removed());
    }

    // ---- 別のブロックに替える

    private static final SlotsDef FEWER = SlotsDef.create("slots", 2);
    private static final SlotsDef LOWER = SlotsDef.create("slots", 4).limit(0, 2);
    private static final SlotsDef MORE = SlotsDef.create("slots", 4);
    private static final DataField<Integer> SMALL_NUMBER = DataField.of("number", DataType.INT, 1).validIf(n -> n < 10);
    private static final DataField<Long> OTHER_TEXT = DataField.of("text", DataType.LONG, 7L);
    private static final EnergyDef ENERGY = EnergyDef.create("energy", 100);

    private FakeBlock replaceable(BlockEntityDef next) {
        init(ctx -> {
            Registrar registrar = ctx.module(Registrar.class);
            block = registrar.block("small", BlockDef.create(BlockMaterial.METAL).facing(FACING, Placement.TOWARD_PLAYER));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().data(NUMBER, TEXT, FLAG).items(SLOTS).energy(ENERGY));
            large = registrar.block("large", BlockDef.create(BlockMaterial.METAL).facing(FACING, Placement.TOWARD_PLAYER));
            largeType = ctx.module(BlockEntities.class).attach(large, next);
        });
        FakeBlock placed = game.place(block, POS);
        at(POS).items(SLOTS).set(0, stack("iron", 3, "#1"));
        at(POS).items(SLOTS).set(2, stack("gold", 4));
        at(POS).set(NUMBER, 8);
        at(POS).set(TEXT, "kept");
        at(POS).energy(ENERGY).add(30);
        return placed;
    }

    private Handle<CrossBlock> large;
    private Handle<CrossBlockEntityType> largeType;

    @Test
    void replacingKeepsTheContents() {
        FakeBlock old = replaceable(BlockEntityDef.create().data(SMALL_NUMBER, OTHER_TEXT, BIG).items(MORE).energy(ENERGY));
        CrossBlockEntity before = at(POS);
        assertTrue(before.replaceBlock(large.get().defaultState().with(FACING, Direction.EAST)));

        CrossBlockEntity after = largeType.get().at(game.world, POS).get();
        assertEquals(Direction.EAST, after.state().get(FACING));
        assertEquals("3 iron#1, -, 4 gold, -", contents(after.items(MORE)));
        assertEquals(8, after.get(SMALL_NUMBER));
        assertEquals(7L, after.get(OTHER_TEXT), "名前が同じでも、型が違う");
        assertEquals(30, after.energy(ENERGY).stored());
        assertTrue(game.blocks.get(POS).changes > 0, "保存の対象になる");
        assertEquals(List.of(), old.drops);
        assertEquals(List.of(), old.core.removed());
        assertFalse(before.replaceBlock(large.get().defaultState()), "もう無いブロック");
        assertEquals("[3 iron#1, 4 gold]", game.blocks.get(POS).core.removed().toString());
    }

    @Test
    void replacingWithTheSameBlockOnlyChangesTheState() {
        replaceable(BlockEntityDef.create());
        assertTrue(at(POS).replaceBlock(block.get().defaultState().with(FACING, Direction.WEST)));
        assertEquals(Direction.WEST, at(POS).state().get(FACING));
        assertEquals("3 iron#1, -, 4 gold", contents(at(POS).items(SLOTS)));
    }

    @Test
    void refusesToReplaceWhenSomethingWouldBeLost() {
        for (BlockEntityDef next : List.of(
                BlockEntityDef.create().energy(ENERGY),
                BlockEntityDef.create().items(FEWER).energy(ENERGY),
                BlockEntityDef.create().items(LOWER).energy(ENERGY),
                BlockEntityDef.create().items(MORE),
                BlockEntityDef.create().items(MORE).energy(EnergyDef.create("energy", 29)))) {
            BlockEntityTest fresh = new BlockEntityTest();
            FakeBlock placed = fresh.replaceable(next);
            assertFalse(fresh.at(POS).replaceBlock(fresh.large.get().defaultState()));
            fresh.assertUntouched(placed);
        }
        FakeBlock placed = replaceable(BlockEntityDef.create().items(MORE).energy(ENERGY));
        assertFalse(at(POS).replaceBlock(SimpleBlockState.foreign(Id.of("minecraft", "stone"), Map.of())), "この MOD のブロックではない");
        assertUntouched(placed);
        game.world.client = true;
        assertFalse(at(POS).replaceBlock(large.get().defaultState()), "クライアント側");
        game.world.client = false;
        game.refusesBlocks = true;
        assertFalse(at(POS).replaceBlock(large.get().defaultState()), "ゲームが断った");
        assertUntouched(placed);
        assertEquals("[3 iron#1, 4 gold]", placed.core.removed().toString(), "断られたあとに壊すと、ふだんどおり落ちる");
    }

    private void assertUntouched(FakeBlock placed) {
        assertEquals(placed, game.blocks.get(POS));
        assertEquals("3 iron#1, -, 4 gold", contents(at(POS).items(SLOTS)));
        assertEquals(30, at(POS).energy(ENERGY).stored());
        assertEquals(List.of(), placed.drops);
    }

    @Test
    void replacingLosesNothingWhenOtherModsStepIn() {
        FakeBlock old = replaceable(BlockEntityDef.create().items(MORE).energy(ENERGY));
        game.afterReplacing = () -> largeType.get().at(game.world, POS).get().items(MORE).set(0, stack("early", 1));
        assertTrue(at(POS).replaceBlock(large.get().defaultState()));
        assertEquals("[1 early, 3 iron#1, 4 gold]", game.blocks.get(POS).core.removed().toString());
        assertEquals(List.of(), old.drops);

        BlockEntityTest fresh = new BlockEntityTest();
        FakeBlock lost = fresh.replaceable(BlockEntityDef.create().items(MORE).energy(ENERGY));
        fresh.game.afterReplacing = () -> fresh.game.blocks.remove(POS);
        assertTrue(fresh.at(POS).replaceBlock(fresh.large.get().defaultState()));
        assertEquals("[3 iron#1, 4 gold]", lost.drops.toString(), "渡す先が無ければ落とす");
    }
}
