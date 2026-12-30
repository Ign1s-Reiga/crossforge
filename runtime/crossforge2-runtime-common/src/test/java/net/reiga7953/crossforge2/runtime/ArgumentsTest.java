package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.world.Position;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 窓口の引数の検査と、アイテムの説明。 */
class ArgumentsTest {
    private static final Position ORIGIN = Position.of(0, 0, 0);

    private static void rejects(Runnable... calls) {
        for (int i = 0; i < calls.length; i++) {
            assertThrows(IllegalArgumentException.class, calls[i]::run, i + " 番目");
        }
    }

    @Test
    void acceptsTheEdgesAndRejectsTheRest() {
        Arguments.sight(0);
        Arguments.sight(256);
        Arguments.speed(3.9, -3.9, 0);
        Arguments.position(Position.of(3e7, -1e300, 0));
        Arguments.dust(ORIGIN, 0, 1, 0);
        Arguments.dust(ORIGIN, 0xFFFFFF, 16, 8);
        assertTrue(Arguments.isLava(Id.of("minecraft", "lava")));
        assertFalse(Arguments.isLava(Id.of("minecraft", "water")));
        rejects(() -> Arguments.sight(-0.1), () -> Arguments.sight(256.1), () -> Arguments.sight(Double.NaN),
                () -> Arguments.speed(0, 3.91, 0), () -> Arguments.speed(0, 0, Double.NaN), () -> Arguments.speed(Double.NEGATIVE_INFINITY, 0, 0),
                () -> Arguments.position(Position.of(0, Double.NaN, 0)), () -> Arguments.position(Position.of(Double.POSITIVE_INFINITY, 0, 0)),
                () -> Arguments.dust(ORIGIN, -1, 1, 0), () -> Arguments.dust(ORIGIN, 0x1000000, 1, 0), () -> Arguments.dust(ORIGIN, 0, 0, 0),
                () -> Arguments.dust(ORIGIN, 0, 17, 0), () -> Arguments.dust(ORIGIN, 0, 1, 8.1), () -> Arguments.dust(ORIGIN, 0, 1, Double.NaN),
                () -> Arguments.isLava(Id.of("minecraft", "flowing_water")), () -> Arguments.isLava(Id.of("cf", "water")));
    }

    @Test
    void textsTakeStringsAndIntegers() {
        assertEquals(List.of("a", 1, 2L), new TranslatedText("key", List.of("a", 1, 2L)).args());
        rejects(() -> new TranslatedText("", List.of()), () -> new TranslatedText("key", List.of(1.5)), () -> new TranslatedText("key", List.of(true)));
        assertThrows(NullPointerException.class, () -> new TranslatedText("key", Arrays.asList("a", null)));
    }

    @Test
    void showsTheLinesInOrderAndSkipsNull() {
        FakeGame game = new FakeGame();
        CrossForgeRuntime runtime = new CrossForgeRuntime(game, true);
        ItemDef def = ItemDef.create().tooltip("tooltip.b", stack -> List.of(stack.count()))
                .tooltip("tooltip.none", stack -> stack.count() > 3 ? List.of() : null).tooltip("tooltip.a", stack -> List.of("x", 2L)).copy();
        assertEquals(List.of(new TranslatedText("tooltip.b", List.of(3)), new TranslatedText("tooltip.a", List.of("x", 2L))),
                runtime.tooltip(def, FakeGame.stack("iron", 3)));
        assertEquals(3, runtime.tooltip(def, FakeGame.stack("iron", 4)).size());
        rejects(() -> def.tooltip("tooltip.a", stack -> List.of()));
        assertThrows(IllegalArgumentException.class, () -> runtime.tooltip(ItemDef.create().tooltip("t", stack -> List.of(1.5)), FakeGame.stack("iron", 1)));
    }
}
