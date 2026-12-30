package net.reiga7953.crossforge2.api.recipe;

import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecipeDefinitionsTest {
    @Test
    void copiesAreIndependent() {
        RecipeKindDef def = RecipeKindDef.create().integer("energy", 1, 1000, 20);
        RecipeKindDef copy = def.copy();
        def.items(2, 3).integer("heat", -5, 5, 0);
        assertEquals("1 1 [energy]", copy.maxInputs() + " " + copy.maxOutputs() + " " + copy.integers());
        assertEquals("2 3 [energy, heat]", def.maxInputs() + " " + def.maxOutputs() + " " + def.integers());
        assertEquals("-5 5 0", def.min("heat") + " " + def.max("heat") + " " + def.defaultValue("heat"));
        assertThrows(UnsupportedOperationException.class, () -> def.integers().clear());
    }

    @Test
    void rejectsImpossibleDefinitions() {
        for (String name : new String[] {null, "", "Energy", "a.b", "type", "duration", "results", "fluid_results", "energy"}) {
            assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().integer("energy", 0, 1, 0).integer(name, 0, 1, 0), String.valueOf(name));
        }
        assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().integer("a", 1, 5, 0));
        assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().integer("a", 1, 5, 6));
        assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().items(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> RecipeKindDef.create().fluids(1, -1));
        SlotsDef slots = SlotsDef.create("slots", 2);
        assertEquals(List.of(slots), MachineIo.of(slots).slots());
        assertEquals(List.of(), MachineIo.of().slots());
        assertThrows(IllegalArgumentException.class, () -> MachineIo.of(slots, slots));
        assertEquals(Set.of(), RecipeKindDef.create().integers());
    }
}
