package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import org.junit.jupiter.api.Test;

import java.util.List;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static net.reiga7953.crossforge2.runtime.FluidTank.LAVA;
import static net.reiga7953.crossforge2.runtime.FluidTank.WATER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 壊して落ちるアイテムに写し、置いたときに戻す。印の無いものは写さず、同じものを 2 か所に残さないこと。 */
class KeptOnItemTest {
    private static final DataField<Integer> LEVEL = DataField.of("level", DataType.INT, 1).keptOnItem().validIf(value -> value <= 4);
    private static final DataField<String> OWNER = DataField.of("owner", DataType.STRING, "").keptOnItem();
    private static final DataField<Integer> PROGRESS = DataField.of("progress", DataType.INT, 0);
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 2);
    private static final EnergyDef ENERGY = EnergyDef.create("energy", 1000).keptOnItem().maxInsert(10);
    private static final TankDef TANK = TankDef.create("tank", 4000).keptOnItem().output();
    private static final TankDef COOLANT = TankDef.create("coolant", 4000);

    private final FakeGame game = new FakeGame();
    private Handle<CrossBlock> block;
    private Handle<CrossBlock> large;
    private Handle<CrossBlockEntityType> type;
    private Handle<CrossBlockEntityType> largeType;

    private CrossBlockEntity place(int x) {
        if (block == null) {
            new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
                BlockEntityDef def = BlockEntityDef.create().data(LEVEL, OWNER, PROGRESS).items(SLOTS).energy(ENERGY).tank(TANK).tank(COOLANT);
                block = ctx.module(Registrar.class).block("machine", BlockDef.create(BlockMaterial.METAL));
                type = ctx.module(BlockEntities.class).attach(block, def);
                large = ctx.module(Registrar.class).block("large", BlockDef.create(BlockMaterial.METAL));
                largeType = ctx.module(BlockEntities.class).attach(large, def.copy());
            });
        }
        BlockPosition pos = BlockPosition.of(x, 0, 0);
        game.place(block, pos);
        return type.get().at(game.world, pos).get();
    }

    private FakeBlock at(int x) {
        return game.blocks.get(BlockPosition.of(x, 0, 0));
    }

    private static String describe(CrossBlockEntity be) {
        return be.get(LEVEL) + " '" + be.get(OWNER) + "' " + be.get(PROGRESS) + " " + be.energy(ENERGY).stored() + " " + be.tank(TANK).amount() + " " + be.tank(COOLANT).amount()
                + " " + be.items(SLOTS).get(0);
    }

    private CrossBlockEntity used() {
        CrossBlockEntity be = place(0);
        be.set(LEVEL, 3);
        be.set(PROGRESS, 7);
        be.energy(ENERGY).add(600);
        be.tank(TANK).fill(LAVA, 2500);
        be.tank(COOLANT).fill(WATER, 100);
        be.items(SLOTS).set(0, stack("iron", 5));
        return be;
    }

    @Test
    void keepsOnlyWhatIsMarked() {
        used();
        assertEquals("[5 iron]", at(0).core.removed().toString(), "枠の中身は落ちる");
        assertTrue(at(0).core.hasKept(), "落ちるものを決めるのは、壊れたあと");
        Save kept = at(0).kept();
        assertEquals("{version=1, data={level=3}, energy={energy=600}, fluids={tank={id=minecraft:lava, amount=2500}}}", kept.toString(),
                "保存の形は、公開したあとは変えられない（設計書 26 章）");
        CrossBlockEntity placed = place(1);
        at(1).core.loadKept(kept);
        assertEquals("3 '' 0 600 2500 0 -", describe(placed));
        assertTrue(at(1).changes > 0, "保存の対象になる");
        assertEquals(kept.toString(), at(1).kept().toString(), "もう 1 度壊しても同じ");
    }

    @Test
    void newBlocksKeepNothing() {
        CrossBlockEntity be = place(0);
        assertFalse(at(0).core.hasKept());
        be.set(PROGRESS, 5);
        be.items(SLOTS).set(0, stack("iron", 5));
        be.tank(COOLANT).fill(WATER, 100);
        be.set(LEVEL, 2);
        be.set(LEVEL, 1);
        be.energy(ENERGY).add(5);
        be.energy(ENERGY).consume(5);
        assertNull(at(0).kept(), "新品と重なるように、初めの値なら何も書かない");
    }

    @Test
    void readsOnlyMarkedAndValidValues() {
        CrossBlockEntity be = place(0);
        be.items(SLOTS).set(1, stack("early", 1));
        at(0).core.loadKept(new Save().with("version", 1L)
                .with("data", new Save().with("level", 5L).with("progress", 99L).with("owner", "a"))
                .with("items", new Save().with("slots", new Save().with("0", stack("diamond", 64))))
                .with("energy", new Save().with("energy", 5000L))
                .with("fluids", new Save().with("tank", new Save().with("id", "minecraft:water").with("amount", 9999L))
                        .with("coolant", new Save().with("id", "minecraft:water").with("amount", 5L))));
        assertEquals("1 'a' 0 1000 4000 0 -", describe(be));
        assertEquals("1 early", be.items(SLOTS).get(1).toString(), "置いた直後に入ったものを消さない");
        assertTrue(game.warnings.get(0).startsWith("[CF2402]"), game.warnings.toString());

        CrossBlockEntity empty = place(1);
        at(1).core.loadKept(new Save());
        assertEquals("1 '' 0 0 0 0 -", describe(empty));
    }

    @Test
    void contentsFromNewerVersionsSurvive() {
        place(0);
        Save newer = new Save().with("version", 2L).with("secret", 5L);
        at(0).core.loadKept(newer);
        assertEquals(newer.toString(), at(0).reload().kept().toString());
    }

    @Test
    void replacingMovesEverythingAndLeavesNothingBehind() {
        CrossBlockEntity be = used();
        be.tank(TANK).drain(1);
        assertTrue(be.replaceBlock(large.get().defaultState()));
        assertEquals("3 '' 7 600 2499 100 5 iron", describe(largeType.get().at(game.world, BlockPosition.of(0, 0, 0)).get()));
    }

    @Test
    void refusesToReplaceWhenFluidsDoNotFit() {
        for (TankDef next : List.of(TankDef.create("other", 9000), TankDef.create("tank", 2499))) {
            FakeGame other = new FakeGame();
            Handle<?>[] handles = new Handle<?>[3];
            new CrossForgeRuntime(other, false).initialize("examplemod", "2.0", ctx -> {
                handles[0] = ctx.module(Registrar.class).block("a", BlockDef.create(BlockMaterial.METAL));
                handles[1] = ctx.module(Registrar.class).block("b", BlockDef.create(BlockMaterial.METAL));
                handles[2] = ctx.module(BlockEntities.class).attach(cast(handles[0]), BlockEntityDef.create().tank(TANK));
                ctx.module(BlockEntities.class).attach(cast(handles[1]), BlockEntityDef.create().tank(next));
            });
            BlockPosition pos = BlockPosition.of(0, 0, 0);
            other.place(cast(handles[0]), pos);
            CrossBlockEntity be = ((CrossBlockEntityType) handles[2].get()).at(other.world, pos).get();
            be.tank(TANK).fill(WATER, 2500);
            CrossBlock target = (CrossBlock) handles[1].get();
            assertFalse(be.replaceBlock(target.defaultState()));
            assertEquals(2500, be.tank(TANK).amount());
            be.tank(TANK).drain(2500);
            assertTrue(be.replaceBlock(target.defaultState()), "空なら替えられる");
        }
    }

    @SuppressWarnings("unchecked")
    private static Handle<CrossBlock> cast(Handle<?> handle) {
        return (Handle<CrossBlock>) handle;
    }
}
