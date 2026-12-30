package net.reiga7953.crossforge.content;

import net.reiga7953.crossforge.content.ContentDb.Kind;
import net.reiga7953.crossforge.project.Targets;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentDbTest {
    private static final String FORGE_1122 = "forge-1.12.2";
    private static final String FORGE_1165 = "forge-1.16.5";
    private static final String FORGE_1192 = "forge-1.19.2";
    private static final String FORGE_1194 = "forge-1.19.4";
    private static final String NEOFORGE_1211 = "neoforge-1.21.1";
    private static final String NEOFORGE = "neoforge-26.2";
    private static final Set<Kind> MATERIALS = EnumSet.of(Kind.ITEM, Kind.GROUP);

    private final ContentDb db = new ContentDb();

    @Test
    void resolvesPerTarget() {
        assertEquals(new ContentDb.ItemRef("minecraft:oak_planks", null), db.item("cf:oak_planks", NEOFORGE).orElseThrow());
        assertEquals(new ContentDb.ItemRef("minecraft:oak_planks", null), db.item("cf:oak_planks", NEOFORGE_1211).orElseThrow());
        assertEquals(new ContentDb.GroupRef("c:ingots/iron", true), db.group("cf:ingots/iron", NEOFORGE).orElseThrow());
        assertEquals(new ContentDb.GroupRef("forge:ingots/iron", true), db.group("cf:ingots/iron", FORGE_1192).orElseThrow());
        assertEquals(new ContentDb.GroupRef("minecraft:logs", true), db.group("cf:logs", FORGE_1192).orElseThrow());
        assertEquals(new ContentDb.ItemRef("minecraft:grass", null), db.item("cf:short_grass", FORGE_1194).orElseThrow());
        assertEquals(new ContentDb.ItemRef("minecraft:grass_path", null), db.item("cf:dirt_path", FORGE_1165).orElseThrow());
        assertTrue(db.item("cf:copper_ingot", FORGE_1165).isEmpty());
        assertTrue(db.group("cf:crops/cactus", FORGE_1192).isEmpty());
        assertEquals("minecraft:block.note_block.bell", db.sound("cf:block.note_block.bell", NEOFORGE_1211).orElseThrow());
    }

    /** 1.12.2 は、種類をメタデータ値で分け、総称を鉱石辞書で表す。 */
    @Test
    void resolvesMetadataAndOreNames() {
        assertEquals(new ContentDb.ItemRef("minecraft:planks", 0L), db.item("cf:oak_planks", FORGE_1122).orElseThrow());
        assertEquals(new ContentDb.ItemRef("minecraft:stick", null), db.item("cf:stick", FORGE_1122).orElseThrow());
        assertEquals("minecraft:planks", db.item("cf:oak_planks", FORGE_1122).orElseThrow().id());
        assertEquals("minecraft:planks/2", db.item("cf:birch_planks", FORGE_1122).orElseThrow().id());
        assertEquals(new ContentDb.GroupRef("treeLeaves", true), db.group("cf:leaves", FORGE_1122).orElseThrow());
        assertEquals(new ContentDb.GroupRef("ingotCopper", false), db.group("cf:ingots/copper", FORGE_1122).orElseThrow());
        assertEquals("ore:ingotcopper", db.group("cf:ingots/copper", FORGE_1122).orElseThrow().id());
        assertTrue(db.item("cf:copper_ingot", FORGE_1122).isEmpty());
        // 1.17 で足された原石のほかは、どの行にも鉱石辞書の名前がある。無ければ例外になる
        db.tables().get(Kind.GROUP).keySet().forEach(id -> assertEquals(!id.startsWith("cf:raw_materials/"), db.template(id, FORGE_1122).isPresent(), id));
        assertTrue(db.group("cf:raw_materials/iron", "forge-1.16.5").isEmpty());
        assertEquals(new ContentDb.GroupRef("forge:raw_materials/iron", true), db.group("cf:raw_materials/iron", "forge-1.17.1").orElseThrow());
        assertEquals(new ContentDb.GroupRef("forge:ingots/copper", true), db.group("cf:ingots/copper", "forge-1.18").orElseThrow());
        assertEquals(new ContentDb.GroupRef("forge:raw_materials/iron", true), db.group("cf:raw_materials/iron", "neoforge-1.20.4").orElseThrow());
        assertEquals(new ContentDb.GroupRef("c:raw_materials/iron", true), db.group("cf:raw_materials/iron", "forge-1.21.1").orElseThrow());
    }

    /** 表に無い材料も、初めの部分が載っていれば規則で直す。材料ごとの行が先。 */
    @Test
    void resolvesMaterialsByFamily() {
        assertEquals(new ContentDb.GroupRef("c:ingots/tin", false), db.group("cf:ingots/tin", NEOFORGE).orElseThrow());
        assertEquals(new ContentDb.GroupRef("forge:ingots/tin", false), db.group("cf:ingots/tin", FORGE_1194).orElseThrow());
        assertEquals(new ContentDb.GroupRef("ingotTin", false), db.group("cf:ingots/tin", FORGE_1122).orElseThrow());
        assertEquals(new ContentDb.GroupRef("dustRedAlloy", false), db.group("cf:dusts/red_alloy", FORGE_1122).orElseThrow());
        assertEquals(new ContentDb.GroupRef("c:ores/tin", false), db.group("cf:ores/tin", NEOFORGE_1211).orElseThrow());
        assertEquals(new ContentDb.GroupRef("forge:ores/tin", false), db.group("cf:ores/tin", "forge-1.21.1").orElseThrow());
        assertEquals(new ContentDb.GroupRef("forge:ingots/tin", false), db.group("cf:ingots/tin", "neoforge-1.20.1").orElseThrow());
        assertEquals(new ContentDb.GroupRef("stickWood", true), db.group("cf:rods/wooden", FORGE_1122).orElseThrow());
        assertTrue(db.group("cf:storage_blocks/slime", FORGE_1192).isEmpty(), "使えないと書いた行は、規則で補わない");
        assertTrue(db.knows("cf:ingots/tin", MATERIALS));
        for (String unknown : new String[] {"cf:ingots", "cf:ingots/", "cf:ingots/*", "cf:ingots/a/b", "cf:ingot/tin", "cf:Ingots/tin", "c:ingots/tin"}) {
            assertFalse(db.knows(unknown, MATERIALS), unknown);
            assertTrue(db.group(unknown, NEOFORGE).isEmpty(), unknown);
        }
    }

    @Test
    void distinguishesUnknownIdsFromMissingTargets() {
        assertTrue(db.item("cf:copper_ingot", NEOFORGE).isPresent());
        assertTrue(db.knows("cf:copper_ingot", MATERIALS));
        assertFalse(db.knows("cf:copper_ingot", Set.of(Kind.SOUND)));
        assertFalse(db.knows("cf:no_such", MATERIALS));
    }

    @Test
    void suggestsTheIntendedId() {
        assertEquals(Optional.of("cf:stick"), db.suggest("minecraft:stick", MATERIALS));
        assertEquals(Optional.of("cf:oak_planks"), db.suggest("minecraft:oak_planks", MATERIALS));
        assertEquals(Optional.of("cf:ingots/iron"), db.suggest("c:ingots/iron", MATERIALS));
        assertEquals(Optional.of("cf:iron_ingot"), db.suggest("cf:iron_ignot", MATERIALS));
        assertEquals(Optional.empty(), db.suggest("cf:flux_capacitor", MATERIALS));
    }

    /** 1.12.2 と 1.16 で名前の変わった生き物。 */
    @Test
    void resolvesRenamedEntities() {
        assertEquals("minecraft:zombie_pigman", db.entity("cf:zombified_piglin", "forge-1.15.2").orElseThrow());
        assertEquals("minecraft:zombified_piglin", db.entity("cf:zombified_piglin", "forge-1.16.1").orElseThrow());
        assertEquals("minecraft:villager_golem", db.entity("cf:iron_golem", FORGE_1122).orElseThrow());
        assertEquals("minecraft:cow", db.entity("cf:cow", FORGE_1122).orElseThrow());
    }

    /** 範囲の書き間違いと重なり、値の書き忘れは、引いたときに例外になる。 */
    @Test
    void everyRowIsReadableOnEveryTarget() {
        db.tables().forEach((kind, table) -> table.keySet().forEach(id -> {
            assertTrue(id.matches("cf:[a-z0-9_./]+(/\\*)?"), id);
            assertTrue(Targets.ids().stream().filter(target -> switch (kind) {
                case ITEM -> db.item(id, target).isPresent();
                case GROUP -> db.template(id, target).isPresent();
                case SOUND -> db.sound(id, target).isPresent();
                case BLOCK -> db.block(id, target).isPresent();
                case EFFECT -> db.effect(id, target).isPresent();
                case ENTITY -> db.entity(id, target).isPresent();
            }).count() > 0, kind + " / " + id);
        }));
    }

    /** レシピの素材はアイテム、総称の順に探すので、同じ ID が両方にあると総称が使われない。 */
    @Test
    void itemsAndGroupsDoNotOverlap() {
        db.tables().get(Kind.GROUP).keySet().forEach(id -> assertFalse(db.knows(id, Set.of(Kind.ITEM)), id));
    }
}
