package net.reiga7953.crossforge.content;

import net.reiga7953.crossforge.content.ContentDb.Kind;
import org.junit.jupiter.api.Test;
import org.tomlj.TomlTable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentDbTest {
    private static final String FORGE = "forge-1.12.2";
    private static final String NEOFORGE_1211 = "neoforge-1.21.1";
    private static final String NEOFORGE = "neoforge-26.2";
    private static final Set<Kind> MATERIALS = EnumSet.of(Kind.ITEM, Kind.GROUP);

    private final ContentDb db = new ContentDb();

    @Test
    void resolvesPerTarget() {
        assertEquals(new ContentDb.ItemRef("minecraft:planks", 0L), db.item("cf:oak_planks", FORGE).orElseThrow());
        assertEquals(new ContentDb.ItemRef("minecraft:oak_planks", null), db.item("cf:oak_planks", NEOFORGE).orElseThrow());
        assertEquals(new ContentDb.GroupRef("ingotIron", null, true), db.group("cf:ingots/iron", FORGE).orElseThrow());
        assertEquals(new ContentDb.GroupRef(null, "c:ingots/iron", true), db.group("cf:ingots/iron", NEOFORGE).orElseThrow());
        assertFalse(db.group("cf:ingots/copper", FORGE).orElseThrow().vanilla());
        assertEquals("minecraft:block.note.bell", db.sound("cf:block.note_block.bell", FORGE).orElseThrow());
    }

    @Test
    void distinguishesUnknownIdsFromMissingTargets() {
        assertTrue(db.item("cf:copper_ingot", FORGE).isEmpty());
        assertTrue(db.item("cf:copper_ingot", NEOFORGE).isPresent());
        assertTrue(db.item("cf:stick", "forge-1.7.10").isEmpty());
        assertTrue(db.knows("cf:copper_ingot", MATERIALS));
        assertFalse(db.knows("cf:copper_ingot", Set.of(Kind.SOUND)));
        assertFalse(db.knows("cf:no_such", MATERIALS));
    }

    @Test
    void suggestsTheIntendedId() {
        assertEquals(Optional.of("cf:stick"), db.suggest("minecraft:stick", MATERIALS));
        assertEquals(Optional.of("cf:oak_planks"), db.suggest("minecraft:planks", MATERIALS));
        assertEquals(Optional.of("cf:ingots/iron"), db.suggest("c:ingots/iron", MATERIALS));
        assertEquals(Optional.of("cf:iron_ingot"), db.suggest("cf:iron_ignot", MATERIALS));
        assertEquals(Optional.empty(), db.suggest("cf:flux_capacitor", MATERIALS));
    }

    /** ターゲットを足したら、すべての行に列を足す。無いものは unsupported と書く。 */
    @Test
    void everyRowCoversEveryTarget() {
        db.tables().forEach((kind, table) -> table.keySet().forEach(id -> {
            TomlTable row = table.getTable(List.of(id));
            assertTrue(id.matches("cf:[a-z0-9_./]+"), id);
            assertEquals(Set.of(FORGE, NEOFORGE_1211, NEOFORGE), row.keySet(), id);
            for (String target : row.keySet()) {
                TomlTable cell = row.getTable(List.of(target));
                assertTrue(cell.contains("unsupported") || cell.keySet().stream().anyMatch(Set.of("item", "oredict", "tag", "sound")::contains),
                        kind + " / " + id + " / " + target);
            }
        }));
    }

    /** レシピの素材はアイテム、総称の順に探すので、同じ ID が両方にあると総称が使われない。 */
    @Test
    void itemsAndGroupsDoNotOverlap() {
        db.tables().get(Kind.GROUP).keySet().forEach(id -> assertFalse(db.knows(id, Set.of(Kind.ITEM)), id));
    }
}
