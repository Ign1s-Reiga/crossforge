package net.reiga7953.crossforge2.api.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlockDefTest {
    @Test
    void acceptsZeroAndRejectsInvalidStrength() {
        BlockDef def = BlockDef.create(BlockMaterial.DIRT).strength(0, 0);
        assertEquals(0, def.hardness());
        for (float invalid : new float[] {-1, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> def.strength(invalid, 1));
            assertThrows(IllegalArgumentException.class, () -> def.strength(1, invalid));
        }
    }
}
