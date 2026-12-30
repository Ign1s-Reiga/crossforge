package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.entity.LivingKind;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.Equipment;
import net.reiga7953.crossforge2.api.equipment.EquipmentBonus;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.FakeGame.Animal;
import net.reiga7953.crossforge2.runtime.FakeGame.Player;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 装備の力の合計、続けて掘れるかの判定、処理の呼び出し。 */
class EquipmentTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final CrossBlockState STONE = SimpleBlockState.foreign(Id.parse("minecraft:stone"), Map.of());

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private final Player player = new Player(game.world, POS.center());
    private final CrossItemStack sword = FakeGame.stack("sword", 1);
    private final CrossItemStack pickaxe = FakeGame.stack("pickaxe", 1);
    private final CrossItemStack helmet = FakeGame.stack("helmet", 1);
    private Equipment equipment;

    EquipmentTest() {
        for (EquipmentKind kind : EquipmentKind.values()) {
            game.equipmentKinds.put(kind.name().toLowerCase(java.util.Locale.ROOT), kind);
        }
    }

    private void start(Consumer<Equipment> mod) {
        runtime.initialize("examplemod", "2.0", ctx -> {
            equipment = ctx.module(Equipment.class);
            mod.accept(equipment);
        });
        runtime.freeze();
    }

    /** 使う MOD が無ければ、ゲームのイベントを 1 つも聞かない。 */
    @Test
    void listensOnlyToWhatIsUsed() {
        start(found -> { });
        assertNull(game.equipmentNeeds);
        assertThrows(CrossForgeException.class, () -> equipment.onStrike(strike -> { }), "締め切ったあとは登録できない");

        FakeGame other = new FakeGame();
        CrossForgeRuntime second = new CrossForgeRuntime(other, false);
        second.initialize("examplemod", "2.0", ctx -> ctx.module(Equipment.class).tooltip("line", stack -> null));
        second.freeze();
        assertEquals(Set.of(EquipmentEvent.TOOLTIP), other.equipmentNeeds);
    }

    @Test
    void rejectsAmountsOutOfRange() {
        for (double amount : new double[] {1_000.1, -1_001, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new EquipmentBonus(BonusKind.ARMOR, amount), () -> "" + amount);
        }
        assertEquals(-1_000, new EquipmentBonus(BonusKind.ARMOR, -1_000).amount());
    }

    @Test
    void addsTheBonusesOfEveryModInTheRightPlace() {
        start(found -> {
            found.bonuses(stack -> List.of(new EquipmentBonus(BonusKind.ATTACK_DAMAGE, 2), new EquipmentBonus(BonusKind.MINING_SPEED, 0.5)));
            found.bonuses(stack -> List.of(new EquipmentBonus(BonusKind.ATTACK_DAMAGE, 1.5), new EquipmentBonus(BonusKind.ARMOR, 1), new EquipmentBonus(BonusKind.ARMOR, -1)));
        });
        assertEquals(Map.of(BonusKind.ATTACK_DAMAGE, 3.5), game.equipment.bonuses(EquipmentSlot.MAIN_HAND, sword));
        assertEquals(Map.of(), game.equipment.bonuses(EquipmentSlot.HEAD, sword), "頭に載せた剣");
        assertEquals(Map.of(), game.equipment.bonuses(EquipmentSlot.MAIN_HAND, helmet), "手に持った防具");
        assertEquals(Map.of(BonusKind.ATTACK_DAMAGE, 3.5), game.equipment.bonuses(EquipmentSlot.HEAD, helmet));
        assertEquals(Map.of(), game.equipment.bonuses(EquipmentSlot.MAIN_HAND, FakeGame.stack("bow", 1)), "種類の無い物");
        assertEquals(Map.of(), game.equipment.bonuses(EquipmentSlot.MAIN_HAND, FakeGame.stack("sword", 0)), "空");
        assertEquals(12, game.equipment.miningSpeed(pickaxe, 8));
    }

    @Test
    void neverReversesTheMiningSpeed() {
        start(found -> found.bonuses(stack -> List.of(new EquipmentBonus(BonusKind.MINING_SPEED, -5))));
        assertEquals(0, game.equipment.miningSpeed(pickaxe, 8));
    }

    /** データは、コマンドや改造したクライアントから、どんな値でも来る。 */
    @Test
    void treatsUnreadableStacksAsHavingNoPower() {
        List<Function<CrossItemStack, List<EquipmentBonus>>> broken = List.of(
                stack -> null,
                stack -> Arrays.asList((EquipmentBonus) null),
                stack -> {
                    throw new IllegalStateException("値");
                });
        start(found -> {
            broken.forEach(found::bonuses);
            found.bonuses(stack -> List.of(new EquipmentBonus(BonusKind.ARMOR, 3)));
            found.tooltip("bad", stack -> List.of(1.5));
            found.tooltip("none", stack -> null);
            found.tooltip("good", stack -> List.of(stack.count(), "a"));
        });
        for (int i = 0; i < 2; i++) {
            assertEquals(Map.of(BonusKind.ARMOR, 3.0), game.equipment.bonuses(EquipmentSlot.HEAD, helmet));
            assertEquals(List.of(new TranslatedText("good", List.of(1, "a"))), runtime.equipmentTooltip(helmet));
        }
        assertEquals(4, game.warnings.size(), game.warnings.toString());
        assertTrue(game.warnings.stream().allMatch(warning -> warning.contains("CF2206") && warning.contains("test:helmet")), game.warnings.toString());
    }

    @Test
    void neverReportsMoreDamageThanTheHealth() {
        List<Float> dealt = new ArrayList<>();
        start(found -> found.onStrike(strike -> dealt.add(strike.damage())));
        Animal cow = new Animal(1, POS.center());
        game.equipment.strike(player, sword, cow, 7);
        cow.health = 1;
        game.equipment.strike(player, sword, cow, 7);
        game.equipment.strike(player, sword, cow, 0);
        cow.health = 0;
        game.equipment.strike(player, sword, cow, 7);
        assertEquals(List.of(7f, 1f), dealt);
    }

    private final class Host implements EquipmentBackend.BreakHost {
        boolean creative;
        int uses = 10;
        final List<BlockPosition> mined = new ArrayList<>();

        @Override
        public boolean isCreative() {
            return creative;
        }

        @Override
        public int usesLeft() {
            return uses;
        }

        /** ゲームと同じく、この中でも壊れる直前の通知が来る。 */
        @Override
        public boolean mine(BlockPosition position) {
            game.equipment.breaking(player, pickaxe, game.world, position, STONE, this);
            mined.add(position);
            uses--;
            return true;
        }
    }

    @Test
    void minesOtherBlocksOnlyWhereThePlayerMay() {
        BlockPosition next = BlockPosition.of(1, 0, 0);
        BlockPosition kept = BlockPosition.of(0, 1, 0);
        BlockPosition air = BlockPosition.of(0, 0, 1);
        BlockPosition edge = BlockPosition.of(16, -16, 16);
        BlockPosition far = BlockPosition.of(0, 17, 0);
        BlockPosition unloaded = BlockPosition.of(0, 0, 2);
        for (BlockPosition at : List.of(POS, next, kept, edge, far)) {
            game.put(at, STONE);
        }
        game.put(air, SimpleBlockState.foreign(FakeGame.AIR, Map.of()));
        player.kept.add(kept);
        List<Boolean> results = new ArrayList<>();
        int[] calls = {0};
        start(found -> found.onBreaking(breaking -> {
            calls[0]++;
            for (BlockPosition at : List.of(POS, kept, air, far, unloaded, next, edge)) {
                results.add(breaking.mineAlso(at));
            }
        }));
        Host host = new Host();
        game.equipment.breaking(player, pickaxe, game.world, POS, STONE, host);
        assertEquals(List.of(false, false, false, false, false, true, true), results);
        assertEquals(List.of(next, edge), host.mined);
        assertEquals(1, calls[0], "続けて掘ったブロックでは呼ばれない");

        results.clear();
        host.creative = true;
        game.equipment.breaking(player, pickaxe, game.world, POS, STONE, host);
        assertTrue(!results.contains(true), "クリエイティブモード: " + results);
        assertEquals(2, calls[0], "終わったら、また呼ばれる");
    }

    /** 元のブロックの分の耐久を残す。剣は 1 つで 2 減る。 */
    @Test
    void neverBreaksTheTool() {
        BlockPosition next = BlockPosition.of(1, 0, 0);
        game.put(next, STONE);
        List<Boolean> results = new ArrayList<>();
        start(found -> found.onBreaking(breaking -> results.add(breaking.mineAlso(next))));
        Host host = new Host();
        for (int uses : new int[] {1, 2}) {
            host.uses = uses;
            game.equipment.breaking(player, pickaxe, game.world, POS, STONE, host);
        }
        for (int uses : new int[] {3, 4}) {
            host.uses = uses;
            game.equipment.breaking(player, sword, game.world, POS, STONE, host);
        }
        assertEquals(List.of(false, true, false, true), results);
    }

    @Test
    void passesOnTheKill() {
        List<String> calls = new ArrayList<>();
        start(found -> found.onKill(kill -> {
            kill.gatherDrops();
            kill.addExperience(5);
            assertThrows(IllegalArgumentException.class, () -> kill.addExperience(0));
            assertThrows(IllegalArgumentException.class, () -> kill.addExperience(1_001));
        }));
        game.equipment.kill(player, sword, new Animal(1, POS.center()), new EquipmentBackend.KillHost() {
            @Override
            public void gatherDrops() {
                calls.add("gather");
            }

            @Override
            public void addExperience(int points) {
                calls.add("experience " + points);
            }
        });
        assertEquals(List.of("gather", "experience 5"), calls);
    }

    /** 乱数は敵で決まり、ほかの MOD が引いた回数では変わらない。装備は写しを渡す。 */
    @Test
    void decidesTheSpawnByTheEnemy() {
        List<String> calls = new ArrayList<>();
        List<Integer> drawn = new ArrayList<>();
        CrossItemStack worn = FakeGame.stack("helmet", 1);
        start(found -> {
            for (int i = 0; i < 2; i++) {
                found.onHostileSpawn(spawn -> {
                    drawn.add(spawn.random().nextInt(1_000));
                    spawn.setEquipment(EquipmentSlot.MAIN_HAND, spawn.equipment(EquipmentSlot.HEAD), true);
                });
            }
            found.onHostileSpawn(spawn -> {
                spawn.addBonus(new EquipmentBonus(BonusKind.MAX_HEALTH, 20));
                assertThrows(IllegalArgumentException.class, () -> spawn.addBonus(new EquipmentBonus(BonusKind.MINING_SPEED, 1)));
                spawn.setName("entity.examplemod.elder");
            });
        });
        Animal zombie = new Animal(7, POS.center());
        zombie.kind = LivingKind.HOSTILE;
        game.equipment.spawn(zombie, game.world, new EquipmentBackend.SpawnHost() {
            @Override
            public CrossItemStack equipment(EquipmentSlot slot) {
                return worn;
            }

            @Override
            public void setEquipment(EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops) {
                calls.add(slot + " " + stack + " " + alwaysDrops + " " + (stack == worn));
            }

            @Override
            public void addBonus(BonusKind kind, double amount) {
                calls.add(kind + " " + amount);
            }

            @Override
            public void setName(String key) {
                calls.add(key);
            }
        });
        int first = new Random(7).nextInt(1_000);
        assertEquals(List.of(first, first), drawn);
        assertEquals(List.of("MAIN_HAND 1 helmet true false", "MAIN_HAND 1 helmet true false", "MAX_HEALTH 20.0", "entity.examplemod.elder"), calls);
    }
}
