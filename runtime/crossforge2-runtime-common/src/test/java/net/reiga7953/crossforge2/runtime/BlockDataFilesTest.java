package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.ToolTier;
import net.reiga7953.crossforge2.api.registry.ToolType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockDataFilesTest {
    private final BlockDataFiles files = new BlockDataFiles(
            Map.of(Id.of("examplemod", "bell"), BlockDef.create(BlockMaterial.METAL).tool(ToolType.PICKAXE).toolTier(ToolTier.IRON)),
            Map.of("c:storage_blocks/tin", List.of(Id.of("examplemod", "bell"))),
            Map.of("c:storage_blocks/tin", List.of(Id.of("examplemod", "bell")), "c:ingots/tin", List.of(Id.of("examplemod", "tin"), Id.of("othermod", "tin"))),
            "loot_tables", "tags/blocks", "tags/items");

    @Test
    void writesLootTablesAndTags() {
        assertEquals(Set.of("c", "examplemod", "minecraft"), files.namespaces());
        assertEquals(List.of("loot_tables/blocks/bell.json"), files.list("examplemod", "loot_tables"));
        assertTrue(text("examplemod", "loot_tables/blocks/bell.json").contains("\"name\": \"examplemod:bell\""));
        assertEquals(List.of("tags/blocks/mineable/pickaxe.json", "tags/blocks/needs_iron_tool.json"), files.list("minecraft", "tags/blocks"));
        assertEquals("{\"values\": [\"examplemod:bell\"]}", text("minecraft", "tags/blocks/needs_iron_tool.json"));
    }

    @Test
    void plantsHaveNoToolUnlessItMatters() {
        assertFalse(BlockDataFiles.hasTool(BlockDef.create(BlockMaterial.PLANT)));
        assertTrue(BlockDataFiles.hasTool(BlockDef.create(BlockMaterial.PLANT).strength(1, 0)));
        assertTrue(BlockDataFiles.hasTool(BlockDef.create(BlockMaterial.PLANT).requiresTool(true)));
        assertTrue(BlockDataFiles.hasTool(BlockDef.create(BlockMaterial.WOOD).strength(0, 0)));
    }

    @Test
    void onlyPlantsAreWashedAway() {
        files.washPlantsAway(Map.of(Id.of("examplemod", "bell"), BlockDef.create(BlockMaterial.METAL)));
        assertNull(files.get("minecraft", "tags/block/washed_away_by_fluids.json"));
        files.washPlantsAway(Map.of(Id.of("examplemod", "bell"), BlockDef.create(BlockMaterial.METAL), Id.of("examplemod", "sprout"), BlockDef.create(BlockMaterial.PLANT)));
        assertEquals("{\"values\": [\"examplemod:sprout\"]}", text("minecraft", "tags/block/washed_away_by_fluids.json"));
    }

    @Test
    void writesGroupsForItemsAndBlocks() {
        assertEquals(List.of("tags/blocks/storage_blocks/tin.json"), files.list("c", "tags/blocks"));
        assertEquals(List.of("tags/items/ingots/tin.json", "tags/items/storage_blocks/tin.json"), files.list("c", "tags/items"));
        assertEquals("{\"values\": [\"examplemod:tin\", \"othermod:tin\"]}", text("c", "tags/items/ingots/tin.json"));
    }

    @Test
    void ignoresUnknownPlaces() {
        assertNull(files.get("examplemod", "loot_tables/blocks/none.json"));
        assertNull(files.get("other", "loot_tables/blocks/bell.json"));
        assertEquals(List.of(), files.list("minecraft", "tags/block"));
    }

    private String text(String namespace, String path) {
        return new String(files.get(namespace, path), StandardCharsets.UTF_8);
    }
}
