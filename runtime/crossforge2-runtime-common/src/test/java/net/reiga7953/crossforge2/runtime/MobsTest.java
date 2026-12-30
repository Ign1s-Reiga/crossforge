package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.mob.CrossMob;
import net.reiga7953.crossforge2.api.mob.CrossMobType;
import net.reiga7953.crossforge2.api.mob.MobBehavior;
import net.reiga7953.crossforge2.api.mob.MobDef;
import net.reiga7953.crossforge2.api.mob.MobRide;
import net.reiga7953.crossforge2.api.mob.MobStage;
import net.reiga7953.crossforge2.api.mob.Mobs;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeMob;
import net.reiga7953.crossforge2.runtime.FakeGame.Save;
import net.reiga7953.crossforge2.spi.MobCore.Motion;
import net.reiga7953.crossforge2.spi.MobCore.Order;
import net.reiga7953.crossforge2.spi.MobCore.RideInput;
import net.reiga7953.crossforge2.spi.MobFactory;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 独自の生き物の登録、保存、送る値、呼ばれる順。モデルと湧きの一覧は、テストのリソースの META-INF/crossforge/ にある。 */
class MobsTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final DataField<String> STRAIN = DataField.of("strain", DataType.STRING, "flint").validIf(value -> !value.equals("bad")).synced();
    private static final DataField<Integer> LEVEL = DataField.of("level", DataType.INT, 3).synced();
    private static final DataField<Boolean> SECRET = DataField.of("secret", DataType.BOOL, false);
    private static final Id FOWL = Id.of("mobtest", "fowl");

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private final List<String> log = new ArrayList<>();
    private Mobs mobs;
    private Entities entities;
    private Handle<CrossMobType> fowl;

    private MobDef def() {
        return MobDef.create().size(0.5, 0.9).health(6).food("cf:wheat_seeds").data(LEVEL, STRAIN, SECRET).texturedBy(STRAIN)
                .sounds("cf:entity.chicken.ambient", "cf:entity.chicken.hurt", "cf:entity.chicken.death")
                .onSpawn(mob -> log.add("spawn")).onServerTick(mob -> log.add("tick"))
                .onBreed((first, second, child) -> log.add("breed " + first.get(LEVEL) + " " + second.get(LEVEL) + " " + child.get(LEVEL)));
    }

    private FakeMob start() {
        runtime.initialize("mobtest", "2.0", ctx -> {
            mobs = ctx.module(Mobs.class);
            entities = ctx.module(Entities.class);
            fowl = mobs.mob("fowl", def());
        });
        return game.add(game.new FakeMob(FOWL, POS.center()));
    }

    private CrossMob open(FakeMob mob) {
        return mobs.of(living(mob)).orElseThrow();
    }

    private CrossLiving living(FakeMob mob) {
        return entities.living(game.world, POS, 4).stream().filter(found -> found.typeId().equals(FOWL) && found.position().equals(mob.body.position)).findFirst().orElseThrow();
    }

    private static CrossForgeException refused(MobDef def) {
        return refused("mobtest", "fowl", def);
    }

    private static CrossForgeException refused(String modId, String path, MobDef def) {
        return assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(new FakeGame(), false)
                .initialize(modId, "2.0", ctx -> ctx.module(Mobs.class).mob(path, def)));
    }

    @Test
    void refusesDefinitionsThatCannotWork() {
        DataField<Integer> other = DataField.of("level", DataType.INT, 0);
        for (MobDef def : List.of(MobDef.create().size(0.05, 1), MobDef.create().size(1, 8.1), MobDef.create().health(0.5), MobDef.create().health(1_025),
                MobDef.create().speed(-0.1), MobDef.create().speed(Double.NaN), MobDef.create().data(LEVEL, other),
                MobDef.create().data(SECRET.keptOnItem()), MobDef.create().texturedBy(STRAIN),
                MobDef.create().data(DataField.of("name", DataType.STRING, "x")).texturedBy(DataField.of("name", DataType.STRING, "x")),
                MobDef.create().data(DataField.of("long", DataType.STRING, "x".repeat(65)).synced()),
                MobDef.create().food("cf:no_such_item"), MobDef.create().food("minecraft:stick"),
                MobDef.create().sounds("cf:entity.chicken.ambient", "cf:entity.chicken.hurt", "cf:no.such.sound"))) {
            assertEquals("CF2109", refused(def).code());
        }
        assertEquals("CF2109", refused("mobtest", "without_model", MobDef.create()).code());
        assertEquals("CF2109", refused("mobtest", "broken", MobDef.create()).code());
        assertEquals("CF2109", refused("mobtest", "broken2", MobDef.create()).code());
        assertEquals("CF2109", assertThrows(CrossForgeException.class, () -> new CrossForgeRuntime(new FakeGame(), false)
                .initialize("mobspawntest", "2.0", ctx -> { })).code(), "登録の無い生き物を指す湧き");
    }

    @Test
    void handsTheDefinitionToTheBackend() {
        start();
        MobFactory factory = game.mobTypes.get(FOWL);
        assertEquals(Set.of(Id.parse("minecraft:wheat_seeds")), factory.food());
        assertEquals("minecraft:entity.chicken.hurt", factory.sound(MobFactory.Sound.HURT).orElseThrow().toString());
        assertEquals(List.of(new MobFactory.Spawn("plains", 8, 2, 4, 1)), factory.spawns(), "後の版の行は読み飛ばす");
        assertEquals(0.3f, factory.shadow());
    }

    @Test
    void mobsWithoutFoodAreNotTempted() {
        runtime.initialize("mobtest", "2.0", ctx -> ctx.module(Mobs.class).mob("fowl", MobDef.create().behaviors(MobBehavior.TEMPT, MobBehavior.WANDER)));
        assertEquals(List.of(MobBehavior.WANDER), game.mobTypes.get(FOWL).behaviors());
    }

    @Test
    void preparesOnlyThoseThatAppearedNaturally() {
        FakeMob mob = start();
        mob.core.serverTick();
        mob.core.serverTick();
        assertEquals(List.of("spawn", "tick", "tick"), log);

        log.clear();
        game.put(POS, SimpleBlockState.foreign(FakeGame.AIR, Map.of()));
        assertTrue(mobs.spawn(game.world, fowl.get(), POS.center(), made -> {
            made.set(LEVEL, 7);
            made.setAge(-5);
        }));
        FakeMob made = game.mobs.get(1);
        made.core.serverTick();
        assertEquals(List.of("tick"), log);
        assertEquals("1:75:flint", made.core.synced());
        assertEquals(-5, made.age);
        assertFalse(mobs.spawn(game.world, fowl.get(), Position.of(9, 9, 9), made2 -> log.add("never")), "読み込まれていない場所");
        assertThrows(IllegalArgumentException.class, () -> mobs.spawn(game.world, fowl.get(), Position.of(Double.NaN, 0, 0), made2 -> { }));
        assertEquals(List.of("tick"), log);

        log.clear();
        FakeMob child = game.new FakeMob(FOWL, POS.center());
        child.core.born(made.core, mob.core);
        child.core.serverTick();
        assertEquals(List.of("breed 7 3 3", "tick"), log);
    }

    @Test
    void stopsWhenAHandlerRemovesTheMob() {
        runtime.initialize("mobtest", "2.0", ctx -> ctx.module(Mobs.class).mob("fowl", def().onSpawn(CrossMob::remove)));
        FakeMob mob = game.add(game.new FakeMob(FOWL, POS.center()));
        mob.core.serverTick();
        assertEquals(List.of(), log);
        assertEquals(List.of(), game.mobs);
    }

    @Test
    void sendsOnlyTheChangesOfSyncedValues() {
        FakeMob mob = start();
        CrossMob open = open(mob);
        open.set(STRAIN, "clay");
        open.set(STRAIN, "clay");
        open.set(SECRET, true);
        assertEquals(1, mob.sends);
        assertThrows(IllegalArgumentException.class, () -> open.set(STRAIN, "x".repeat(65)));
        open.set(STRAIN, "x".repeat(64));
        assertEquals("CF2204", assertThrows(CrossForgeException.class, () -> open.get(DataField.of("level", DataType.INT, 3))).code());
    }

    /** クライアントに届くのは、サーバーが送った文字列。どう壊れていても、初めの画像になる。 */
    @Test
    void picksTheTextureFromWhatArrived() {
        FakeMob mob = start();
        MobFactory factory = game.mobTypes.get(FOWL);
        open(mob).set(STRAIN, "clay");
        assertEquals("mobtest:textures/entity/fowl/clay.png", factory.texture(mob.core.synced()).toString());
        for (String broken : List.of("", ":", "1", "1:", "1:34:cl", "1:3999:clay", "1:3-4:clay", "1:3x:clay", "99999999999:clay", "1:33:bad", "1:34:none")) {
            assertEquals("mobtest:textures/entity/fowl/flint.png", factory.texture(broken).toString(), broken);
        }
    }

    @Test
    void keepsItsValuesWhenSaved() {
        FakeMob mob = start();
        mob.core.serverTick();
        CrossMob open = open(mob);
        open.set(STRAIN, "clay");
        open.set(LEVEL, 9);
        open.set(SECRET, true);
        Save save = new Save();
        mob.core.save(save.writer());
        assertEquals(Set.of("-ready", "level", "strain", "secret"), save.names());

        log.clear();
        FakeMob loaded = game.add(game.new FakeMob(FOWL, Position.of(1, 1, 1)));
        loaded.core.load(save);
        loaded.core.serverTick();
        assertEquals(List.of("tick"), log, "最初の設定は、もうしない");
        assertEquals("1:94:clay", loaded.core.synced());
        assertEquals(1, loaded.sends);
        assertTrue(open(loaded).get(SECRET));

        loaded.core.load(new Save().with("strain", "bad").with("level", 1L << 40).with("-ready", 1L));
        assertEquals("1:35:flint", loaded.core.synced());
        assertEquals(1, game.warnings.size());
        assertTrue(game.warnings.get(0).contains("CF2402"));
    }

    private static final DataField<Integer> STAGE = DataField.of("stage", DataType.INT, 1).synced();
    private static final MobStage SMALL = new MobStage(0.5, 10);
    private static final MobStage LARGE = new MobStage(2, 70);

    @Test
    void refusesStagesThatCannotWork() {
        for (MobDef def : List.of(MobDef.create().data(STAGE).stages(STAGE),
                MobDef.create().data(STAGE).stages(STAGE, SMALL),
                MobDef.create().data(STAGE).stages(STAGE, SMALL, new MobStage(0.1, 10)),
                MobDef.create().data(STAGE).size(0.9, 4).stages(STAGE, SMALL, new MobStage(2.1, 10)),
                MobDef.create().data(STAGE).stages(STAGE, SMALL, new MobStage(Double.NaN, 10)),
                MobDef.create().data(STAGE).stages(STAGE, SMALL, new MobStage(1, 0.9)),
                MobDef.create().data(STAGE).stages(STAGE, SMALL, new MobStage(1, 1_025)))) {
            CrossForgeException problem = refused(def);
            assertEquals("CF2113", problem.code());
            assertTrue(problem.getMessage().contains("mobtest:fowl"), problem.getMessage());
        }
        assertTrue(refused(MobDef.create().data(STAGE).stages(STAGE, SMALL, new MobStage(1, 0))).getMessage().contains("段 1"));
        DataField<Integer> hidden = DataField.of("stage", DataType.INT, 0);
        assertEquals("CF2113", refused(MobDef.create().data(hidden).stages(hidden, SMALL)).code());
        assertEquals("CF2204", refused(MobDef.create().stages(STAGE, SMALL, LARGE)).code());
    }

    private FakeMob staged() {
        runtime.initialize("mobtest", "2.0", ctx -> {
            mobs = ctx.module(Mobs.class);
            entities = ctx.module(Entities.class);
            fowl = mobs.mob("fowl", MobDef.create().size(1, 1.5).data(LEVEL, STAGE).stages(STAGE, SMALL, new MobStage(1, 30), LARGE)
                    .onDrops(mob -> mob.drop(stack("iron", mob.get(STAGE) + 1))));
        });
        return game.add(game.new FakeMob(FOWL, POS.center()));
    }

    @Test
    void changesTheBodyWithTheStage() {
        FakeMob mob = staged();
        MobFactory factory = game.mobTypes.get(FOWL);
        assertEquals(30, factory.health());
        CrossMob open = open(mob);
        open.set(STAGE, 2);
        assertEquals(70, mob.body.maxHealth);
        assertEquals(20, mob.body.health, "増やすのは MOD");
        open.set(STAGE, 0);
        assertEquals(10, mob.body.health);
        assertEquals(2, mob.sends);
        assertThrows(IllegalArgumentException.class, () -> open.set(STAGE, 3));
        assertThrows(IllegalArgumentException.class, () -> open.set(STAGE, -1));
        assertEquals(new MobFactory.Body(0.5, 0.75, 0.5, 0), factory.body(mob.core.synced()));
        for (String broken : List.of("", "1:3", "1:31:3", "1:32:-1", "1:3" + "20:99999999999999999999")) {
            assertEquals(new MobFactory.Body(1, 1.5, 1, 0), factory.body(broken), broken);
        }

        mob.room = 2;
        assertTrue(open.hasRoom(1));
        assertFalse(open.hasRoom(2));
        mob.age = -1;
        assertTrue(open.hasRoom(2), "子は半分");
        assertThrows(IllegalArgumentException.class, () -> open.hasRoom(3));

        FakeMob loaded = game.new FakeMob(FOWL, POS.center());
        loaded.core.load(new Save().with("level", 3L).with("stage", 2L));
        assertEquals(70, loaded.body.maxHealth);
        loaded.core.load(new Save().with("level", 3L).with("stage", 9L));
        assertEquals("1:31:1", loaded.core.synced());
        assertEquals(30, loaded.body.maxHealth);
        assertTrue(game.warnings.get(0).contains("CF2402"));
    }

    @Test
    void walksWhereItIsTold() {
        FakeMob mob = start();
        CrossMob open = open(mob);
        assertFalse(mob.core.order().active());
        open.walkTo(Position.of(1, 2, 3), 1.2);
        assertEquals(new Order(true, Optional.of(Position.of(1, 2, 3)), 1.2), mob.core.order());
        for (double speed : new double[] {-0.1, 4.1, Double.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> open.walkTo(Position.of(0, 0, 0), speed));
        }
        assertThrows(IllegalArgumentException.class, () -> open.walkTo(Position.of(0, Double.NaN, 0), 1));
        open.stay();
        assertEquals(new Order(true, Optional.empty(), 0), mob.core.order());
        open.roam();
        assertFalse(mob.core.order().active());
    }

    @Test
    void refusesRidesThatCannotWork() {
        for (MobRide ride : List.of(new MobRide(-0.1, 0.3, 0.6), new MobRide(8.1, 0.3, 0.6), new MobRide(1, Double.NaN, 0.6), new MobRide(1, 1.1, 0.6), new MobRide(1, 0.3, 1.1))) {
            assertEquals("CF2113", refused(MobDef.create().rideable(ride)).code(), ride.toString());
        }
        FakeMob mob = start();
        assertFalse(open(mob).mount(new FakeGame.Player(game.world, POS.center())), "rideable を使わない生き物");
        assertTrue(mob.core.move(STANDING, Optional.of(new RideInput(true, 0, 0))).isEmpty());
    }

    private static final Motion STANDING = new Motion(Position.of(0, 64, 0), 0, 0, 0, 0, true, false, false);
    private static final Motion FLYING = new Motion(Position.of(0, 64, 0), 0, 0, 0, 0, false, false, false);

    @Test
    void carriesOneRiderUntilItLands() {
        runtime.initialize("mobtest", "2.0", ctx -> {
            mobs = ctx.module(Mobs.class);
            entities = ctx.module(Entities.class);
            fowl = mobs.mob("fowl", MobDef.create().size(1, 1.5).data(LEVEL, STAGE).stages(STAGE, SMALL, new MobStage(1, 30), LARGE).rideable(new MobRide(1.2, 0.3, 0.6)));
        });
        FakeMob mob = game.add(game.new FakeMob(FOWL, POS.center()));
        assertEquals(2.4, game.mobTypes.get(FOWL).body("1:31:2").seat());
        CrossMob open = open(mob);
        FakeGame.Player player = new FakeGame.Player(game.world, POS.center());
        mob.age = -1;
        assertFalse(open.mount(player), "子");
        mob.age = 0;
        mob.room = 1.6;
        assertFalse(open.mount(player), "頭が入らない");
        mob.room = 8;
        assertTrue(open.mount(player));
        assertFalse(open.mount(new FakeGame.Player(game.world, POS.center())), "ほかの人が乗っている");
        assertEquals(player.uuid(), open.rider().orElseThrow().uuid());

        open.roam();
        RideInput up = new RideInput(true, 0, -45);
        assertTrue(mob.core.move(STANDING, Optional.of(up)).orElseThrow().vy() > 0);
        assertTrue(mob.core.order().active(), "乗っている間は、自分で動かない");
        mob.core.serverTick();
        assertEquals(0, mob.softened);

        // 空中で降りる
        mob.rider = null;
        mob.falling = player;
        for (int i = 0; i < 300; i++) {
            assertTrue(mob.core.move(FLYING, Optional.empty()).orElseThrow().vy() < 0);
            mob.core.serverTick();
        }
        assertEquals(200, mob.softened);
        assertTrue(mob.core.order().active());
        assertTrue(mob.core.move(STANDING, Optional.empty()).isEmpty());
        assertFalse(mob.core.order().active(), "着地したら戻る");
        assertTrue(mob.core.move(FLYING, Optional.empty()).isEmpty());

        mob.rider = player;
        mob.core.move(FLYING, Optional.of(up));
        mob.body.health = 0;
        assertTrue(mob.core.move(FLYING, Optional.of(up)).orElseThrow().vy() < 0, "倒れたら、操れない");
    }

    /** 降りる途中でチャンクが外れて、読み直されたとき。 */
    @Test
    void loadedInTheAirGlidesDown() {
        runtime.initialize("mobtest", "2.0", ctx -> ctx.module(Mobs.class).mob("fowl", MobDef.create().rideable(new MobRide(1.2, 0.3, 0.6))));
        FakeMob flyer = game.new FakeMob(FOWL, POS.center());
        Motion falling = new Motion(Position.of(0, 64, 0), 0, -3, 0, 0, false, false, false);
        assertTrue(flyer.core.move(FLYING, Optional.empty()).isEmpty(), "重力が無ければ、浮いたまま");
        assertEquals(-0.25, flyer.core.move(falling, Optional.empty()).orElseThrow().vy());
        assertTrue(flyer.core.move(STANDING, Optional.empty()).isEmpty());
        assertTrue(flyer.core.move(falling, Optional.empty()).isEmpty(), "着地したあとは、ふつうに落ちる");
    }

    /** 1 段上がるときは飛ばずに跳び、着いたら歩きに戻る。 */
    @Test
    void hopsOverOneBlock() {
        runtime.initialize("mobtest", "2.0", ctx -> ctx.module(Mobs.class).mob("fowl", MobDef.create().rideable(new MobRide(1.2, 0.3, 0.6))));
        FakeMob mob = game.new FakeMob(FOWL, POS.center());
        Optional<RideInput> ahead = Optional.of(new RideInput(true, 0, 0));
        assertEquals(0.42, mob.core.move(new Motion(Position.of(0, 64, 0), 0, 0, 0, 0, true, false, true), ahead).orElseThrow().vy());
        Motion rising = new Motion(Position.of(0, 64.42, 0), 0, 0.42, 0.3, 0, false, false, false);
        assertEquals(0.3332, mob.core.move(rising, ahead).orElseThrow().vy(), 1e-9);
        mob.core.move(STANDING, ahead);
        assertTrue(mob.core.move(rising, ahead).orElseThrow().vy() > 0.38, "飛んでいる");
    }

    @Test
    void farTargetsAreReachedInSteps() {
        Position from = Position.of(1, 2, 3);
        for (Position near : List.of(from, Position.of(13, 2, 3))) {
            assertEquals(near, Order.step(from, near));
        }
        assertEquals(Position.of(1, 2, 15), Order.step(from, Position.of(1, 2, 99)));
    }

    @Test
    void strikesAndDropsOnce() {
        FakeMob mob = staged();
        FakeGame.Animal cow = new FakeGame.Animal(1, POS.center());
        game.animals.add(cow);
        CrossMob open = open(mob);
        CrossLiving target = entities.living(game.world, POS, 4).stream().filter(found -> found.uuid().equals(cow.uuid)).findFirst().orElseThrow();
        assertTrue(open.canAttack(target));
        mob.hidden.add(cow);
        assertFalse(open.canAttack(target));
        assertEquals(4, open.strike(target, 4));
        assertEquals(mob.body.uuid, target.attacker().orElseThrow().uuid());
        assertThrows(IllegalArgumentException.class, () -> open.strike(target, 0));
        assertEquals(16, open.strike(target, 1_000));
        assertEquals(0, open.strike(target, 1));
        mob.hidden.clear();
        assertFalse(open.canAttack(target), "死んだ相手");

        mob.body.health = 0;
        mob.core.dropped();
        assertEquals(List.of(2), mob.drops.stream().map(CrossItemStack::count).toList());
    }

    @Test
    void appearsOnTheGroundOfItsHabitats() {
        runtime.initialize("mobhabitattest", "2.0", ctx -> List.of("fowl", "plain").forEach(name -> ctx.module(Mobs.class).mob(name, MobDef.create())));
        MobFactory plain = game.mobTypes.get(Id.of("mobhabitattest", "plain"));
        assertEquals(List.of(new MobFactory.Spawn("mountains", 2, 1, 1, 4), new MobFactory.Spawn("snowy", 2, 1, 1, 9)),
                plain.spawns().stream().sorted(Comparator.comparing(MobFactory.Spawn::habitat)).toList());
        for (String ground : List.of("grass_block", "stone", "snow_block", "ice", "packed_ice", "oak_planks", "sand")) {
            Id id = Id.of("minecraft", ground);
            assertEquals(!ground.equals("oak_planks") && !ground.equals("sand"), plain.maySpawn(id, 9, bound -> 0), ground);
            assertEquals(ground.equals("grass_block"), game.mobTypes.get(Id.of("mobhabitattest", "fowl")).maySpawn(id, 9, bound -> 1), ground);
        }
        Id stone = Id.of("minecraft", "stone");
        assertFalse(plain.maySpawn(stone, 8, bound -> 0));
        int[] appeared = new int[1];
        for (int i = 0; i < 90; i++) {
            int at = i;
            appeared[0] += plain.maySpawn(stone, 15, bound -> at % bound) ? 1 : 0;
        }
        assertEquals(10, appeared[0], "まれさは、大きいほう");
    }

    @Test
    void opensOnlyLivingMobsOfItsOwn() {
        FakeMob mob = start();
        CrossMob open = open(mob);
        assertEquals("mobtest:fowl", open.type().id().toString());
        open.drop(stack("iron", 3));
        open.drop(stack("iron", 0));
        assertEquals(List.of(3), mob.drops.stream().map(drop -> drop.count()).toList());
        CrossLiving living = living(mob);
        mob.body.health = 0;
        assertTrue(mobs.of(living).isEmpty());
        game.animals.add(new FakeGame.Animal(1, POS.center()));
        assertTrue(mobs.of(entities.living(game.world, POS, 4).stream().filter(found -> found.health() > 0).findFirst().orElseThrow()).isEmpty());
        game.world.client = true;
        assertFalse(mobs.spawn(game.world, fowl.get(), POS.center(), made -> { }));
    }
}
