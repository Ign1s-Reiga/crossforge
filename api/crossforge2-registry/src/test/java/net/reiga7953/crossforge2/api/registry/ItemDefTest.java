package net.reiga7953.crossforge2.api.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemDefTest {
    @Test
    void durabilityForcesSingleStack() {
        ItemDef def = ItemDef.create().maxStackSize(16).durability(128);
        assertEquals(1, def.maxStackSize());
        assertThrows(IllegalArgumentException.class, () -> def.maxStackSize(16));
        assertEquals(1, def.maxStackSize(1).maxStackSize());
    }

    /** 耐久の無いアイテムは、いくらクラフトしても減らず、ただの消えない素材になる。 */
    @Test
    void craftingDamageNeedsDurability() {
        assertThrows(IllegalStateException.class, () -> ItemDef.create().damagedByCrafting());
        ItemDef tool = ItemDef.create().durability(8);
        assertFalse(tool.copy().isDamagedByCrafting());
        assertTrue(tool.damagedByCrafting().copy().isDamagedByCrafting());
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> ItemDef.create().maxStackSize(0));
        assertThrows(IllegalArgumentException.class, () -> ItemDef.create().maxStackSize(65));
        assertThrows(IllegalArgumentException.class, () -> ItemDef.create().durability(0));
    }
}
