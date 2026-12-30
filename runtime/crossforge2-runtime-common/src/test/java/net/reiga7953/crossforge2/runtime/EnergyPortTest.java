package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.EnergyPort;
import net.reiga7953.crossforge2.api.blockentity.EnergyStorage;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import net.reiga7953.crossforge2.spi.AmountPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Random;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** エネルギーの出し入れ。上限を守り、桁あふれせず、確定する前の変化が漏れないこと。 */
class EnergyPortTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final DataField<Boolean> LOCKED = DataField.of("locked", DataType.BOOL, false);
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 1);
    /** 上は入れるだけ、下は取り出すだけ、北は閉じ、ほかは両方。鍵を掛けると全部閉じる。 */
    private static final EnergyDef ENERGY = EnergyDef.create("energy", 1000).maxInsert(200).maxExtract(50)
            .connect((be, side) -> be.get(LOCKED) || side == Direction.NORTH ? PortMode.NONE
                    : side == Direction.UP ? PortMode.INSERT : side == Direction.DOWN ? PortMode.EXTRACT : PortMode.BOTH);
    private static final EnergyDef HUGE = EnergyDef.create("huge", Long.MAX_VALUE);

    private final FakeGame game = new FakeGame();
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;
    private FakeBlock placed;
    private CrossBlockEntity be;

    private EnergyStorage place(EnergyDef energy) {
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            block = ctx.module(Registrar.class).block("cell", BlockDef.create(BlockMaterial.METAL));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().data(LOCKED).items(SLOTS).energy(energy));
        });
        placed = game.place(block, POS);
        be = type.get().at(game.world, POS).get();
        return be.energy(energy);
    }

    private AmountPort port(Direction side) {
        return placed.core.energyPort(side).get();
    }

    @Test
    void modsAreLimitedOnlyByTheCapacity() {
        EnergyStorage energy = place(ENERGY);
        assertEquals(1000, energy.capacity());
        assertEquals(900, energy.add(900));
        assertEquals(1, placed.changes);
        assertFalse(energy.consume(901));
        assertEquals(900, energy.stored(), "足りなければ何も減らさない");
        assertEquals(100, energy.add(900));
        assertEquals(0, energy.add(1));
        assertEquals(2, placed.changes, "変わらなければ、保存の対象にしない");
        assertTrue(energy.consume(1000));
        for (long amount : new long[] {0, -1, Long.MIN_VALUE}) {
            assertEquals(0, energy.add(amount));
            assertTrue(energy.consume(amount));
        }
        assertEquals(0, energy.stored());
        assertEquals(3, placed.changes);
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> be.energy(HUGE)).code());
    }

    @Test
    void outsideFollowsTheSidesAndTheLimits() {
        EnergyStorage energy = place(ENERGY);
        AmountPort east = port(Direction.EAST);
        assertSame(east, port(Direction.EAST), "使い回す");
        assertEquals(200, east.insert(500, true));
        assertEquals(0, east.amount(), "simulate は何も変えない");
        assertEquals(200, east.insert(500, false));
        assertEquals(50, east.extract(500, false));
        assertEquals(150, east.amount());
        assertEquals(1000, east.capacity());
        for (long amount : new long[] {0, -1, Long.MIN_VALUE}) {
            assertEquals(0, east.insert(amount, false));
            assertEquals(0, east.extract(amount, false));
        }

        assertEquals(Optional.empty(), placed.core.energyPort(Direction.NORTH));
        AmountPort up = port(Direction.UP);
        AmountPort down = port(Direction.DOWN);
        assertTrue(up.canInsert() && !up.canExtract() && !down.canInsert() && down.canExtract());
        assertEquals(0, up.extract(1, false));
        assertEquals(0, down.insert(1, false));
        AmountPort unsided = port(null);
        assertEquals(150, unsided.amount(), "面を指定しなければ、読むだけ");
        assertTrue(!unsided.canInsert() && !unsided.canExtract());
        assertEquals(0, unsided.insert(1, false) + unsided.extract(1, false));

        assertEquals(850, energy.add(1000));
        assertEquals(0, east.insert(1, false));
        assertTrue(east.canInsert(), "満杯でも、口の向きは変わらない");

        be.set(LOCKED, true);
        assertEquals(1, placed.portChanges, "エネルギーの面が変わったことも知らせる");
        assertEquals(0, east.extract(1, false), "同じ相手の、次の操作から効く");
        assertEquals(Optional.empty(), placed.core.energyPort(Direction.EAST));
        assertTrue(placed.core.itemPort(Direction.NORTH).isPresent(), "アイテムの面とは別");
    }

    @Test
    void blocksWithoutEnergyHaveNoPort() {
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            block = ctx.module(Registrar.class).block("chest", BlockDef.create(BlockMaterial.METAL));
            ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(SLOTS));
        });
        FakeBlock chest = game.place(block, POS);
        assertEquals(Optional.empty(), chest.core.energyPort(Direction.UP));
        assertEquals(Optional.empty(), chest.core.energyPort(null));
        chest.core.restore(chest.core.snapshot());
        Save save = new Save();
        chest.core.save(save.writer());
        assertFalse(save.names().contains("energy"));
    }

    @Test
    void neverOverflows() {
        EnergyStorage energy = place(HUGE);
        AmountPort east = port(Direction.EAST);
        assertEquals(3_000_000_000L, energy.add(3_000_000_000L));
        assertEquals(Integer.MAX_VALUE, east.extract(Integer.MAX_VALUE, false));
        assertEquals(Integer.MAX_VALUE, east.insert(Integer.MAX_VALUE, false));
        assertEquals(Long.MAX_VALUE - 3_000_000_000L, energy.add(Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, energy.stored());
        assertEquals(0, east.insert(Long.MAX_VALUE, false));
        placed = placed.reload();
        be = type.get().at(game.world, POS).get();
        assertEquals(Long.MAX_VALUE, be.energy(HUGE).stored());
        assertTrue(be.energy(HUGE).consume(Long.MAX_VALUE));
        assertEquals(0, be.energy(HUGE).stored());
        assertEquals(0, game.warnings.size());
    }

    @Test
    void changesAreMarkedOnlyWhenCommitted() {
        EnergyStorage energy = place(ENERGY);
        Object before = placed.core.snapshot();
        port(Direction.EAST).insert(100, false);
        placed.core.itemPort(Direction.UP).get().insert(0, stack("iron", 3), false);
        assertEquals(0, placed.changes);
        placed.core.restore(before);
        assertEquals(0, energy.stored(), "アイテムと一緒に戻る");
        assertTrue(be.items(SLOTS).get(0).isEmpty());
        port(Direction.UP).insert(100, false);
        port(Direction.UP).committed();
        assertEquals(1, placed.changes);
    }

    @Test
    void savesAndRepairs() {
        place(ENERGY).add(700);
        Save save = new Save();
        placed.core.save(save.writer());
        assertEquals("{energy=700}", save.values.get("energy").toString(), "保存の形は、公開したあとは変えられない（設計書 26 章）");
        placed = placed.reload();
        assertEquals(700, port(null).amount());

        // 最後の値は、警告が増えるか
        Object[][] cases = {{new Save(), 0L, false}, {"text", 0L, false}, {new Save().with("energy", 1000L), 1000L, false},
                {new Save().with("energy", 1001L), 1000L, true}, {new Save().with("energy", -1L), 0L, true}};
        for (Object[] saved : cases) {
            game.warnings.clear();
            placed = game.place(block, POS);
            placed.core.load(new Save().with("energy", saved[0]));
            assertEquals(saved[1], port(null).amount(), saved[0].toString());
            assertEquals(saved[2], game.warnings.stream().anyMatch(warning -> warning.startsWith("[CF2402]")), saved[0].toString());
        }
        // 同じ文の警告は 1 回だけ
        placed.core.load(new Save().with("energy", new Save().with("energy", "7")));
        assertEquals(0, port(null).amount());
    }

    @Test
    void removedBlocksHoldNothing() {
        EnergyStorage energy = place(ENERGY);
        energy.add(500);
        AmountPort east = port(Direction.EAST);
        placed.core.removed();
        assertEquals(0, energy.stored());
        assertEquals(0, energy.add(1));
        assertFalse(energy.consume(1));
        assertEquals(0, east.insert(1, false) + east.extract(1, false) + east.amount());
        assertEquals(Optional.empty(), placed.core.energyPort(Direction.EAST));
    }

    /** ほかの MOD の口。試したときの答えと違う動きをし、1 回に int までしか動かさない。 */
    private static final class Unreliable implements AmountPort {
        final Random random;
        long stored;

        Unreliable(Random random) {
            this.random = random;
        }

        @Override
        public long amount() {
            return stored;
        }

        @Override
        public long capacity() {
            return 5000;
        }

        @Override
        public boolean canInsert() {
            return true;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public long insert(long amount, boolean simulate) {
            long added = Math.max(0, Math.min(amount, capacity() - stored));
            if (simulate) {
                return random.nextInt(10) == 0 ? amount + 5 : added;
            }
            if (random.nextInt(20) == 0) {
                throw new IllegalStateException("partner");
            }
            added = random.nextInt(4) == 0 ? random.nextInt((int) added + 1) : added;
            stored += added;
            return added;
        }

        @Override
        public long extract(long amount, boolean simulate) {
            long removed = Math.max(0, Math.min(amount, stored));
            removed = !simulate && random.nextInt(4) == 0 ? random.nextInt((int) removed + 1) : removed;
            stored -= simulate ? 0 : removed;
            return removed;
        }

        @Override
        public void committed() {
        }
    }

    /** 外と中を合わせた量は、何をしても変わらない。 */
    @Test
    void randomOperationsNeverCreateOrDestroyEnergy() {
        EnergyStorage energy = place(ENERGY);
        Random random = new Random(26);
        Unreliable partner = new Unreliable(random);
        placed.energyNeighbors.put(Direction.EAST, partner);
        EnergyPort neighbor = be.energyPort(Direction.EAST).get();
        assertEquals(Optional.empty(), be.energyPort(Direction.WEST));
        // 中に入れた分だけ減り、出した分だけ増える
        long outside = 0;
        long moved = 0;
        int thrown = 0;
        int restored = 0;
        for (int step = 0; step < 10_000; step++) {
            long total = outside + energy.stored() + partner.stored;
            long amount = random.nextInt(600) - 50;
            Direction side = Direction.values()[random.nextInt(6)];
            switch (random.nextInt(5)) {
                case 0 -> outside -= energy.add(amount);
                case 1 -> outside += energy.consume(amount) ? Math.max(0, amount) : 0;
                case 2 -> {
                    if (placed.core.energyPort(side).isPresent()) {
                        outside += random.nextBoolean() ? port(side).extract(amount, false) : -port(side).insert(amount, false);
                    }
                }
                case 3 -> {
                    Object snapshot = placed.core.snapshot();
                    long before = energy.stored();
                    port(Direction.WEST).insert(amount, false);
                    port(Direction.SOUTH).extract(amount, false);
                    placed.core.restore(snapshot);
                    assertEquals(before, energy.stored());
                    restored++;
                }
                default -> {
                    try {
                        moved += random.nextBoolean() ? energy.moveTo(neighbor, amount) : neighbor.moveTo(energy, amount);
                    } catch (IllegalStateException e) {
                        assertEquals("partner", e.getMessage());
                        thrown++;
                    }
                }
            }
            assertEquals(total, outside + energy.stored() + partner.stored, "手順 " + step);
            assertTrue(energy.stored() >= 0 && energy.stored() <= 1000);
        }
        assertTrue(moved > 1000 && thrown > 10 && restored > 100, "どの操作も起きている: " + moved + " " + thrown + " " + restored);
    }

    @Test
    void movesToItself() {
        EnergyStorage energy = place(ENERGY);
        energy.add(600);
        assertEquals(400, energy.moveTo(energy, Long.MAX_VALUE));
        assertEquals(600, energy.stored());
        assertEquals(0, energy.moveTo(energy, 0) + energy.moveTo(energy, -1));
    }
}
