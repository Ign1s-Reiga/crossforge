package dev.crossforge.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentDbTest {
    private final ContentDb db = new ContentDb();

    @Test
    void resolvesPerTarget() {
        assertEquals(new ContentDb.ItemRef("minecraft:planks", 0L), db.item("cf:oak_planks", "forge-1.12.2").orElseThrow());
        assertEquals(new ContentDb.ItemRef("minecraft:oak_planks", null), db.item("cf:oak_planks", "neoforge-26.2").orElseThrow());
        assertEquals("ingotIron", db.group("cf:ingots/iron", "forge-1.12.2").orElseThrow().oredict());
        assertEquals("c:ingots/iron", db.group("cf:ingots/iron", "neoforge-26.2").orElseThrow().tag());
    }

    @Test
    void distinguishesUnknownIdsFromMissingTargets() {
        assertTrue(db.item("cf:stick", "forge-1.7.10").isEmpty());
        assertTrue(db.knows("cf:stick"));
        assertFalse(db.knows("cf:no_such"));
    }

    @Test
    void everyRowCoversEveryTarget() {
        db.tables().forEach((name, table) -> table.keySet().forEach(id -> {
            for (String target : List.of("forge-1.12.2", "neoforge-26.2")) {
                assertNotNull(table.getTable(List.of(id)).getTable(List.of(target)), name + " / " + id + " / " + target);
            }
        }));
    }
}
