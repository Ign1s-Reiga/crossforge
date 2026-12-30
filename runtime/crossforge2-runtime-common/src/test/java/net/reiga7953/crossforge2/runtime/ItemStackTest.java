package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import org.junit.jupiter.api.Test;

import java.util.Properties;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** MOD が新しいスタックを作ること。 */
class ItemStackTest {
    private final FakeGame game = new FakeGame();
    private final CrossForgeRuntime runtime = new CrossForgeRuntime(game, true);
    private Handle<CrossItem> tool;
    private Handle<CrossItem> planks;
    private DataKey<Integer> uses;

    private void init() {
        runtime.initialize("examplemod", "2.0", ctx -> {
            Registrar r = ctx.module(Registrar.class);
            uses = r.dataKey("uses", DataType.INT, 0);
            tool = r.item("tool", ItemDef.create().durability(10));
            planks = r.vanillaItem("cf:birch_planks");
            for (String unknown : new String[] {"minecraft:birch_planks", "cf:birch_plank", "cf:ingots/iron", null}) {
                assertEquals("CF2107", assertThrows(CrossForgeException.class, () -> r.vanillaItem(unknown)).code());
            }
            assertThrows(IllegalStateException.class, () -> planks.get().stack(1), "起動中は、バニラのアイテムでも作れない");
        });
        runtime.freeze();
        ((DeferredHandle<CrossItem>) tool).bind(runtime.registeredItem(tool.id()));
    }

    @Test
    void makesANewStackEachTime() {
        init();
        CrossItemStack first = planks.get().stack(64);
        CrossItemStack second = planks.get().stack(64);
        first.set(uses, 3);
        first.shrink(60);
        assertEquals("minecraft:birch_planks 4 3", first.itemId() + " " + first.count() + " " + first.get(uses));
        assertEquals("minecraft:birch_planks 64 0", second.itemId() + " " + second.count() + " " + second.get(uses));
        assertEquals(tool.id(), tool.get().stack(1).itemId());
    }

    @Test
    void refusesCountsThatDoNotFitInOneSlot() {
        init();
        assertTrue(planks.get().stack(0).isEmpty());
        for (int count : new int[] {-1, Integer.MIN_VALUE, 65}) {
            assertThrows(IllegalArgumentException.class, () -> planks.get().stack(count));
        }
        assertThrows(IllegalArgumentException.class, () -> tool.get().stack(2));
    }

    /** 作ったスタックも、受け取った窓口と同じく、作ったイベントが終わると使えない。 */
    @Test
    void belongsToTheEventThatMadeIt() {
        init();
        CrossItemStack[] kept = new CrossItemStack[2];
        inEvent(() -> {
            kept[0] = planks.get().stack(1);
            inEvent(() -> {
                kept[1] = planks.get().stack(2);
                return kept[1];
            });
            assertEquals("CF2203", assertThrows(CrossForgeException.class, () -> kept[1].count()).code());
            assertEquals(1, kept[0].count(), "内側のイベントが終わっても、外側のものは使える");
            return planks.get().stack(3);
        });
        assertEquals("CF2203", assertThrows(CrossForgeException.class, () -> kept[0].count()).code());
        assertEquals(1, planks.get().stack(1).count(), "前のイベントの範囲を引きずらない");
    }

    private void inEvent(Supplier<CrossItemStack> handler) {
        runtime.useItem(use -> {
            assertFalse(handler.get().isEmpty());
            return UseResult.SUCCESS;
        }, null, null, Hand.MAIN_HAND, null);
    }

    @Test
    void findsTheVariantsOfOldVersions() {
        Properties old = BlockTable.read("items", Target.of("forge", "1.12.2"));
        assertEquals("minecraft:planks/2", old.getProperty("cf:birch_planks"));
        assertEquals("minecraft:planks", old.getProperty("cf:oak_planks"));
        assertEquals("", old.getProperty("cf:copper_ingot"), "1.12.2 には無い");
        assertEquals("minecraft:copper_ingot", BlockTable.read("items", Target.NEOFORGE_26_2).getProperty("cf:copper_ingot"));
        assertEquals(Id.of("minecraft", "planks/2"), Id.parse("minecraft:planks/2"));
    }
}
