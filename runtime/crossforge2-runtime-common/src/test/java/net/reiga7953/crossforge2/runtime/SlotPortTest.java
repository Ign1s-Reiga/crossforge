package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.ItemPort;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.SlotPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** アイテムの出し入れ。確定する前の変化が漏れたり、失敗したときに増減したりしないこと。 */
class SlotPortTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
    private static final DataField<Boolean> LOCKED = DataField.of("locked", DataType.BOOL, false);
    /** 枠 0 が素材（鉄だけ、10 個まで）、枠 1 が何でも、枠 2 が完成品。正面は閉じ、鍵を掛けると全部閉じる。 */
    private static final SlotsDef MACHINE = SlotsDef.create("machine", 3).accept(0, id -> id.path().equals("iron")).limit(0, 10).output(2)
            .connect((be, side) -> be.get(LOCKED) || side == be.state().get(FACING) ? PortMode.NONE : side == Direction.UP ? PortMode.INSERT : PortMode.BOTH);
    private static final SlotsDef CHEST = SlotsDef.create("chest", 4);

    private final FakeGame game = new FakeGame();
    private Handle<CrossBlockEntityType> type;
    private final FakeBlock placed = place();
    private final CrossBlockEntity be = type.get().at(game.world, POS).get();

    private FakeBlock place() {
        List<Handle<CrossBlock>> block = new ArrayList<>();
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            block.add(ctx.module(Registrar.class).block("machine", BlockDef.create(BlockMaterial.METAL).facing(FACING, Placement.TOWARD_PLAYER)));
            type = ctx.module(BlockEntities.class).attach(block.get(0), BlockEntityDef.create().data(LOCKED).items(MACHINE).items(CHEST));
        });
        return game.place(block.get(0), POS);
    }

    private SlotPort port(Direction side) {
        return placed.core.itemPort(side).get();
    }

    private static List<String> contents(SlotPort port) {
        List<String> contents = new ArrayList<>();
        for (int slot = 0; slot < port.size(); slot++) {
            contents.add(port.get(slot).toString());
        }
        return contents;
    }

    @Test
    void outsideFollowsTheRulesOfTheSlots() {
        SlotPort south = port(Direction.SOUTH);
        assertEquals(7, south.size(), "2 つのインベントリを続き番号で見せる");
        assertEquals(10, south.insert(0, stack("iron", 64), false));
        assertEquals(0, south.insert(0, stack("iron", 1), false), "limit");
        assertEquals(0, south.insert(0, stack("gold", 1), false), "accept");
        assertEquals(0, south.insert(2, stack("gold", 1), false), "output には入れられない");
        assertEquals(0, south.extract(0, 5, false), "output があれば、ほかの枠からは出せない");
        assertEquals(64, south.insert(3, stack("gold", 200), false));
        assertEquals(0, south.insert(3, stack("gold", 1, "+named"), false), "データが違えば重ならない");
        assertEquals(4, south.extract(3, 4, false), "output の無いインベントリは、どの枠からも出せる");
        assertEquals(16, south.insert(4, stack("pearl", 64), false));
        assertEquals(List.of("10 iron", "-", "-", "60 gold", "16 pearl", "-", "-"), contents(south));

        be.items(MACHINE).set(2, stack("plate", 5));
        assertEquals(5, south.extract(2, 64, true));
        assertEquals(5, south.extract(2, 64, false));

        assertEquals(10, south.limit(0, FakeGame.stack("x", 0)));
        assertEquals(10, south.limit(0, stack("iron", 1)));
        assertEquals(0, south.limit(0, stack("gold", 1)));
        assertEquals(0, south.limit(2, stack("gold", 1)));
        assertEquals(1, south.limit(4, stack("tool", 1)), "いまの中身には関係ない");
    }

    @Test
    void ignoresNumbersOutOfRange() {
        SlotPort south = port(Direction.SOUTH);
        south.insert(3, stack("gold", 5), false);
        for (int slot : new int[] {-1, 7, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            assertEquals(0, south.insert(slot, stack("gold", 1), false));
            assertEquals(0, south.extract(slot, 1, false));
            assertEquals(0, south.limit(slot, stack("gold", 1)));
            assertTrue(south.get(slot).isEmpty());
        }
        for (int count : new int[] {0, -1, Integer.MIN_VALUE}) {
            assertEquals(0, south.insert(3, stack("gold", count), false));
            assertEquals(0, south.extract(3, count, false));
        }
        assertEquals(64, south.insert(4, stack("gold", Integer.MAX_VALUE), false));
        assertEquals(5, south.extract(3, Integer.MAX_VALUE, false));
    }

    @Test
    void countsWhatIsInside() {
        SlotPort south = port(Direction.SOUTH);
        south.insert(0, stack("iron", 7), false);
        south.insert(3, stack("gold", 64), false);
        south.insert(4, stack("gold", 6, "+named"), false);
        south.insert(5, stack("iron", 2), false);
        be.items(MACHINE).set(2, stack("plate", 5));
        List<String> before = contents(south);
        ItemPort seen = new SimpleItemPort(game, dropped -> { }, south);
        Id iron = stack("iron", 1).itemId();
        Id gold = stack("gold", 1).itemId();
        Id plate = stack("plate", 1).itemId();
        assertEquals(Map.of(iron, 9L, plate, 5L, gold, 70L), seen.contents());
        assertEquals(List.of(iron, plate, gold), List.copyOf(seen.contents().keySet()), "見つかった順");
        assertEquals(Map.of(plate, 5L, gold, 70L, iron, 2L), seen.extractable(), "素材の枠の分は、取り出せない");
        assertEquals(before, contents(south), "何も動かさない");
        assertThrows(UnsupportedOperationException.class, () -> seen.contents().clear());
        be.set(LOCKED, true);
        assertEquals(Map.of(gold, 70L, iron, 2L), seen.extractable(), "閉じた面");
        assertEquals(Map.of(iron, 7L, plate, 5L), be.items(MACHINE).contents());
        assertEquals(Map.of(plate, 5L), be.items(MACHINE).extractable());
    }

    @Test
    void sidesFollowTheRule() {
        assertEquals(PortMode.NONE, mode(Direction.NORTH));
        // もう 1 つのインベントリ（CHEST）は閉じていないので、口そのものはある
        assertEquals(PortMode.INSERT, mode(Direction.UP));
        assertEquals(PortMode.BOTH, mode(Direction.SOUTH));

        SlotPort south = port(Direction.SOUTH);
        assertSame(south, port(Direction.SOUTH), "使い回す");
        assertEquals(0, placed.portChanges);
        be.setState(FACING, Direction.SOUTH);
        assertEquals(1, placed.portChanges, "状態が変わったので、覚え書きを捨てさせる");
        assertEquals(0, south.insert(1, stack("gold", 1), false), "同じ相手の、次の操作から効く");
        assertEquals(PortMode.BOTH, mode(Direction.NORTH));
        be.set(LOCKED, true);
        assertEquals(2, placed.portChanges);
        assertEquals(PortMode.NONE, mode(Direction.NORTH));
        be.setState(FACING, Direction.WEST);
        assertEquals(2, placed.portChanges, "結果が同じなら知らせない");
    }

    private PortMode mode(Direction side) {
        SlotPort port = port(side);
        be.items(MACHINE).set(2, stack("plate", 1));
        boolean in = port.insert(1, stack("gold", 1), true) > 0;
        boolean out = port.extract(2, 1, true) > 0;
        return in ? out ? PortMode.BOTH : PortMode.INSERT : out ? PortMode.EXTRACT : PortMode.NONE;
    }

    @Test
    void closedSidesHaveNoPort() {
        SlotsDef closed = SlotsDef.create("closed", 1).connect((self, side) -> side == Direction.UP ? PortMode.BOTH : PortMode.NONE);
        List<Handle<CrossBlock>> block = new ArrayList<>();
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            block.add(ctx.module(Registrar.class).block("closed", BlockDef.create(BlockMaterial.METAL)));
            ctx.module(BlockEntities.class).attach(block.get(0), BlockEntityDef.create().items(closed));
        });
        FakeBlock other = game.place(block.get(0), POS.offset(Direction.UP));
        assertTrue(other.core.itemPort(Direction.UP).isPresent());
        assertEquals(Optional.empty(), other.core.itemPort(Direction.DOWN));
        SlotPort unsided = other.core.itemPort(null).get();
        assertEquals(1, other.core.itemPort(Direction.UP).get().insert(0, stack("gold", 1), false));
        assertEquals("1 gold", unsided.get(0).toString(), "面を指定しなければ、読むだけ");
        assertEquals(0, unsided.insert(0, stack("gold", 1), false));
        assertEquals(0, unsided.extract(0, 1, false));
        other.core.removed();
        assertEquals(Optional.empty(), other.core.itemPort(Direction.UP));
    }

    @Test
    void portRulesOnlyReadStateAndData() {
        List<Handle<CrossBlock>> block = new ArrayList<>();
        SlotsDef greedy = SlotsDef.create("greedy", 1).connect((self, side) -> {
            assertThrows(IllegalStateException.class, self::world);
            assertThrows(IllegalStateException.class, () -> self.set(LOCKED, true));
            assertThrows(IllegalStateException.class, () -> self.setState(FACING, Direction.EAST));
            assertThrows(IllegalStateException.class, () -> self.itemPort(side));
            assertEquals(POS, self.position());
            return PortMode.BOTH;
        });
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            block.add(ctx.module(Registrar.class).block("greedy", BlockDef.create(BlockMaterial.METAL)));
            ctx.module(BlockEntities.class).attach(block.get(0), BlockEntityDef.create().items(greedy));
        });
        assertTrue(game.place(block.get(0), POS).core.itemPort(Direction.UP).isPresent());
    }

    /** 進み具合のように毎 tick 変わる値で、すべての面を計算し直さない。 */
    @Test
    void portRulesRunAgainOnlyForTheDataTheyRead() {
        DataField<Integer> progress = DataField.of("progress", DataType.INT, 0);
        DataField<Boolean> output = DataField.of("output", DataType.BOOL, false);
        int[] calls = {0};
        // 鍵を掛けている間は、output を読まない
        SlotsDef slots = SlotsDef.create("slots", 1).connect((self, side) -> {
            calls[0]++;
            return self.get(LOCKED) ? PortMode.NONE : self.get(output) ? PortMode.EXTRACT : PortMode.INSERT;
        });
        List<Handle<CrossBlock>> block = new ArrayList<>();
        List<Handle<CrossBlockEntityType>> other = new ArrayList<>();
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            block.add(ctx.module(Registrar.class).block("counted", BlockDef.create(BlockMaterial.METAL)));
            other.add(ctx.module(BlockEntities.class).attach(block.get(0), BlockEntityDef.create().data(LOCKED, progress, output).items(slots)));
        });
        BlockPosition pos = POS.offset(Direction.UP);
        FakeBlock counted = game.place(block.get(0), pos);
        CrossBlockEntity self = other.get(0).get().at(game.world, pos).get();
        self.set(LOCKED, true);
        assertEquals(0, calls[0], "誰も聞いていなければ、計算しない");
        assertEquals(Optional.empty(), counted.core.itemPort(Direction.UP));
        int once = calls[0];
        self.set(progress, 1);
        self.set(output, true);
        assertEquals(once, calls[0], "読んでいないデータ");
        self.set(LOCKED, false);
        assertEquals(once * 2, calls[0]);
        assertEquals(1, counted.core.itemPort(Direction.UP).get().size());
        self.set(output, false);
        assertEquals(once * 3, calls[0], "あとから読むようになったデータ");
        assertEquals(1, counted.core.itemPort(Direction.UP).get().insert(0, stack("gold", 1), false));
        self.set(progress, 2);
        assertEquals(once * 3, calls[0]);
    }

    @Test
    void changesAreMarkedOnlyWhenCommitted() {
        SlotPort south = port(Direction.SOUTH);
        Object before = placed.core.snapshot();
        south.insert(3, stack("gold", 5), true);
        assertEquals("-", south.get(3).toString());
        south.insert(3, stack("gold", 5), false);
        Object middle = placed.core.snapshot();
        south.extract(3, 2, false);
        south.insert(0, stack("iron", 2), false);
        assertEquals(0, placed.changes);
        placed.core.restore(middle);
        assertEquals("5 gold", south.get(3).toString());
        assertEquals("-", south.get(0).toString());
        south.insert(3, stack("gold", 1), false);
        placed.core.restore(middle);
        assertEquals("5 gold", south.get(3).toString(), "写しは、あとの操作で変わらない");
        placed.core.restore(before);
        assertEquals("-", south.get(3).toString());
        south.insert(3, stack("gold", 5), false);
        south.committed();
        assertEquals(1, placed.changes);
    }

    @Test
    void neverSharesStacks() {
        CrossItemStack given = stack("gold", 5);
        ItemStorage items = be.items(CHEST);
        items.set(0, given);
        given.shrink(5);
        items.get(0).shrink(5);
        port(Direction.SOUTH).get(3).shrink(5);
        assertEquals("5 gold", items.get(0).toString());
        CrossItemStack inserted = stack("gold", 5);
        items.insert(1, inserted);
        assertEquals(5, inserted.count(), "渡したスタックは減らさない");
        inserted.shrink(5);
        assertEquals("5 gold", items.get(1).toString());
    }

    @Test
    void modsIgnoreOutputAndAcceptButNotTheLimit() {
        ItemStorage items = be.items(MACHINE);
        assertEquals(3, items.insert(2, stack("plate", 3)));
        assertEquals(10, items.insert(0, stack("gold", 64)));
        assertThrows(IllegalArgumentException.class, () -> items.set(0, stack("gold", 11)));
        assertThrows(IllegalArgumentException.class, () -> items.set(1, stack("tool", 2)));
        assertEquals(10, items.extract(0, 64));
        assertEquals(0, items.extract(0, 64));
        assertEquals(0, items.extract(2, -1));

        FakeGame.Player player = new FakeGame.Player(game.world, POS.center());
        player.space = 2;
        assertEquals(2, items.giveTo(player, 2));
        assertEquals("1 plate", items.get(2).toString(), "持ちきれない分は残る");
        assertEquals(0, items.giveTo(player, 2));
        assertEquals(0, items.giveTo(player, 0));
    }

    @Test
    void movesFromOutputsToNormalSlots() {
        ItemStorage machine = be.items(MACHINE);
        ItemStorage chest = be.items(CHEST);
        machine.set(0, stack("iron", 5));
        machine.set(2, stack("plate", 5));
        assertEquals(0, machine.moveTo(chest, 64, id -> id.path().equals("iron")), "素材は出さない");
        assertEquals(3, machine.moveTo(chest, 3, id -> true));
        assertEquals("3 plate", chest.get(0).toString());
        chest.set(1, stack("iron", 20));
        assertEquals(8, chest.moveTo(machine, 100, id -> true), "鉄を 5 個と、板を 3 個");
        assertEquals("10 iron", machine.get(0).toString());
        assertEquals("3 plate", machine.get(1).toString());
        assertEquals("2 plate", machine.get(2).toString());
        assertEquals(0, chest.moveTo(machine, 0, id -> true));
        assertEquals(0, chest.moveTo(machine, -5, id -> true));
    }

    /** ほかの MOD の口。試したときの答えと違う動きをする。 */
    private static class Unreliable implements SlotPort {
        final CrossItemStack[] slots = new CrossItemStack[3];
        final Random random;
        final FakeGame game;

        Unreliable(FakeGame game, Random random) {
            this.game = game;
            this.random = random;
            Arrays.fill(slots, stack("x", 0));
        }

        @Override
        public int size() {
            return slots.length;
        }

        @Override
        public CrossItemStack get(int slot) {
            return game.copy(slots[slot], slots[slot].count());
        }

        @Override
        public int limit(int slot, CrossItemStack stack) {
            return game.maxStackSize(stack);
        }

        @Override
        public int insert(int slot, CrossItemStack stack, boolean simulate) {
            CrossItemStack current = slots[slot];
            if (stack.isEmpty() || !current.isEmpty() && !game.sameItemAndData(current, stack)) {
                return 0;
            }
            int count = Math.min(stack.count(), limit(slot, stack) - current.count());
            if (simulate) {
                // 足りない数より多く入ると答えることもある
                return random.nextInt(10) == 0 ? stack.count() + 5 : count;
            }
            if (random.nextInt(20) == 0) {
                throw new IllegalStateException("partner");
            }
            count = random.nextInt(4) == 0 ? random.nextInt(count + 1) : count;
            slots[slot] = game.copy(stack, current.count() + count);
            return count;
        }

        @Override
        public int extract(int slot, int count, boolean simulate) {
            int taken = Math.max(0, Math.min(count, slots[slot].count()));
            if (simulate) {
                return taken;
            }
            taken = random.nextInt(4) == 0 ? random.nextInt(taken + 1) : taken;
            slots[slot] = game.copy(slots[slot], slots[slot].count() - taken);
            return taken;
        }

        @Override
        public void committed() {
        }
    }

    @Test
    void returnsWhatThePartnerRefuses() {
        Unreliable partner = new Unreliable(game, new Random(0) {
            @Override
            public int nextInt(int bound) {
                return bound == 20 || bound == 10 ? 1 : 0;
            }
        });
        placed.neighbors.put(Direction.EAST, partner);
        be.items(MACHINE).set(2, stack("plate", 5));
        assertEquals(0, be.items(MACHINE).moveTo(be.itemPort(Direction.EAST).get(), 5, id -> true));
        assertEquals("5 plate", be.items(MACHINE).get(2).toString(), "output の枠にも戻す");
        assertEquals(List.of(), placed.drops);
        assertEquals(Optional.empty(), be.itemPort(Direction.WEST));
    }

    /** 相手が入れたことに反応して、出している枠を別のアイテムに替える。前の写しのまま続けると、アイテムが化ける。 */
    @Test
    void stopsWhenThePartnerChangesTheSource() {
        ItemStorage chest = be.items(CHEST);
        chest.set(0, stack("gold", 10));
        placed.neighbors.put(Direction.EAST, new Unreliable(game, null) {
            @Override
            public int limit(int slot, CrossItemStack stack) {
                return 4;
            }

            @Override
            public int insert(int slot, CrossItemStack stack, boolean simulate) {
                int count = Math.min(stack.count(), 4 - slots[slot].count());
                if (!simulate) {
                    slots[slot] = game.copy(stack, slots[slot].count() + count);
                    chest.set(0, stack("iron", 6));
                }
                return count;
            }
        });
        assertEquals(4, chest.moveTo(be.itemPort(Direction.EAST).get(), 10, id -> true));
        assertEquals("6 iron", chest.get(0).toString());
    }

    // ---- 乱数

    private static void add(Map<String, Integer> total, CrossItemStack stack, int sign) {
        if (!stack.isEmpty()) {
            total.merge(stack.toString().replaceFirst("^\\d+ ", ""), sign * stack.count(), Integer::sum);
        }
    }

    private Map<String, Integer> total(Map<String, Integer> outside, Unreliable partner) {
        Map<String, Integer> total = new TreeMap<>(outside);
        SlotPort all = placed.core.itemPort(null).get();
        for (int slot = 0; slot < all.size(); slot++) {
            add(total, all.get(slot), 1);
        }
        Arrays.stream(partner.slots).forEach(stack -> add(total, stack, 1));
        placed.drops.forEach(stack -> add(total, stack, 1));
        total.values().removeIf(count -> count == 0);
        return total;
    }

    /** 外と中のアイテムを合わせた数は、何をしても変わらない。 */
    @Test
    void randomOperationsNeverCreateOrDestroyItems() {
        Random random = new Random(26);
        Unreliable partner = new Unreliable(game, random);
        placed.neighbors.put(Direction.EAST, partner);
        // 中に入れた分だけ外から減り、出した分だけ増える
        Map<String, Integer> outside = new TreeMap<>();
        int moved = 0;
        int thrown = 0;
        int restored = 0;
        for (int step = 0; step < 10_000; step++) {
            Map<String, Integer> before = total(outside, partner);
            switch (random.nextInt(6)) {
                case 0 -> randomTransfer(random, outside, false);
                case 1 -> {
                    List<String> contents = contents(placed.core.itemPort(null).get());
                    randomTransfer(random, outside, true);
                    assertEquals(contents, contents(placed.core.itemPort(null).get()), "simulate は何も変えない");
                }
                case 2 -> restored += randomTransaction(random, outside, 0);
                case 3 -> {
                    ItemStorage items = be.items(random.nextBoolean() ? MACHINE : CHEST);
                    int slot = random.nextInt(items.size());
                    if (random.nextBoolean()) {
                        CrossItemStack stack = randomStack(random);
                        add(outside, game.copy(stack, items.insert(slot, stack)), -1);
                    } else {
                        CrossItemStack stack = items.get(slot);
                        add(outside, game.copy(stack, items.extract(slot, random.nextInt(80) - 5)), 1);
                    }
                }
                default -> {
                    ItemPort[] ports = {be.items(MACHINE), be.items(CHEST), be.itemPort(Direction.EAST).get()};
                    try {
                        moved += ports[random.nextInt(3)].moveTo(ports[random.nextInt(3)], random.nextInt(80) - 5, id -> random.nextInt(5) > 0);
                    } catch (IllegalStateException e) {
                        assertEquals("partner", e.getMessage());
                        thrown++;
                    }
                }
            }
            if (random.nextInt(50) == 0) {
                be.setState(FACING, FACING.values().get(random.nextInt(4)));
                be.set(LOCKED, random.nextInt(3) == 0);
            }
            assertEquals(before, total(outside, partner), "手順 " + step);
        }
        assertTrue(moved > 1000 && thrown > 10 && restored > 100, "どの操作も起きている: " + moved + " " + thrown + " " + restored);
        assertFalse(placed.drops.isEmpty(), "隣に戻せなかった分は落とす");
    }

    private static CrossItemStack randomStack(Random random) {
        String[] items = {"iron", "gold", "pearl", "tool"};
        return stack(items[random.nextInt(items.length)], random.nextInt(80), random.nextInt(4) == 0 ? "+named" : "");
    }

    private void randomTransfer(Random random, Map<String, Integer> outside, boolean simulate) {
        SlotPort port = placed.core.itemPort(Direction.values()[random.nextInt(6)]).get();
        int slot = random.nextInt(port.size() + 2) - 1;
        CrossItemStack stack = random.nextBoolean() ? randomStack(random) : null;
        CrossItemStack taken = port.get(slot);
        int count = stack != null ? port.insert(slot, stack, simulate) : port.extract(slot, random.nextInt(80) - 5, simulate);
        if (!simulate) {
            add(outside, game.copy(stack != null ? stack : taken, count), stack != null ? -1 : 1);
        }
    }

    /** 入れ子のトランザクション。取り消した分は、外の数も元に戻す。取り消した回数を返す。 */
    private int randomTransaction(Random random, Map<String, Integer> outside, int depth) {
        SlotPort port = placed.core.itemPort(Direction.values()[random.nextInt(6)]).get();
        Object snapshot = placed.core.snapshot();
        List<String> contents = contents(port);
        Map<String, Integer> outsideBefore = new TreeMap<>(outside);
        int restored = 0;
        for (int i = random.nextInt(4); i >= 0; i--) {
            randomTransfer(random, outside, false);
            if (depth < 3 && random.nextInt(3) == 0) {
                restored += randomTransaction(random, outside, depth + 1);
            }
        }
        if (random.nextBoolean()) {
            port.committed();
            return restored;
        }
        placed.core.restore(snapshot);
        outside.clear();
        outside.putAll(outsideBefore);
        assertEquals(contents, contents(port));
        return restored + 1;
    }
}
