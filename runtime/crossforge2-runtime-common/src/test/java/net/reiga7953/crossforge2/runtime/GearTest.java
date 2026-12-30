package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.gear.Gear;
import net.reiga7953.crossforge2.api.gear.GearDef;
import net.reiga7953.crossforge2.api.gear.GearStats;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.registry.ToolTier;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.FakeGame.Animal;
import net.reiga7953.crossforge2.runtime.FakeGame.Player;
import net.reiga7953.crossforge2.runtime.FakeGame.Stack;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;
import net.reiga7953.crossforge2.spi.RecipeBackend;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.UnaryOperator;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 性能がデータで決まる道具と武器の、減り方、処理の呼び出し、読めない値の扱い。 */
class GearTest {
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    private static final CrossBlockState STONE = SimpleBlockState.foreign(Id.parse("minecraft:stone"), Map.of());

    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, false);
    private final Player player = new Player(game.world, POS.center());
    private final Animal cow = new Animal(1, POS.center());
    /** 呼ばれた処理と、そのときの残り。 */
    private final List<String> calls = new ArrayList<>();
    private UnaryOperator<CrossItemStack> changed = drop -> drop;
    private Gear gear;
    private Recipes recipes;
    private DataKey<Integer> value;
    private final Stack pickaxe = create("pickaxe");
    private final Stack sword = new Stack(Id.of("examplemod", "sword"), 1, "");

    private Stack create(String name) {
        runtime.initialize("examplemod", "2.0", ctx -> {
            gear = ctx.module(Gear.class);
            recipes = ctx.module(Recipes.class);
            value = ctx.module(Registrar.class).dataKey("value", DataType.INT, 3);
            for (GearDef def : List.of(GearDef.tool(ToolType.PICKAXE), GearDef.sword())) {
                Handle<CrossItem> made = gear.gear(def.toolType().isPresent() ? "pickaxe" : "sword", ItemDef.create(), def.stats(this::stats)
                        .onHit(hit -> calls.add("hit " + gear.usesLeft(hit.stack()).getAsInt() + " " + hit.target().typeId()))
                        .onMined(mined -> calls.add("mined " + gear.usesLeft(mined.stack()).getAsInt() + " " + mined.position() + " " + mined.state().block()))
                        .changeDrops((context, drop) -> changed.apply(drop)));
                assertEquals("examplemod", made.id().namespace());
            }
        });
        return new Stack(Id.of("examplemod", name), 1, "");
    }

    /** 正の値なら、その回数だけ使える。 */
    private Optional<GearStats> stats(CrossItemStack stack) {
        int found = stack.get(value);
        switch (found) {
            case 0: return Optional.empty();
            case -1: return null;
            case -2: throw new IllegalStateException("値 " + stack);
            default: return Optional.of(GearStats.create(found).miningSpeed(5.5f).tier(ToolTier.IRON).attackDamage(4.5f).attackSpeed(1.2f));
        }
    }

    private GearCore core(Stack stack) {
        return game.gears.get(stack.itemId());
    }

    private int left(Stack stack) {
        return gear.usesLeft(stack).getAsInt();
    }

    @Test
    void readsTheStatsFromTheStack() {
        GearState state = core(pickaxe).state(pickaxe);
        assertEquals("true 3 5.5 2 3.5", state.valid() + " " + state.uses() + " " + state.miningSpeed() + " " + state.harvestLevel() + " " + state.attackDamage());
        assertEquals(-2.8, state.attackSpeed(), 1e-6);
        pickaxe.set(value, 100);
        assertEquals(100, core(pickaxe).state(pickaxe).uses());
        assertEquals(2, game.itemDefs.get(pickaxe.itemId()).durability(), "ゲームには、耐久のあるアイテムとして登録する");
        assertEquals(1, game.itemDefs.get(pickaxe.itemId()).maxStackSize());
    }

    /** 残り 0 のスタックは、ゲームが消すか、読み込みを断る。 */
    @Test
    void keepsTheDamageBelowTheMaximum() {
        GearState state = new GearState(true, 3, 1, 0, 0, 0);
        assertEquals(List.of(0, 0, 2, 3, 3, 3), List.of(-1L, 0L, 2L, 3L, 4L, Long.MAX_VALUE).stream().map(state::clamp).toList());
        assertEquals(4, state.maxDamage(0));
        assertTrue(state.works(2));
        assertFalse(state.works(3));

        GearState unreadable = GearState.UNUSABLE;
        for (int damage : new int[] {0, 1, 500}) {
            assertFalse(unreadable.works(damage));
            assertEquals(damage, unreadable.clamp(damage), "減った耐久は変えない");
            assertTrue(unreadable.maxDamage(damage) > damage);
        }
    }

    @Test
    void wearsOutWithoutBreaking() {
        assertFalse(core(pickaxe).wear(pickaxe, 0));
        assertFalse(core(pickaxe).wear(pickaxe, 2));
        assertTrue(core(pickaxe).wear(pickaxe, Integer.MAX_VALUE));
        assertEquals("3 0 1", pickaxe.damage + " " + left(pickaxe) + " " + pickaxe.count());
        assertFalse(core(pickaxe).wear(pickaxe, 1), "使い切ったのは、前の 1 回");
        assertEquals(1, gear.repair(pickaxe, 1));
        assertEquals(2, gear.repair(pickaxe, Integer.MAX_VALUE));
        assertEquals(0, gear.repair(pickaxe, 5), "新品");
        assertFalse(core(pickaxe).wear(pickaxe, Integer.MIN_VALUE));
        assertEquals(0, pickaxe.damage);
        assertThrows(IllegalArgumentException.class, () -> gear.repair(pickaxe, -1));

        // コマンドで作った範囲の外の値と、式を直して最大が減ったもの
        pickaxe.damage = 1_000;
        assertEquals(0, left(pickaxe));
        assertEquals(2, gear.repair(pickaxe, 2));
        assertEquals(1, pickaxe.damage);
        pickaxe.damage = -5;
        assertEquals(3, left(pickaxe));

        assertEquals(OptionalInt.empty(), gear.usesLeft(stack("iron", 1)));
        assertEquals(0, gear.repair(stack("iron", 1), 1));
    }

    @Test
    void losesDurabilityLikeVanilla() {
        pickaxe.set(value, 100);
        sword.set(value, 100);
        for (Stack tool : List.of(pickaxe, sword)) {
            core(tool).mined(tool, player, game.world, POS, STONE, false);
            int mined = tool.damage;
            core(tool).mined(tool, player, game.world, POS, STONE, true);
            assertEquals(mined, tool.damage, "固さ 0");
            core(tool).hit(tool, player, cow, game.world, true);
            assertEquals(mined, tool.damage, "クリエイティブモード");
            core(tool).hit(tool, player, cow, game.world, false);
            assertEquals(tool == pickaxe ? "1 3" : "2 3", mined + " " + tool.damage);
        }
        assertEquals(List.of("mined 99 " + POS + " minecraft:stone", "mined 99 " + POS + " minecraft:stone", "hit 99 cf:cow", "hit 97 cf:cow"), calls.subList(0, 4),
                "耐久の減らない回も、処理は呼ぶ");
        assertEquals(8, calls.size());
    }

    @Test
    void doesNothingOnceUsedUp() {
        pickaxe.damage = 2;
        core(pickaxe).mined(pickaxe, player, game.world, POS, STONE, false);
        assertEquals(List.of("mined 0 " + POS + " minecraft:stone"), calls, "最後の 1 回も呼ぶ");
        core(pickaxe).mined(pickaxe, player, game.world, POS, STONE, false);
        core(pickaxe).hit(pickaxe, player, cow, game.world, false);
        assertEquals(1, calls.size());
        assertEquals(3, pickaxe.damage);

        changed = drop -> stack("gold", 1);
        CrossItemStack drop = stack("iron", 1);
        assertEquals(drop, core(pickaxe).drop(pickaxe, game.world, POS, STONE, drop));
        pickaxe.damage = 2;
        assertEquals("1 gold", core(pickaxe).drop(pickaxe, game.world, POS, STONE, drop).toString());
    }

    @Test
    void changesOnlyToWhatFitsInOneSlot() {
        CrossItemStack drop = stack("iron", 3);
        assertEquals("3 iron", change(drop, given -> given));
        assertEquals("-", change(drop, given -> stack("gold", 0)), "落とさない");
        assertEquals("16 pearl", change(drop, given -> stack("pearl", 16)));
        assertEquals(List.of(), game.warnings);
        assertEquals("3 iron", change(drop, given -> stack("pearl", 17)));
        assertEquals("3 iron", change(drop, given -> {
            given.shrink(2);
            return null;
        }));
        change(drop, given -> null);
        assertEquals(2, game.warnings.size(), "同じ警告は 1 回だけ");
        assertTrue(game.warnings.stream().allMatch(warning -> warning.contains("CF2206") && warning.contains("examplemod:pickaxe")), game.warnings.toString());
        assertThrows(IllegalStateException.class, () -> change(drop, given -> {
            throw new IllegalStateException();
        }), "処理の例外は、そのまま出す");
    }

    private String change(CrossItemStack drop, UnaryOperator<CrossItemStack> with) {
        changed = with;
        return core(pickaxe).drop(pickaxe, game.world, POS, STONE, drop).toString();
    }

    @Test
    void treatsUnreadableStatsAsUnusable() {
        pickaxe.damage = 2;
        // 0 は空、-1 は null、-2 は例外、ほかは GearStats の範囲の外
        for (int unreadable : new int[] {0, -1, -2, -2, -3, 32_001, Integer.MIN_VALUE}) {
            pickaxe.set(value, unreadable);
            assertFalse(core(pickaxe).state(pickaxe).valid());
            assertEquals(0, left(pickaxe));
            assertFalse(core(pickaxe).wear(pickaxe, 1));
            assertEquals(0, gear.repair(pickaxe, 1));
            core(pickaxe).hit(pickaxe, player, cow, game.world, false);
            core(pickaxe).mined(pickaxe, player, game.world, POS, STONE, false);
            assertEquals(2, pickaxe.damage);
        }
        assertEquals(List.of(), calls);
        assertEquals(3, game.warnings.size(), "空は正しい答え。値が違っても、同じ所の例外は 1 回だけ: " + game.warnings);
        pickaxe.set(value, 3);
        assertEquals(1, left(pickaxe));
    }

    @Test
    void readsColorsWithoutFailing() {
        ItemDef def = ItemDef.create();
        assertEquals(0, runtime.colors(def, pickaxe).length);
        def.colors(stack -> Arrays.asList(0x112233, -1, stack.get(value)));
        assertArrayEquals(new int[] {0x112233, 0xFFFFFF, 3}, runtime.colors(def.copy(), pickaxe));
        def.colors(stack -> null);
        assertEquals(0, runtime.colors(def, pickaxe).length);
        def.colors(stack -> Arrays.asList(1, null));
        assertEquals(0, runtime.colors(def, pickaxe).length);
        assertTrue(game.warnings.stream().allMatch(warning -> warning.contains("CF2206")) && !game.warnings.isEmpty(), game.warnings.toString());
    }

    @Test
    void refusesDefinitionsThatSetTheDurability() {
        CrossForgeRuntime other = new CrossForgeRuntime(new FakeGame(), true);
        other.initialize("othermod", "2.0", ctx -> {
            Gear g = ctx.module(Gear.class);
            GearDef ready = GearDef.sword().stats(stack -> Optional.empty());
            for (ItemDef item : List.of(ItemDef.create().durability(5), ItemDef.create().durability(5).damagedByCrafting(), ItemDef.create().maxStackSize(16))) {
                assertEquals("CF2110", assertThrows(CrossForgeException.class, () -> g.gear("bad", item, ready)).code());
            }
            assertEquals("CF2110", assertThrows(CrossForgeException.class, () -> g.gear("bad", ItemDef.create(), GearDef.sword())).code());
            g.gear("good", ItemDef.create().maxStackSize(1), ready);
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> ctx.module(Registrar.class).item("good", ItemDef.create())).code());
        });
        assertThrows(IllegalArgumentException.class, () -> GearStats.create(0));
        assertThrows(IllegalArgumentException.class, () -> GearStats.create(32_001));
        assertThrows(IllegalArgumentException.class, () -> GearStats.create(1).miningSpeed(Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> GearStats.create(1).attackDamage(1_001));
        assertThrows(IllegalArgumentException.class, () -> GearStats.create(1).attackSpeed(0));
    }

    /** 使う定義が無ければ、ゲームの読み込みに何も足さない。 */
    @Test
    void addsTheDropFilesOnlyWhenNeeded() {
        assertEquals(List.of("loot_modifiers/gear_drops.json"), modifiers(runtime));
        CrossForgeRuntime other = new CrossForgeRuntime(new FakeGame(), false);
        other.initialize("othermod", "2.0", ctx -> ctx.module(Gear.class).gear("plain", ItemDef.create(), GearDef.sword().stats(stack -> Optional.empty())));
        assertEquals(List.of(), modifiers(other));
    }

    private static List<String> modifiers(CrossForgeRuntime runtime) {
        return runtime.dataFiles(Map.of(), "loot_table", "tags/block", "tags/item").list("crossforge2", "loot_modifiers");
    }

    @Test
    void smeltsTheWholeStack() {
        game.smelting.put(Id.parse("test:raw"), new RecipeBackend.Smelting(Id.parse("test:raw"), stack("iron", 2), 200));
        game.smelting.put(Id.parse("test:hot"), new RecipeBackend.Smelting(Id.parse("test:hot"), stack("pearl", 1), 200));
        assertEquals("2 iron", recipes.smeltingResult(game.world, stack("raw", 1)).get().toString());
        assertEquals("64 iron", recipes.smeltingResult(game.world, stack("raw", 32)).get().toString());
        assertTrue(recipes.smeltingResult(game.world, stack("raw", 33)).isEmpty(), "1 つの枠に収まらない");
        assertEquals("16 pearl", recipes.smeltingResult(game.world, stack("hot", 16)).get().toString());
        assertTrue(recipes.smeltingResult(game.world, stack("hot", 17)).isEmpty());
        assertTrue(recipes.smeltingResult(game.world, stack("iron", 1)).isEmpty());
        assertTrue(recipes.smeltingResult(game.world, stack("raw", 0)).isEmpty());
        game.world.client = true;
        assertTrue(recipes.smeltingResult(game.world, stack("raw", 1)).isEmpty());
    }
}
