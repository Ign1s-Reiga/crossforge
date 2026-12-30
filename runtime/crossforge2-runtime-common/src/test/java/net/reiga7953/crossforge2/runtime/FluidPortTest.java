package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.FluidPort;
import net.reiga7953.crossforge2.api.blockentity.FluidStorage;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Player;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import net.reiga7953.crossforge2.runtime.FakeGame.Stack;
import net.reiga7953.crossforge2.spi.TankPort;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static net.reiga7953.crossforge2.runtime.FluidTank.LAVA;
import static net.reiga7953.crossforge2.runtime.FluidTank.WATER;
import static net.reiga7953.crossforge2.spi.TankPort.ANY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 液体の出し入れ。種類が混ざらず、どの種類の合計も変わらず、確定する前の変化が漏れないこと。 */
class FluidPortTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final Id STEAM = Id.of("othermod", "steam");
    private static final DataField<Boolean> LOCKED = DataField.of("locked", DataType.BOOL, false);
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 3).output(1);
    private static final SlotsDef FULL = SlotsDef.create("full", 1);
    private static final EnergyDef ENERGY = EnergyDef.create("energy", 100);
    /** 北は閉じ、鍵を掛けると全部閉じる。 */
    private static final TankDef INPUT = TankDef.create("input", 4000).connect((be, side) -> be.get(LOCKED) || side == Direction.NORTH ? PortMode.NONE : PortMode.BOTH);
    private static final TankDef COOLANT = TankDef.create("coolant", 2500).accept(WATER::equals);
    private static final TankDef OUTPUT = TankDef.create("output", 3000).output();

    private final FakeGame game = new FakeGame();
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;
    private FakeBlock placed;
    private CrossBlockEntity be;

    private void place(TankDef... tanks) {
        game.development = true;
        new CrossForgeRuntime(game, false).initialize("examplemod", "2.0", ctx -> {
            BlockEntityDef def = BlockEntityDef.create().data(LOCKED).items(SLOTS).items(FULL).energy(ENERGY);
            Arrays.stream(tanks).forEach(def::tank);
            block = ctx.module(Registrar.class).block("tank", BlockDef.create(BlockMaterial.METAL));
            type = ctx.module(BlockEntities.class).attach(block, def);
        });
        placed = game.place(block, POS);
        find();
    }

    private void find() {
        be = type.get().at(game.world, POS).get();
    }

    private TankPort port(Direction side) {
        return placed.core.fluidPort(side).get();
    }

    private String contents(TankDef... tanks) {
        StringBuilder text = new StringBuilder();
        for (TankDef tank : tanks) {
            text.append(be.tank(tank).fluid().map(Id::path).orElse("-")).append(' ').append(be.tank(tank).amount()).append(", ");
        }
        return text.toString();
    }

    @Test
    void modsAreLimitedOnlyByTheCapacityAndTheKind() {
        place(INPUT, COOLANT, OUTPUT);
        FluidStorage output = be.tank(OUTPUT);
        assertEquals(Optional.empty(), output.fluid());
        assertEquals(3000, output.capacity());
        assertEquals(2000, output.fill(WATER, 2000));
        assertEquals(1, placed.changes);
        assertEquals(0, output.fill(LAVA, 1), "混ざらない");
        assertEquals(1000, output.fill(WATER, Integer.MAX_VALUE), "桁あふれしない");
        assertEquals(0, output.fill(WATER, 1));
        assertEquals(3000, output.drain(Integer.MAX_VALUE));
        assertEquals(Optional.empty(), output.fluid(), "空になったら、別の液体が入る");
        assertEquals(1, output.fill(LAVA, 1));
        assertEquals(1, be.tank(COOLANT).fill(LAVA, 1), "accept は、MOD 自身の操作を縛らない");
        int changes = placed.changes;
        assertEquals(0, be.tank(INPUT).fill(STEAM, 5), "使えない液体");
        for (int amount : new int[] {0, -1, Integer.MIN_VALUE}) {
            assertEquals(0, output.fill(LAVA, amount) + output.drain(amount) + be.tank(INPUT).drain(1));
        }
        assertEquals(changes, placed.changes, "変わらなければ、保存の対象にしない");
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> be.tank(TankDef.create("input", 4000))).code());
        assertEquals("CF2106", assertThrows(CrossForgeException.class, () -> new FluidPortTest().place(INPUT, TankDef.create("input", 1))).code());
    }

    @Test
    void outsideFollowsTheSidesAndTheTanks() {
        place(INPUT, COOLANT, OUTPUT);
        TankPort east = port(Direction.EAST);
        assertSame(east, port(Direction.EAST), "使い回す");
        assertEquals("3 4000 2500 3000", east.size() + " " + east.capacity(0) + " " + east.capacity(1) + " " + east.capacity(2));
        assertTrue(east.accepts(0, LAVA) && !east.accepts(1, LAVA) && east.accepts(1, WATER) && !east.accepts(2, WATER) && !east.accepts(0, STEAM));
        assertEquals(6500, east.insert(ANY, WATER, 9000, true), "水の入る 2 つに分かれる");
        assertEquals(Optional.empty(), east.fluid(0), "simulate は何も変えない");
        assertEquals(1500, east.insert(1, WATER, 1500, false));
        assertEquals(1500, east.insert(ANY, WATER, 1500, false));
        assertEquals("water 500, water 2500, - 0, ", contents(INPUT, COOLANT, OUTPUT), "同じ液体のタンクが先");
        assertEquals(0, east.insert(0, LAVA, 1, false) + east.insert(2, WATER, 1, false) + east.insert(ANY, STEAM, 1, false));
        assertEquals(0, east.extract(ANY, WATER, 10, false), "output があれば、取り出せるのはそのタンクだけ");
        be.tank(OUTPUT).fill(LAVA, 700);
        assertEquals(0, east.extract(ANY, WATER, 10, false));
        assertEquals(700, east.extract(ANY, LAVA, 800, false));
        for (int bad : new int[] {-2, 3, Integer.MAX_VALUE}) {
            assertEquals(0, east.insert(bad, WATER, 1, false) + east.extract(bad, WATER, 1, false) + east.amount(bad) + east.capacity(bad));
            assertFalse(east.fluid(bad).isPresent() || east.accepts(bad, WATER));
        }
        for (int amount : new int[] {0, -1, Integer.MIN_VALUE}) {
            assertEquals(0, east.insert(ANY, WATER, amount, false) + east.extract(ANY, WATER, amount, false));
        }

        assertEquals(0, port(Direction.NORTH).insert(0, WATER, 1, false), "北は、1 つ目だけが閉じている");
        assertFalse(port(Direction.NORTH).accepts(0, WATER));
        TankPort unsided = port(null);
        assertEquals("water 500", unsided.fluid(0).get().path() + " " + unsided.amount(0), "面を指定しなければ、読むだけ");
        assertEquals(0, unsided.insert(ANY, WATER, 1, false) + unsided.extract(ANY, WATER, 1, false));

        be.set(LOCKED, true);
        assertEquals(1, placed.portChanges);
        assertEquals(0, east.insert(0, WATER, 1, false), "同じ相手の、次の操作から効く");
        FluidPortTest single = new FluidPortTest();
        single.place(INPUT);
        assertEquals(Optional.empty(), single.placed.core.fluidPort(Direction.NORTH));
        assertEquals(5, single.port(Direction.UP).insert(ANY, WATER, 5, false));
        assertEquals(5, single.port(Direction.UP).extract(ANY, WATER, 9, false), "output が無ければ、どのタンクからも取り出せる");
    }

    @Test
    void changesAreMarkedOnlyWhenCommitted() {
        place(INPUT, COOLANT);
        Object before = placed.core.snapshot();
        port(Direction.EAST).insert(ANY, WATER, 5000, false);
        placed.core.energyPort(Direction.EAST).get().insert(50, false);
        placed.core.itemPort(Direction.EAST).get().insert(0, stack("iron", 3), false);
        Object middle = placed.core.snapshot();
        port(Direction.EAST).extract(ANY, WATER, 5000, false);
        assertEquals(0, placed.changes);
        placed.core.restore(middle);
        assertEquals("water 4000, water 1000, ", contents(INPUT, COOLANT), "内側だけを取り消す");
        placed.core.restore(before);
        assertEquals("- 0, - 0, ", contents(INPUT, COOLANT));
        assertEquals("0 true", be.energy(ENERGY).stored() + " " + be.items(SLOTS).get(0).isEmpty(), "ほかの中身と一緒に戻る");
        port(Direction.UP).insert(ANY, WATER, 1, false);
        port(Direction.UP).committed();
        assertEquals(1, placed.changes);
    }

    @Test
    void savesAndRepairs() {
        place(INPUT, OUTPUT);
        Save save = new Save();
        placed.core.save(save.writer());
        assertFalse(save.names().contains("fluids"), "空のタンクは書かない");
        be.tank(INPUT).fill(WATER, 700);
        placed.core.save(save.writer());
        assertEquals("{input={id=minecraft:water, amount=700}}", save.values.get("fluids").toString(), "保存の形は、公開したあとは変えられない（設計書 26 章）");
        placed = placed.reload();
        find();
        assertEquals("water 700, - 0, ", contents(INPUT, OUTPUT));

        // 最後の値は、警告が増えるか
        Object[][] cases = {{new Save(), "- 0, ", false}, {"text", "- 0, ", false}, {saved("text"), "- 0, ", true}, {saved(new Save()), "- 0, ", true},
                {saved(fluid("minecraft:lava", 4000L)), "lava 4000, ", false}, {saved(fluid("minecraft:lava", 4001L)), "lava 4000, ", true},
                {saved(fluid("minecraft:lava", Long.MAX_VALUE)), "lava 4000, ", true}, {saved(fluid("minecraft:lava", -1L)), "- 0, ", true},
                {saved(fluid("minecraft:lava", 0L)), "- 0, ", false}, {saved(fluid(5L, 5L)), "- 0, ", true}, {saved(fluid("minecraft:lava", "5")), "- 0, ", true}};
        for (Object[] one : cases) {
            FluidPortTest fresh = new FluidPortTest();
            fresh.place(INPUT);
            fresh.placed.core.load(new Save().with("fluids", one[0]));
            assertEquals(one[1], fresh.contents(INPUT), one[0].toString());
            assertEquals(one[2], fresh.game.warnings.stream().anyMatch(warning -> warning.startsWith("[CF2402]")), one[0].toString());
        }
    }

    private static Save saved(Object tank) {
        return new Save().with("input", tank);
    }

    private static Save fluid(Object id, Object amount) {
        return new Save().with("id", id).with("amount", amount);
    }

    @Test
    void keepsFluidsItDoesNotKnow() {
        place(INPUT);
        placed.core.load(new Save().with("fluids", saved(fluid("othermod:steam", 9_000_000_000L))));
        assertTrue(game.warnings.get(0).contains("othermod:steam"), game.warnings.toString());
        assertEquals("- 0, ", contents(INPUT));
        assertEquals(0, be.tank(INPUT).fill(WATER, 5) + port(Direction.UP).insert(ANY, WATER, 5, false), "上書きして消さない");
        placed.core.restore(placed.core.snapshot());
        placed = placed.reload();
        Save save = new Save();
        placed.core.save(save.writer());
        assertEquals("{input={id=othermod:steam, amount=9000000000}}", save.values.get("fluids").toString());
        placed.core.load(new Save());
        find();
        assertEquals(5, be.tank(INPUT).fill(WATER, 5), "別の内容を読み込んだら使える");
    }

    @Test
    void removedBlocksHoldNothing() {
        place(INPUT);
        FluidStorage tank = be.tank(INPUT);
        tank.fill(WATER, 500);
        TankPort east = port(Direction.EAST);
        placed.core.removed();
        assertEquals("Optional.empty 0", tank.fluid() + " " + tank.amount());
        assertEquals(0, tank.fill(WATER, 1) + tank.drain(1) + east.insert(ANY, WATER, 1, false) + east.extract(ANY, WATER, 1, false) + east.amount(0));
        assertEquals(Optional.empty(), placed.core.fluidPort(Direction.EAST));
    }

    // ---- 移す

    /** ほかの MOD のタンク。試したときの答えと違う動きをする。 */
    private static final class Unreliable implements TankPort {
        final Random random;
        /** 水と溶岩。 */
        final int[] stored = new int[2];

        Unreliable(Random random) {
            this.random = random;
        }

        @Override
        public int size() {
            return 2;
        }

        @Override
        public Optional<Id> fluid(int tank) {
            return stored[tank] == 0 ? Optional.empty() : Optional.of(FluidTank.FLUIDS.get(tank));
        }

        @Override
        public int amount(int tank) {
            return stored[tank];
        }

        @Override
        public int capacity(int tank) {
            return 5000;
        }

        @Override
        public boolean accepts(int tank, Id fluid) {
            return true;
        }

        @Override
        public int insert(int tank, Id fluid, int amount, boolean simulate) {
            assertEquals(ANY, tank);
            int number = FluidTank.FLUIDS.indexOf(fluid);
            int added = Math.max(0, Math.min(amount, 5000 - stored[number]));
            if (simulate) {
                return random.nextInt(10) == 0 ? amount + 5 : added;
            }
            if (random.nextInt(20) == 0) {
                throw new IllegalStateException("partner");
            }
            added = random.nextInt(4) == 0 ? random.nextInt(added + 1) : added;
            stored[number] += added;
            return added;
        }

        @Override
        public int extract(int tank, Id fluid, int amount, boolean simulate) {
            assertEquals(ANY, tank);
            int number = FluidTank.FLUIDS.indexOf(fluid);
            int removed = Math.max(0, Math.min(amount, stored[number]));
            removed = !simulate && random.nextInt(4) == 0 ? random.nextInt(removed + 1) : removed;
            stored[number] -= simulate ? 0 : removed;
            return removed;
        }

        @Override
        public void committed() {
        }
    }

    private long total(Id fluid, Unreliable partner) {
        long total = partner.stored[FluidTank.FLUIDS.indexOf(fluid)];
        for (TankDef tank : List.of(INPUT, COOLANT, OUTPUT)) {
            total += be.tank(tank).fluid().filter(fluid::equals).isPresent() ? be.tank(tank).amount() : 0;
        }
        // 枠と手のバケツの中身
        String bucket = "1 " + fluid.path() + "_bucket";
        for (int slot = 0; slot < 3; slot++) {
            total += be.items(SLOTS).get(slot).toString().equals(bucket) ? 1000 : 0;
        }
        return total;
    }

    /** 種類ごとに、外と中を合わせた量は、何をしても変わらない。取り消しは入れ子にする。 */
    @Test
    void randomOperationsNeverCreateOrDestroyFluids() {
        place(INPUT, COOLANT, OUTPUT);
        Random random = new Random(26);
        Unreliable partner = new Unreliable(random);
        placed.fluidNeighbors.put(Direction.EAST, partner);
        FluidPort neighbor = be.fluidPort(Direction.EAST).get();
        assertEquals(Optional.empty(), be.fluidPort(Direction.WEST));
        List<TankDef> tanks = List.of(INPUT, COOLANT, OUTPUT);
        long[] outside = new long[2];
        long moved = 0;
        int thrown = 0;
        int restored = 0;
        int buckets = 0;
        for (int step = 0; step < 20_000; step++) {
            long[] before = {outside[0] + total(WATER, partner), outside[1] + total(LAVA, partner)};
            int number = random.nextInt(2);
            Id fluid = FluidTank.FLUIDS.get(number);
            int amount = random.nextInt(2000) - 100;
            FluidStorage tank = be.tank(tanks.get(random.nextInt(3)));
            Direction side = Direction.values()[random.nextInt(6)];
            int where = random.nextInt(4) - 1;
            switch (random.nextInt(6)) {
                case 0 -> outside[number] -= tank.fill(fluid, amount);
                case 1 -> {
                    int kind = tank.fluid().map(FluidTank.FLUIDS::indexOf).orElse(0);
                    outside[kind] += tank.drain(amount);
                }
                case 2 -> outside[number] += random.nextBoolean() ? port(side).extract(where, fluid, amount, false) : -port(side).insert(where, fluid, amount, false);
                case 3 -> {
                    Object outer = placed.core.snapshot();
                    port(side).insert(where, fluid, amount, false);
                    Object inner = placed.core.snapshot();
                    String kept = contents(INPUT, COOLANT, OUTPUT);
                    port(Direction.WEST).extract(ANY, fluid, amount, false);
                    port(side).insert(ANY, fluid, 100, false);
                    placed.core.restore(inner);
                    assertEquals(kept, contents(INPUT, COOLANT, OUTPUT));
                    placed.core.restore(outer);
                    restored++;
                }
                case 4 -> {
                    ItemStorage items = be.items(SLOTS);
                    if (random.nextInt(3) == 0) {
                        // 使い終わったバケツを、外の新しいものと替える
                        for (int slot = 0; slot < 3; slot++) {
                            String old = items.get(slot).toString();
                            for (int kind = 0; kind < 2; kind++) {
                                outside[kind] += old.equals("1 " + FluidTank.FLUIDS.get(kind).path() + "_bucket") ? 1000 : 0;
                            }
                            items.set(slot, stack("none", 0));
                        }
                        items.set(0, new Stack(Id.of("minecraft", random.nextBoolean() ? "bucket" : fluid.path() + "_bucket"), 1, ""));
                        outside[number] -= items.get(0).itemId().path().equals("bucket") ? 0 : 1000;
                    }
                    int to = random.nextInt(3);
                    buckets += (random.nextBoolean() ? tank.emptyContainer(SLOTS, 0, SLOTS, to) : tank.fillContainer(SLOTS, 0, SLOTS, to)) ? 1 : 0;
                }
                default -> {
                    try {
                        FluidPort other = random.nextInt(4) == 0 ? be.tank(tanks.get(random.nextInt(3))) : neighbor;
                        moved += random.nextBoolean() ? tank.moveTo(other, amount, fluid::equals) : other.moveTo(tank, amount, any -> true);
                    } catch (IllegalStateException e) {
                        assertEquals("partner", e.getMessage());
                        thrown++;
                    }
                }
            }
            assertEquals(before[0], outside[0] + total(WATER, partner), "水、手順 " + step);
            assertEquals(before[1], outside[1] + total(LAVA, partner), "溶岩、手順 " + step);
        }
        assertTrue(moved > 1000 && thrown > 10 && restored > 100 && buckets > 100, "どの操作も起きている: " + moved + " " + thrown + " " + restored + " " + buckets);
        assertEquals(List.of(), game.warnings);
    }

    @Test
    void movesOneKindAtATime() {
        place(INPUT, OUTPUT);
        Unreliable partner = new Unreliable(new Random() {
            private static final long serialVersionUID = 1L;

            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        });
        placed.fluidNeighbors.put(Direction.UP, partner);
        FluidPort neighbor = be.fluidPort(Direction.UP).get();
        partner.stored[0] = 300;
        partner.stored[1] = 400;
        assertEquals(300, neighbor.moveTo(be.tank(INPUT), 1000, any -> true));
        assertEquals(400, neighbor.moveTo(be.tank(OUTPUT), 1000, any -> true), "無くなった種類は飛ばす");
        partner.stored[1] = 50;
        assertEquals(0, neighbor.moveTo(be.tank(INPUT), 1000, any -> true), "混ざらない");
        assertEquals(0, neighbor.moveTo(be.tank(OUTPUT), 1000, WATER::equals));
        assertEquals(0, neighbor.moveTo(be.tank(OUTPUT), 0, any -> true));
        assertEquals(50, neighbor.moveTo(be.tank(OUTPUT), 1000, LAVA::equals));
        assertEquals(300, be.tank(INPUT).moveTo(be.tank(INPUT), 1000, any -> true), "自分に移しても変わらない");
        assertEquals("water 300, lava 450, ", contents(INPUT, OUTPUT));
    }

    // ---- バケツ

    private static Stack item(String name, int count) {
        return new Stack(Id.of("minecraft", name), count, "");
    }

    private boolean use(Player player, TankDef tank, boolean client) {
        FakeGame.World world = game.new World();
        world.client = client;
        return be.tank(tank).useContainer(new SimpleBlockUseContext(new EventScope(null), player, player.held, Hand.MAIN_HAND, world, POS));
    }

    @Test
    void usesTheBucketInTheHand() {
        place(COOLANT, OUTPUT, INPUT);
        Player player = new Player(game.world, POS.center());
        player.held = item("water_bucket", 1);
        assertFalse(use(player, COOLANT, true), "クライアント側では、何も変えない");
        assertTrue(use(player, COOLANT, false));
        assertEquals("[1 bucket] true", player.received + " " + player.held.isEmpty());
        assertEquals("water 1000, ", contents(COOLANT));
        be.tank(COOLANT).fill(WATER, 501);
        player.received.clear();
        // 入りきらない、output、accept、違う液体、空のタンク、足りないタンク、バケツでないもの
        be.tank(INPUT).fill(WATER, 999);
        Object[][] refused = {{"water_bucket", COOLANT}, {"water_bucket", OUTPUT}, {"lava_bucket", COOLANT}, {"lava_bucket", INPUT},
                {"bucket", OUTPUT}, {"bucket", INPUT}, {"milk_bucket", INPUT}, {"air", COOLANT}};
        String before = contents(COOLANT, OUTPUT, INPUT);
        for (Object[] one : refused) {
            player.held = item((String) one[0], one[0].equals("air") ? 0 : 1);
            assertFalse(use(player, (TankDef) one[1], false), Arrays.toString(one));
        }
        assertEquals(before + "[]", contents(COOLANT, OUTPUT, INPUT) + player.received);
        player.held = item("bucket", 3);
        assertTrue(use(player, COOLANT, false));
        be.tank(OUTPUT).fill(LAVA, 1000);
        assertTrue(use(player, OUTPUT, false));
        assertEquals("[1 water_bucket, 1 lava_bucket] 1 bucket", player.received + " " + player.held);
        assertEquals("water 501, - 0, ", contents(COOLANT, OUTPUT));
    }

    @Test
    void usesTheBucketInASlot() {
        place(COOLANT, OUTPUT);
        ItemStorage items = be.items(SLOTS);
        FluidStorage coolant = be.tank(COOLANT);
        items.set(0, item("water_bucket", 1));
        assertFalse(coolant.fillContainer(SLOTS, 0, SLOTS, 1), "中身の入ったバケツは満たせない");
        assertTrue(coolant.emptyContainer(SLOTS, 0, SLOTS, 1));
        assertEquals("true 1 bucket water 1000, ", items.get(0).isEmpty() + " " + items.get(1) + " " + contents(COOLANT));
        assertFalse(coolant.emptyContainer(SLOTS, 1, SLOTS, 2), "空のバケツは空けられない");

        items.set(0, item("water_bucket", 1));
        items.set(1, item("bucket", 64));
        int changes = placed.changes;
        assertFalse(coolant.emptyContainer(SLOTS, 0, SLOTS, 1), "置く先が満杯");
        items.set(1, stack("iron", 1));
        assertFalse(coolant.emptyContainer(SLOTS, 0, SLOTS, 1), "置く先に別のアイテム");
        assertEquals("1 water_bucket water 1000, ", items.get(0) + " " + contents(COOLANT), "何も変わらない");
        assertEquals(changes + 1, placed.changes);
        be.items(FULL).set(0, stack("iron", 1));
        assertFalse(coolant.emptyContainer(SLOTS, 0, FULL, 0), "別のインベントリの枠が埋まっている");
        assertEquals("1 water_bucket 1 iron water 1000, ", items.get(0) + " " + be.items(FULL).get(0) + " " + contents(COOLANT), "何も変わらない");
        assertTrue(coolant.emptyContainer(SLOTS, 0, SLOTS, 0), "同じ枠の中でも替えられる");
        assertEquals("1 bucket", items.get(0).toString());

        items.set(0, item("bucket", 2));
        assertFalse(coolant.fillContainer(SLOTS, 0, SLOTS, 0), "残りのバケツと重ならない");
        assertEquals("2 bucket water 2000, ", items.get(0) + " " + contents(COOLANT));
        assertTrue(coolant.fillContainer(SLOTS, 0, SLOTS, 2));
        assertEquals("1 bucket 1 water_bucket water 1000, ", items.get(0) + " " + items.get(2) + " " + contents(COOLANT));
    }
}
