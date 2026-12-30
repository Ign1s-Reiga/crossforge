package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefinitionsTest {
    /** 定数に置くので、設定を足しても元の定義は変わらない。 */
    @Test
    void settingsReturnNewDefinitions() {
        SlotsDef plain = SlotsDef.create("slots", 2);
        SlotsDef changed = plain.output(1).limit(0, 5).accept(0, id -> false).connect((be, side) -> PortMode.NONE);
        assertFalse(plain.hasOutput());
        assertEquals(64, plain.limit(0));
        assertTrue(plain.isAccepted(0, Id.of("a", "b")));
        assertTrue(plain.portRule().isEmpty());
        assertTrue(changed.isOutput(1));
        assertFalse(changed.isOutput(0));
        assertEquals(5, changed.limit(0));
        assertFalse(changed.isAccepted(0, Id.of("a", "b")));
        assertTrue(changed.portRule().isPresent());

        EnergyDef energy = EnergyDef.create("energy", 100);
        EnergyDef limited = energy.maxInsert(5).maxExtract(6).connect((be, side) -> PortMode.NONE);
        assertEquals(100, energy.maxInsert());
        assertEquals(100, energy.maxExtract());
        assertTrue(energy.portRule().isEmpty());
        assertEquals("energy 100 5 6 true", limited.name() + " " + limited.capacity() + " " + limited.maxInsert() + " " + limited.maxExtract()
                + " " + limited.portRule().isPresent());

        DataField<Integer> number = DataField.of("number", DataType.INT, 0);
        assertTrue(number.isValid(-1));
        assertFalse(number.validIf(n -> n >= 0).isValid(-1));
    }

    @Test
    void rejectsBadDefinitions() {
        for (String name : new String[] {null, "", "Upper", "a-b", "a/b"}) {
            assertThrows(IllegalArgumentException.class, () -> SlotsDef.create(name, 1));
            assertThrows(IllegalArgumentException.class, () -> DataField.of(name, DataType.INT, 0));
            assertThrows(IllegalArgumentException.class, () -> EnergyDef.create(name, 1));
        }
        assertThrows(IllegalArgumentException.class, () -> SlotsDef.create("a", 0));
        assertThrows(IllegalArgumentException.class, () -> SlotsDef.create("a", 257));
        SlotsDef slots = SlotsDef.create("a", 2);
        assertThrows(IllegalArgumentException.class, () -> slots.output(2));
        assertThrows(IllegalArgumentException.class, () -> slots.limit(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> slots.limit(0, 0));
        assertThrows(IllegalArgumentException.class, () -> slots.accept(2, id -> true));
        assertThrows(IllegalArgumentException.class, () -> DataField.of("a", DataType.INT, -1).validIf(n -> n >= 0));
        assertThrows(NullPointerException.class, () -> DataField.of("a", DataType.INT, null));
        EnergyDef energy = EnergyDef.create("a", 1);
        assertThrows(IllegalArgumentException.class, () -> EnergyDef.create("a", 0));
        assertThrows(IllegalArgumentException.class, () -> energy.maxInsert(0));
        assertThrows(IllegalArgumentException.class, () -> energy.maxExtract(-1));
        assertThrows(IllegalArgumentException.class, () -> BlockEntityDef.create().energy(energy).energy(EnergyDef.create("b", 1)));
    }
}
