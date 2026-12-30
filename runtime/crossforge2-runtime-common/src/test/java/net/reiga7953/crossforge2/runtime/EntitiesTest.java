package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.ItemPort;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.entity.CrossEffect;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.DroppedItem;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.entity.LivingUseHandler;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.FakeGame.Animal;
import net.reiga7953.crossforge2.runtime.FakeGame.Dropped;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.spi.SlotPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 生き物の並び、減った体力、落ちたアイテムの回収。アイテムは増えも減りもしない。 */
class EntitiesTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final Position MIDDLE = POS.center();
    private static final SlotsDef CHEST = SlotsDef.create("chest", 2).limit(0, 10);

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, true);
    private Entities entities;
    private Handle<CrossBlockEntityType> type;
    private final FakeBlock placed = place();
    private final CrossBlockEntity be = type.get().at(game.world, POS).get();
    private final ItemStorage chest = be.items(CHEST);

    private FakeBlock place() {
        List<Handle<CrossBlock>> block = new ArrayList<>();
        runtime.initialize("examplemod", "2.0", ctx -> {
            entities = ctx.module(Entities.class);
            block.add(ctx.module(Registrar.class).block("chest", BlockDef.create(BlockMaterial.WOOD)));
            type = ctx.module(BlockEntities.class).attach(block.get(0), BlockEntityDef.create().items(CHEST));
        });
        return game.place(block.get(0), POS);
    }

    private Animal animal(int number, double x, double y, double z) {
        Animal animal = new Animal(number, Position.of(MIDDLE.x() + x, MIDDLE.y() + y, MIDDLE.z() + z));
        game.animals.add(animal);
        return animal;
    }

    private CrossLiving living(Animal animal) {
        return entities.living(game.world, POS, 32).stream().filter(found -> found.position().equals(animal.position)).findFirst().get();
    }

    private DroppedItem item(CrossItemStack stack) {
        game.dropItem(1, MIDDLE, stack);
        return entities.droppedItems(game.world, POS, 1).get(0);
    }

    private int total() {
        int total = chest.get(0).count() + chest.get(1).count() + placed.drops.stream().mapToInt(CrossItemStack::count).sum();
        return total + game.dropped.stream().mapToInt(item -> item.stack.count()).sum();
    }

    @Test
    void listsTheNearestFirstInsideACube() {
        animal(5, 3, 0, 0);
        animal(4, 0, -4, 0);
        animal(3, 0, 0, 2);
        animal(2, 0, 2, 0);
        animal(1, 4.01, 0, 0);
        animal(6, 4, 4, 4);
        List<Position> found = entities.living(game.world, POS, 4).stream().map(CrossLiving::position).toList();
        assertEquals(List.of(2, 3, 5, 4, 6), found.stream()
                .map(position -> game.animals.stream().filter(animal -> animal.position.equals(position)).findFirst().get().uuid.getLeastSignificantBits())
                .map(Long::intValue).toList(), "同じ距離なら UUID の順。角は立方体の中");

        game.world.client = true;
        assertEquals(List.of(), entities.living(game.world, POS, 4));
        assertEquals(List.of(), entities.droppedItems(game.world, POS, 4));
        for (int radius : new int[] {0, -1, 33, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> entities.living(game.world, POS, radius));
            assertThrows(IllegalArgumentException.class, () -> entities.droppedItems(game.world, POS, radius));
        }
    }

    @Test
    void returnsOnlyTheHealthThatWasLost() {
        Animal cow = animal(1, 0, 0, 0);
        assertEquals(3, living(cow).damage(3));
        cow.onDamage = amount -> cow.health;
        assertEquals(0, living(cow).damage(3), "クリエイティブモードなど");
        cow.onDamage = amount -> cow.health - amount / 2;
        assertEquals(2, living(cow).damage(4), "耐性");
        cow.health = 1;
        cow.onDamage = amount -> 8f;
        assertEquals(0, living(cow).damage(4), "不死のトーテムで増えても、負にしない");
        cow.onDamage = amount -> 0f;
        assertEquals(8, living(cow).damage(1_000), "残っていた分だけ");
        cow.onDamage = amount -> {
            throw new AssertionError("死んだものには何もしない");
        };
        assertEquals(0, living(cow).damage(1));
        for (float amount : new float[] {0, -1, 1_001, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> living(cow).damage(amount));
        }
    }

    @Test
    void findsThePlayerAsALivingThing() {
        Animal body = animal(0, 9, 0, 0);
        CrossPlayer player = new FakeGame.Player(game.world, body.position);
        assertEquals(2, entities.living(player).damage(2));
        assertEquals(18, body.health);
    }

    /** バニラの生き物は、名前の変わったものも含めて {@code cf:} で返す。 */
    @Test
    void namesTheTypeTheSameEverywhere() {
        Animal animal = animal(1, 0, 0, 0);
        assertEquals("cf:cow", living(animal).typeId().toString());
        animal.typeId = Id.parse("minecraft:not_in_the_table");
        assertEquals("cf:not_in_the_table", living(animal).typeId().toString());
        animal.typeId = Id.parse("othermod:cow");
        assertEquals("othermod:cow", living(animal).typeId().toString());
    }

    @Test
    void handsTheItemUsedOnTheLivingToItsHandler() {
        CrossPlayer player = new FakeGame.Player(game.world, MIDDLE);
        Animal cow = animal(1, 0, 0, 0);
        List<String> calls = new ArrayList<>();
        List<Handle<CrossItem>> items = new ArrayList<>();
        runtime.initialize("usemod", "2.0", ctx -> {
            items.add(ctx.module(Registrar.class).item("net", ItemDef.create()));
            Entities uses = ctx.module(Entities.class);
            uses.onItemUse(items.get(0), use -> {
                calls.add(use.target().typeId() + " " + use.stack().itemId() + " " + use.hand() + " " + use.isClientWorld());
                return UseResult.SUCCESS;
            });
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> uses.onItemUse(items.get(0), use -> UseResult.PASS)).code());
            assertThrows(NullPointerException.class, () -> uses.onItemUse(items.get(0), null));
        });
        CrossItemStack net = game.create(items.get(0).id(), 1).get();
        assertEquals(UseResult.SUCCESS, runtime.useItemOnLiving(player, cow, net, Hand.OFF_HAND, game.world));
        assertEquals(UseResult.PASS, runtime.useItemOnLiving(player, cow, stack("iron", 1), Hand.MAIN_HAND, game.world));
        assertEquals(List.of("cf:cow usemod:net OFF_HAND false"), calls);
        runtime.freeze();
        assertEquals("CF2101", assertThrows(CrossForgeException.class, () -> entities.onItemUse(items.get(0), use -> UseResult.PASS)).code());
    }

    @Test
    void handsVanillaItemsOnlyToHandlersOfOurMobs() {
        CrossPlayer player = new FakeGame.Player(game.world, MIDDLE);
        Animal mob = animal(1, 0, 0, 0);
        List<String> calls = new ArrayList<>();
        List<Handle<CrossItem>> own = new ArrayList<>();
        // 2 つの MOD が同じバニラのアイテムを使っても、起動が止まらない
        for (String mod : List.of("onemod", "twomod")) {
            runtime.initialize(mod, "2.0", ctx -> {
                own.add(ctx.module(Registrar.class).item("whistle", ItemDef.create()));
                LivingUseHandler handler = use -> {
                    calls.add(mod);
                    return mod.equals("onemod") ? UseResult.PASS : UseResult.SUCCESS;
                };
                ctx.module(Entities.class).onItemUse(ctx.module(Registrar.class).vanillaItem("cf:birch_planks"), handler);
                ctx.module(Entities.class).onItemUse(own.get(own.size() - 1), handler);
            });
        }
        CrossItemStack planks = game.create(Id.parse("minecraft:birch_planks"), 1).get();
        assertEquals(UseResult.SUCCESS, runtime.useVanillaItemOnMob(player, mob, planks, Hand.MAIN_HAND, game.world));
        assertEquals(List.of("onemod", "twomod"), calls);
        // MOD のアイテムは、アイテムの側からも届く。2 回にしない
        assertEquals(UseResult.PASS, runtime.useVanillaItemOnMob(player, mob, game.create(own.get(1).id(), 1).get(), Hand.MAIN_HAND, game.world));
        assertEquals(List.of("onemod", "twomod"), calls);
    }

    @Test
    void remembersTheLivingAttackerAndBurns() {
        Animal cow = animal(1, 0, 0, 0);
        Animal zombie = animal(2, 1, 0, 0);
        CrossLiving living = living(cow);
        assertEquals(cow.uuid, living.uuid());
        assertEquals(Optional.empty(), living.attacker());
        cow.attacker = zombie;
        assertEquals(zombie.uuid, living.attacker().orElseThrow().uuid());
        zombie.health = 0;
        assertEquals(Optional.empty(), living.attacker(), "死んだ相手は返さない");

        living.ignite(60);
        cow.health = 0;
        living.ignite(1);
        assertEquals(60, cow.fire);
        assertThrows(IllegalArgumentException.class, () -> living.ignite(0));
        assertThrows(IllegalArgumentException.class, () -> living.ignite(61));
    }

    @Test
    void healsAndGivesEffectsToTheLiving() {
        Animal cow = animal(1, 0, 0, 0);
        CrossEffect speed = entities.vanillaEffect("cf:speed").get();
        CrossLiving living = living(cow);
        cow.health = 5;
        living.heal(3);
        assertEquals(8, cow.health);
        living.addEffect(speed, 1, 1);
        living.addEffect(speed, 72_000, 10);
        assertEquals(List.of("minecraft:speed 1 0", "minecraft:speed 72000 9"), cow.effects);
        cow.health = 0;
        living.heal(3);
        living.addEffect(speed, 1, 1);
        assertEquals(0, cow.health, "死んだものは生き返らない");
        assertEquals(2, cow.effects.size());

        for (float amount : new float[] {0, -1, 1_001, Float.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> living.heal(amount));
        }
        for (int[] bad : new int[][] {{0, 1}, {72_001, 1}, {1, 0}, {1, 11}}) {
            assertThrows(IllegalArgumentException.class, () -> living.addEffect(speed, bad[0], bad[1]));
        }
        assertThrows(IllegalArgumentException.class, () -> living.addEffect(speed::id, 1, 1), "MOD が作った種類は受けない");
        for (String unknown : new String[] {"cf:slow_falling", "minecraft:speed", "speed", null}) {
            assertEquals("CF2107", assertThrows(CrossForgeException.class, () -> entities.vanillaEffect(unknown)).code());
        }
    }

    @Test
    void callsEachLivingPlayerAtItsOwnInterval() {
        List<String> calls = new ArrayList<>();
        List<CrossPlayer> kept = new ArrayList<>();
        entities.onPlayerInterval(20, (world, player) -> {
            calls.add("20 " + player.uuid().getLeastSignificantBits() + " " + world.isClient());
            kept.add(player);
        });
        entities.onPlayerInterval(1_200, (world, player) -> calls.add("1200"));
        Animal body = animal(0, 0, 0, 0);
        CrossPlayer player = new FakeGame.Player(game.world, body.position);
        for (int age = 0; age < 20; age++) {
            runtime.playerTick(game.world, player, age);
        }
        assertEquals(List.of(), calls);
        runtime.playerTick(game.world, player, 20);
        assertEquals(List.of("20 0 false"), calls);
        assertEquals("CF2203", assertThrows(CrossForgeException.class, () -> kept.get(0).uuid()).code());
        body.health = 0;
        runtime.playerTick(game.world, player, 40);
        assertEquals(1, calls.size(), "死んでいる間は呼ばない");
        body.health = 1;
        runtime.playerTick(game.world, player, 1_200);
        assertEquals(List.of("20 0 false", "20 0 false", "1200"), calls);

        for (int ticks : new int[] {19, 1_201}) {
            assertThrows(IllegalArgumentException.class, () -> entities.onPlayerInterval(ticks, (world, who) -> { }));
        }
        runtime.freeze();
        assertEquals("CF2101", assertThrows(CrossForgeException.class, () -> entities.onPlayerInterval(20, (world, who) -> { })).code());
    }

    /** 移った先の地形を読み込む間、1.21.1 までは、体の経過 tick が止まったまま、プレイヤーの tick だけが来る。 */
    @Test
    void callsOnceWhileTheBodyStandsStill() {
        List<String> calls = new ArrayList<>();
        assertFalse(runtime.hasPlayerIntervals());
        entities.onPlayerInterval(20, (world, player) -> calls.add("20 " + player.uuid().getLeastSignificantBits()));
        entities.onPlayerInterval(40, (world, player) -> calls.add("40 " + player.uuid().getLeastSignificantBits()));
        assertTrue(runtime.hasPlayerIntervals());
        FakeGame.Player stuck = new FakeGame.Player(game.world, animal(0, 0, 0, 0).position);
        FakeGame.Player moving = new FakeGame.Player(game.world, animal(1, 0, 0, 0).position);
        moving.uuid = new UUID(0, 1);
        for (int tick = 0; tick < 5; tick++) {
            runtime.playerTick(game.world, stuck, 20);
            runtime.playerTick(game.world, moving, 38 + tick);
        }
        assertEquals(List.of("20 0", "20 1", "40 1"), calls);
        runtime.playerTick(game.world, stuck, 40);
        assertEquals(List.of("20 0", "40 0"), calls.subList(3, calls.size()), "動きだしたら、また呼ぶ");
        // 次のサーバーに同じ人が入っても、前の値は残っていない
        runtime.forgetPlayers();
        runtime.playerTick(game.world, stuck, 40);
        assertEquals(7, calls.size());
    }

    @Test
    void dropsAtTheBlock() {
        chest.set(1, stack("iron", 8));
        assertEquals(3, chest.drop(1, 3));
        assertEquals(5, chest.drop(1, 64));
        assertEquals(0, chest.drop(1, 1));
        assertEquals("[3 iron, 5 iron]", placed.drops.toString());
        assertTrue(chest.get(1).isEmpty());
    }

    @Test
    void collectsAsMuchAsFits() {
        DroppedItem item = item(stack("iron", 64));
        assertEquals(5, item.moveTo(chest, 5, id -> true));
        assertEquals(59, item.stack().count());
        assertEquals(0, item.moveTo(chest, 64, id -> id.path().equals("gold")));
        chest.set(1, stack("gold", 1));
        assertEquals(5, item.moveTo(chest, 64, id -> true), "枠 0 の残り");
        assertEquals(1, game.dropped.size());
        chest.set(1, stack("gold", 0));
        assertEquals(54, item.moveTo(chest, 64, id -> true));
        assertEquals(List.of(), game.dropped, "空になったら消す");
        assertEquals("10 iron, 54 iron", chest.get(0) + ", " + chest.get(1));
        assertTrue(item.stack().isEmpty());
        assertEquals(0, item.moveTo(chest, 64, id -> true));
    }

    @Test
    void ignoresAnItemSomeoneElseTook() {
        DroppedItem item = item(stack("iron", 8));
        // バニラは、拾わせたあとの実体のスタックを、拾った数だけ残すことがある
        game.dropped.clear();
        assertTrue(item.stack().isEmpty());
        assertEquals(0, item.moveTo(chest, 64, id -> true));
        assertTrue(chest.get(0).isEmpty());
    }

    @Test
    void nothingGoesIntoADroppedItem() {
        chest.set(0, stack("iron", 5));
        DroppedItem item = item(stack("iron", 8));
        assertEquals(0, chest.moveTo(item, 64, id -> true));
        assertEquals(0, item.moveTo(item, 64, id -> true));
        assertEquals("5 iron, 8 iron", chest.get(0) + ", " + item.stack());
    }

    /** 試したとおりに受け取らない相手や、途中で実体を消す相手でも、合計は変わらない。 */
    @Test
    void keepsTheTotalWithAnUnreliableNeighbor() {
        Random random = new Random(7953);
        for (int round = 0; round < 2_000; round++) {
            game.dropped.clear();
            placed.drops.clear();
            chest.set(0, stack("iron", 0));
            chest.set(1, stack("iron", 0));
            DroppedItem item = item(stack("iron", 1 + random.nextInt(64)));
            Dropped host = game.dropped.get(0);
            int before = total();
            int[] taken = new int[1];
            boolean[] gone = new boolean[1];
            placed.neighbors.put(Direction.UP, new SlotPort() {
                @Override
                public int size() {
                    return 3;
                }

                @Override
                public CrossItemStack get(int slot) {
                    return stack("iron", 0);
                }

                @Override
                public int limit(int slot, CrossItemStack stack) {
                    return 64;
                }

                @Override
                public int insert(int slot, CrossItemStack stack, boolean simulate) {
                    int accepted = random.nextInt(stack.count() + 1);
                    if (!simulate) {
                        taken[0] += accepted;
                        if (random.nextInt(4) == 0) {
                            // 実体ごと消えると、中に残っていた分はほかの人のもの
                            taken[0] += host.exists() ? host.stack.count() : 0;
                            game.dropped.remove(host);
                            gone[0] = true;
                        }
                    }
                    return accepted;
                }

                @Override
                public int extract(int slot, int count, boolean simulate) {
                    return 0;
                }

                @Override
                public void committed() {
                }
            });
            ItemPort neighbor = be.itemPort(Direction.UP).get();
            int moved = item.moveTo(neighbor, 1 + random.nextInt(64), id -> true);
            assertTrue(moved <= taken[0]);
            assertEquals(before, total() + taken[0], "round " + round);
            assertTrue(game.dropped.stream().noneMatch(left -> left.stack.isEmpty()), "空の実体を残さない");
            assertTrue(gone[0] || game.dropped.stream().allMatch(left -> left == host), "断られた分は、元の実体に残る");
        }
    }
}
