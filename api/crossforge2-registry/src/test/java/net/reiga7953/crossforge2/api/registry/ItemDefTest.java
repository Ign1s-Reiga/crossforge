package net.reiga7953.crossforge2.api.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ItemDefTest {
    @Test
    void durabilityForcesSingleStack() {
        ItemDef def = ItemDef.create().maxStackSize(16).durability(128);
        assertEquals(1, def.maxStackSize());
        assertThrows(IllegalArgumentException.class, () -> def.maxStackSize(16));
        assertEquals(1, def.maxStackSize(1).maxStackSize());
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> ItemDef.create().maxStackSize(0));
        assertThrows(IllegalArgumentException.class, () -> ItemDef.create().maxStackSize(65));
        assertThrows(IllegalArgumentException.class, () -> ItemDef.create().durability(0));
    }
}
