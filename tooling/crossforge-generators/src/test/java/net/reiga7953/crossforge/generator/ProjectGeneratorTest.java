package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ProjectGeneratorTest {
    private static final String RECIPE = "src/common/resources/crossforge/recipes/hammer.json";
    private static final String MACHINE_RECIPE = "src/common/resources/crossforge/recipes/crushing/iron.json";
    private static final String GENERATED_RECIPE = ".crossforge/targets/neoforge-26.2/generated/resources/data/testmod/recipe/hammer.json";

    private static final String BLOCK_STATE = "src/common/resources/crossforge/blockstates/electric_furnace.json";
    private static final String CUBE = "src/common/resources/crossforge/models/block/iron_chest.json";
    private static final String LAYERS = "src/common/resources/crossforge/models/item/layered.json";
    private static final String BOXES = "src/common/resources/crossforge/models/block/nozzle.json";
    private static final List<String> TEXTURES = List.of("item/hammer", "item/hammer_head", "block/bell", "block/metal_side", "block/metal_top",
            "block/iron_chest_front", "block/electric_furnace_front", "block/electric_furnace_front_on");

    private static final String CROSS = "src/common/resources/crossforge/models/block/tuft.json";
    private static final String PLANT = "src/common/resources/crossforge/plants/tuft.json";
    private static final String MODEL = "src/common/resources/crossforge/entity_models/fowl.json";
    private static final String SPAWN = "src/common/resources/crossforge/spawns/fowl_plains.json";
    private static final List<String> MOB_TEXTURES = List.of("entity/fowl/flint", "entity/fowl/clay");

    @TempDir
    Path root;

    @BeforeEach
    void copyFixture() throws Exception {
        for (Map.Entry<String, String> file : read(fixture("/project")).entrySet()) {
            write(file.getKey(), file.getValue());
        }
        for (String texture : TEXTURES) {
            Path file = root.resolve("src/common/resources/crossforge/textures/" + texture + ".png");
            Files.createDirectories(file.getParent());
            Files.write(file, new byte[] {1, 2, 3});
        }
        for (String texture : MOB_TEXTURES) {
            writePng(texture, 128, 64);
        }
    }

    /** 期待値は src/test/resources/golden。出力を変えたら、差分を確認して期待値も直す。 */
    @ParameterizedTest
    @ValueSource(strings = {"forge-1.12.2", "forge-1.13.2", "forge-1.14.2", "forge-1.14.3", "forge-1.14.4", "forge-1.15", "forge-1.15.1", "forge-1.15.2", "forge-1.16.1", "forge-1.16.2", "forge-1.16.3", "forge-1.16.4", "forge-1.16.5", "forge-1.17.1", "forge-1.18", "forge-1.18.1", "forge-1.18.2", "forge-1.19", "forge-1.19.1", "forge-1.19.2", "forge-1.19.3", "forge-1.19.4", "forge-1.20", "forge-1.20.1", "forge-1.20.2", "forge-1.20.3", "forge-1.20.4", "forge-1.20.6", "forge-1.21", "forge-1.21.1", "forge-1.21.3", "forge-1.21.4", "forge-1.21.5", "forge-1.21.6", "forge-1.21.7", "forge-1.21.8", "forge-1.21.9", "forge-1.21.10", "forge-1.21.11", "forge-26.1", "forge-26.1.1", "forge-26.1.2", "forge-26.2", "forge-26.3", "forge-26.4", "forge-26.4.1", "neoforge-1.20.1", "neoforge-1.20.2", "neoforge-1.20.3", "neoforge-1.20.4", "neoforge-1.20.5", "neoforge-1.20.6", "neoforge-1.21", "neoforge-1.21.1", "neoforge-1.21.2", "neoforge-1.21.3", "neoforge-1.21.4", "neoforge-1.21.5", "neoforge-1.21.6", "neoforge-1.21.7", "neoforge-1.21.8", "neoforge-1.21.9", "neoforge-1.21.10", "neoforge-1.21.11", "neoforge-26.1", "neoforge-26.1.1", "neoforge-26.1.2", "neoforge-26.2", "neoforge-26.3", "neoforge-26.4", "neoforge-26.4.1"})
    void matchesGoldenFiles(String target) throws Exception {
        assertEquals(List.of(), generate(ModProject.load(root).only(target)));
        Path generated = root.resolve(".crossforge/targets").resolve(target).resolve("generated");
        for (String texture : Stream.concat(TEXTURES.stream(), MOB_TEXTURES.stream()).toList()) {
            Files.delete(generated.resolve("resources/assets/testmod/textures/" + texture + ".png"));
        }
        String range = Generation.runtimeRange(new ToolVersions().get("crossforge"), "2.0");
        Map<String, String> actual = read(generated);
        actual.replaceAll((path, text) -> text.replace(range, "[<crossforge>,3.0)"));
        assertEquals(read(fixture("/golden/" + target)), actual);
    }

    /** 生成した blockstate とアイテムからモデルをたどり、紫と黒の模様になる参照が無いことを確かめる。 */
    @ParameterizedTest
    @ValueSource(strings = {"forge-1.12.2", "forge-1.13.2", "forge-1.14.2", "forge-1.14.3", "forge-1.14.4", "forge-1.15", "forge-1.15.1", "forge-1.15.2", "forge-1.16.1", "forge-1.16.2", "forge-1.16.3", "forge-1.16.4", "forge-1.16.5", "forge-1.17.1", "forge-1.18", "forge-1.18.1", "forge-1.18.2", "forge-1.19", "forge-1.19.1", "forge-1.19.2", "forge-1.19.3", "forge-1.19.4", "forge-1.20", "forge-1.20.1", "forge-1.20.2", "forge-1.20.3", "forge-1.20.4", "forge-1.20.6", "forge-1.21", "forge-1.21.1", "forge-1.21.3", "forge-1.21.4", "forge-1.21.5", "forge-1.21.6", "forge-1.21.7", "forge-1.21.8", "forge-1.21.9", "forge-1.21.10", "forge-1.21.11", "forge-26.1", "forge-26.1.1", "forge-26.1.2", "forge-26.2", "forge-26.3", "forge-26.4", "forge-26.4.1", "neoforge-1.20.1", "neoforge-1.20.2", "neoforge-1.20.3", "neoforge-1.20.4", "neoforge-1.20.5", "neoforge-1.20.6", "neoforge-1.21", "neoforge-1.21.1", "neoforge-1.21.2", "neoforge-1.21.3", "neoforge-1.21.4", "neoforge-1.21.5", "neoforge-1.21.6", "neoforge-1.21.7", "neoforge-1.21.8", "neoforge-1.21.9", "neoforge-1.21.10", "neoforge-1.21.11", "neoforge-26.1", "neoforge-26.1.1", "neoforge-26.1.2", "neoforge-26.2", "neoforge-26.3", "neoforge-26.4", "neoforge-26.4.1"})
    void everyModelReferenceResolves(String target) throws Exception {
        generate(ModProject.load(root).only(target));
        Path assets = root.resolve(".crossforge/targets").resolve(target).resolve("generated/resources/assets/testmod");
        Set<String> models = new TreeSet<>();
        for (String folder : List.of("blockstates", "items")) {
            if (Files.exists(assets.resolve(folder))) {
                for (String json : read(assets.resolve(folder)).values()) {
                    // 1.12.2 のゲームは、blockstate の参照に block/ を補って探す
                    collectModels(JsonParser.parseString(target.equals("forge-1.12.2") ? json.replace("\"testmod:", "\"testmod:block/") : json), models);
                }
            }
        }
        read(assets.resolve("models/item")).keySet().forEach(file -> models.add("testmod:item/" + file.replace(".json", "")));
        assertTrue(models.containsAll(List.of("testmod:block/iron_chest", "testmod:block/electric_furnace_on", "testmod:block/nozzle_gauge",
                "testmod:item/iron_chest")), models.toString());
        for (String model : models) {
            assertModelResolves(assets, model);
        }
    }

    private static void collectModels(JsonElement json, Set<String> models) {
        if (json instanceof JsonArray array) {
            array.forEach(element -> collectModels(element, models));
        } else if (json instanceof JsonObject object) {
            object.asMap().forEach((key, value) -> {
                if (key.equals("model") && value.isJsonPrimitive()) {
                    models.add(value.getAsString());
                } else {
                    collectModels(value, models);
                }
            });
        }
    }

    private static void assertModelResolves(Path assets, String model) throws IOException {
        // 使ってよいバニラの親と、その親が子に求めるテクスチャ
        Map<String, List<String>> vanilla = Map.of("minecraft:block/block", List.of("particle"), "minecraft:block/cube_all", List.of("all"),
                "minecraft:block/cube", List.of("particle", "down", "up", "north", "south", "west", "east"),
                "minecraft:item/generated", List.of("layer0"), "minecraft:item/handheld", List.of("layer0"));
        JsonObject textures = new JsonObject();
        List<String> used = new ArrayList<>();
        String parent = model;
        while (!vanilla.containsKey(parent)) {
            assertTrue(parent.startsWith("testmod:"), parent);
            Path file = assets.resolve("models/" + parent.substring("testmod:".length()) + ".json");
            assertTrue(Files.exists(file), model + " -> " + parent);
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (json.has("textures")) {
                json.getAsJsonObject("textures").asMap().forEach(textures::add);
            }
            if (json.has("elements")) {
                for (JsonElement element : json.getAsJsonArray("elements")) {
                    element.getAsJsonObject().getAsJsonObject("faces").asMap().values()
                            .forEach(face -> used.add(face.getAsJsonObject().get("texture").getAsString().substring(1)));
                }
            }
            parent = json.get("parent").getAsString();
        }
        used.addAll(vanilla.get(parent));
        for (String variable : used) {
            assertTrue(textures.has(variable), model + " #" + variable);
            String texture = textures.get(variable).getAsString().substring("testmod:".length());
            assertTrue(Files.exists(assets.resolve("textures/" + texture + ".png")), model + " " + texture);
        }
    }

    @Test
    void rejectsBrokenBlockStates() throws Exception {
        String active = "\"active\": \"true\"";
        for (String[] change : new String[][] {
                {"\"rotate\"", "\"rotation\"", ":2"},
                {"{ \"horizontal\": \"facing\" }", "\"facing\"", ":2"},
                {"\"horizontal\"", "\"horizontol\"", ":2"},
                {"\"horizontal\": \"facing\"", "\"horizontal\": \"Facing\"", ":2"},
                {"\"horizontal\": \"facing\"", "\"horizontal\": \"facing\", \"direction\": \"facing\"", ":2"},
                {"\"models\"", "\"model\"", ":3"},
                {"{ \"when\": { " + active + " }, \"model\": \"testmod:electric_furnace_on\" }", "\"testmod:electric_furnace_on\"", ":3"},
                {"{ " + active + " }", "{ " + active + " }, \"y\": 90", ":5"},
                {"testmod:electric_furnace_on", "testmod:electric_furnace_off", ":5"},
                {"testmod:electric_furnace_on", "minecraft:block/furnace_on", ":5"},
                {"{ " + active + " }", "{}", ":4"},
                {"{ " + active + " }", "[]", ":4"},
                {active, "\"active\": true", ":4"},
                {active, "\"active\": \"ture\"", ":4"},
                {active, "\"active\": \"true|false\"", ":4"},
                {active, "\"active\": \"1\"", ":4"},
                {active, "\"Active\": \"true\"", ":5"},
                {active, "\"facing\": \"north\"", ":4"}}) {
            String original = Files.readString(root.resolve(BLOCK_STATE));
            assertTrue(original.contains(change[0]), change[0]);
            write(BLOCK_STATE, original.replace(change[0], change[1]));
            Diagnostic error = assertThrows(DiagnosticException.class, this::generateOne, change[1]).diagnostics().get(0);
            assertEquals("CF1306 " + BLOCK_STATE + change[2], error.code() + " " + error.location(), change[1] + error);
            write(BLOCK_STATE, original);
        }
        // ブロックの名前の書き間違い
        write("src/common/resources/crossforge/blockstates/electric_furnce.json", Files.readString(root.resolve(BLOCK_STATE)));
        assertEquals(List.of("CF1306"), assertThrows(DiagnosticException.class, this::generate).diagnostics().stream().map(Diagnostic::code).toList());
        // 1 つのモデルで決められないアイテムの見た目は、アイテムのモデルで書ける
        write("src/common/resources/crossforge/models/item/electric_furnce.json",
                Files.readString(root.resolve("src/common/resources/crossforge/models/item/plain.json")));
        assertEquals(List.of(), generate());
    }

    @Test
    void rejectsBrokenModels() throws Exception {
        for (String[] change : new String[][] {
                {CUBE, "\"textures\"", "\"faces\""},
                {CUBE, "\"north\"", "\"front\""},
                {CUBE, "\"texture\": \"testmod:metal_side\",", ""},
                {CUBE, "testmod:iron_chest_front", "minecraft:block/furnace_front"},
                {CUBE, "{ \"north\"", "[], \"x\": { \"north\""},
                {BOXES, "\"boxes\"", "\"box\""},
                {BOXES, "[4, 4, 2.5]", "[4, 4]"},
                {BOXES, "[4, 4, 2.5]", "[4, 4, -1]"},
                {BOXES, "[4, 4, 2.5]", "[4, 12, 2.5]"},
                {BOXES, "[12, 12, 16]", "[12, 12, 17]"},
                {BOXES, "[12, 12, 16]", "[12, 12, \"16\"]"},
                {LAYERS, "\"testmod:hammer\", \"testmod:hammer_head\"", ""},
                {LAYERS, "\"testmod:hammer\"", "\"testmod:hammer\"" + ", \"testmod:hammer\"".repeat(4)},
                {LAYERS, "\"testmod:hammer\"", "1"},
                {LAYERS, "\"testmod:hammer\"", "\"minecraft:hammer\""},
                {LAYERS, "[\"testmod:hammer\", \"testmod:hammer_head\"]", "\"testmod:hammer\""},
                {LAYERS, "\"layers\"", "\"texture\": \"testmod:hammer\", \"layers\""},
                {BOXES, "\"to\": [12, 12, 16]", "\"to\": [12, 12, 16], \"rotation\": 45"}}) {
            String original = Files.readString(root.resolve(change[0]));
            assertTrue(original.contains(change[1]), change[1]);
            write(change[0], original.replace(change[1], change[2]));
            List<Diagnostic> errors = assertThrows(DiagnosticException.class, this::generateOne, change[2]).diagnostics();
            assertEquals(Set.of("CF1303"), errors.stream().map(Diagnostic::code).collect(Collectors.toSet()), change[2]);
            write(change[0], original);
        }
        Files.delete(root.resolve("src/common/resources/crossforge/textures/block/iron_chest_front.png"));
        assertEquals(List.of("CF1304"), generate().stream().map(Diagnostic::code).toList());
    }

    @Test
    void acceptsRuntimesOfTheSameApiGeneration() {
        assertEquals("[1.0,2.0)", Generation.runtimeRange("1.0.3", "1.0"));
        assertEquals("[1.1,2.0)", Generation.runtimeRange("1.2.0", "1.1"));
        assertEquals("[1.0.0-rc.1,2.0)", Generation.runtimeRange("1.0.0-rc.1", "1.0"));
        assertEquals("[2.0.0-alpha.1,3.0)", Generation.runtimeRange("2.0.0-alpha.1", "2.0"));
    }

    @Test
    void addsTheModulesItUses() throws Exception {
        String original = Files.readString(root.resolve(ModProject.FILE));
        write(ModProject.FILE, original.replace("\"registry\"", "\"registry\", \"networking\""));
        generate();
        assertTrue(Files.readString(root.resolve(".crossforge/common/build.gradle.kts")).contains(":crossforge2-networking:"));
    }

    @Test
    void buildScriptsUseCatalogVersionsAndSettings() throws Exception {
        generate(ModProject.load(root));
        String forge = Files.readString(root.resolve(".crossforge/targets/forge-1.19.2/build.gradle.kts"));
        assertTrue(forge.contains("id(\"net.minecraftforge.gradle\")") && forge.contains("net.minecraftforge:forge:1.19.2-43.5.2\"")
                && forge.contains("JavaLanguageVersion.of(17)") && forge.contains("runtimeOnly(renamer.dependency(\"net.reiga7953:crossforge2-runtime-forge-1.19.2:")
                && forge.contains("environment(\"APPDATA\", home)") && !forge.contains("--add-exports"), forge);
        String exported = Files.readString(root.resolve(".crossforge/targets/forge-1.18.2/build.gradle.kts"));
        assertTrue(exported.contains("        systemProperty(\"user.home\", home)\n        // Forge の起動役は、モジュールの外から呼べない\n        jvmArgs(\"--add-exports\", "), exported);
        String old = Files.readString(root.resolve(".crossforge/targets/forge-1.16.5/build.gradle.kts"));
        assertTrue(old.contains("JavaLanguageVersion.of(8)") && old.contains("task(\":classesJava8\")")
                && old.contains("../../common/build/classes/java8\"") && forge.contains("task(\":classes\")"), old);
        String common = Files.readString(root.resolve(".crossforge/common/build.gradle.kts"));
        assertTrue(common.contains("for (version in listOf(8, 16))") && common.contains("libraries(\"net.reiga7953:crossforge2-registry:"), common);
        // 1.20.6 からの Forge は、実行時の名前も Mojang の名前
        String unmapped = Files.readString(root.resolve(".crossforge/targets/forge-1.21.1/build.gradle.kts"));
        assertTrue(!unmapped.contains("renamer") && !unmapped.contains("reobfJar") && unmapped.contains("zipTree(tasks.jar.flatMap { it.archiveFile })")
                && unmapped.contains("runtimeOnly(\"net.reiga7953:crossforge2-runtime-forge-1.21.1:"), unmapped);
        // Forge 51.0.33 の依存だけが、ゲームのものとモジュールの名前の違う jopt-simple を求める
        for (String target : Targets.ids()) {
            String script = Files.readString(root.resolve(".crossforge/targets/" + target + "/build.gradle.kts"));
            assertEquals(target.equals("forge-1.21"), script.contains("jopt-simple"), target);
        }
        String legacy = Files.readString(root.resolve(".crossforge/targets/neoforge-1.20.1/build.gradle.kts"));
        assertTrue(legacy.contains("neoForgeVersion = \"1.20.1-47.1.106\"")
                && legacy.contains("\"modRuntimeOnly\"(\"net.reiga7953:crossforge2-runtime-neoforge-1.20.1:"), legacy);
        String neoforge = Files.readString(root.resolve(".crossforge/targets/neoforge-26.2/build.gradle.kts"));
        assertTrue(neoforge.contains("JavaLanguageVersion.of(25)") && neoforge.contains("version = \"26.2.0.95\""), neoforge);
        assertTrue(neoforge.contains("maven(\"file:///repo\\$x/\")"), neoforge);
        assertTrue(Files.exists(root.resolve(".crossforge/common/gradle/wrapper/gradle-wrapper.jar")));
    }

    @Test
    void namesTheMappingsOnlyWhenTheRuleDoes() throws Exception {
        generate("forge-1.16.1", "forge-1.19.2");
        assertTrue(Files.readString(root.resolve(".crossforge/targets/forge-1.16.1/build.gradle.kts"))
                .contains("minecraft.mappings(\"snapshot\", \"20200514-1.16\")\nval forge = minecraft.dependency("));
        assertFalse(Files.readString(root.resolve(".crossforge/targets/forge-1.19.2/build.gradle.kts")).contains("mappings(\""));
    }

    @Test
    void removesFilesThatAreNoLongerGenerated() throws Exception {
        generate();
        Path recipe = root.resolve(".crossforge/targets/neoforge-26.2/generated/resources/data/testmod/recipe/hammer.json");
        assertTrue(Files.exists(recipe));
        Files.delete(root.resolve(RECIPE));
        generate();
        assertFalse(Files.exists(recipe));
    }

    @Test
    void reportsUnresolvableContentOnce() throws Exception {
        write(RECIPE, Files.readString(root.resolve(RECIPE)).replace("cf:stick", "minecraft:stick"));
        List<Diagnostic> errors = assertThrows(DiagnosticException.class, this::generate).diagnostics();
        assertEquals(1, errors.size(), errors.toString());
        assertEquals("CF1301", errors.get(0).code());
        assertEquals(RECIPE + ":4", errors.get(0).location());
        assertEquals(List.of("もしかして: cf:stick"), errors.get(0).help());
    }

    @Test
    void pointsAtTheBrokenLine() throws Exception {
        String recipe = Files.readString(root.resolve(RECIPE));
        write(RECIPE, recipe.replace("\"IP\",", "\"IP\""));
        assertEquals(RECIPE + ":3", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).location());
        write(RECIPE, recipe.replace("crossforge:shaped", "crossforge:stonecutting"));
        assertEquals(RECIPE + ":2", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).location());
    }

    @Test
    void rejectsRecipesThatTheGameWouldRefuse() throws Exception {
        String recipe = Files.readString(root.resolve(RECIPE));
        String pattern = "[\"IP\", \" S\"]";
        for (String[] change : new String[][] {
                {pattern, "[\"IP\", \"S\"]"},
                {pattern, "[\"IP\", \" S\", \" S\", \" S\"]"},
                {pattern, "[\"IPSS\", \"   S\"]"},
                {pattern, "[\"IP\", 1]"},
                {pattern, "[]"},
                {pattern, "[\"IP\", \"XS\"]"},
                {pattern, "[\"IS\", \" S\"]"},
                {"\"I\": \"cf:ingots/iron\"", "\"II\": \"cf:ingots/iron\""},
                {"\"count\": 2", "\"count\": 0"},
                {"\"count\": 2", "\"count\": 65"},
                {"\"count\": 2", "\"count\": 1.5"},
                {"\"count\": 2", "\"count\": \"2\""}}) {
            write(RECIPE, recipe.replace(change[0], change[1]));
            List<Diagnostic> errors = assertThrows(DiagnosticException.class, this::generateOne).diagnostics();
            assertEquals(List.of("CF1303"), errors.stream().map(Diagnostic::code).toList(), change[1]);
        }
        write(RECIPE, recipe.replace("\"count\": 2", "\"count\": 0"));
        assertEquals(RECIPE + ":5", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).location());
        write(RECIPE, recipe.replace(pattern, "[\"  \", \"  \"]").replaceAll("\"key\": \\{[^}]*}", "\"key\": {}"));
        assertEquals("CF1303", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code());
    }

    @Test
    void rejectsBrokenMachineRecipes() throws Exception {
        String recipe = Files.readString(root.resolve(MACHINE_RECIPE));
        // 書き換える前、書き換えたあと、番号、行
        for (String[] change : new String[][] {
                {"\"count\": 2 },\n    { \"item\": \"cf:iron_ingot\"", "\"count\": 0 },\n    { \"item\": \"cf:iron_ingot\"", "CF1303", "8"},
                {"\"cf:stick\", \"count\": 2", "\"cf:stick\", \"count\": 1.5", "CF1303", "5"},
                {"\"cf:stick\", \"count\": 2", "\"cf:stick\", \"chance\": 0.5", "CF1303", "5"},
                {"\"cf:stick\"", "\"cf:stik\"", "CF1301", "5"},
                {"{ \"item\": \"cf:stick\", \"count\": 2 }", "\"cf:stick\"", "CF1303", "5"},
                {"\"cf:iron_ingot\"", "\"cf:ingots/iron\"", "CF1301", "9"},
                {"0.1", "0", "CF1303", "9"},
                {"0.1", "1.5", "CF1303", "9"},
                {"0.1", "\"0.1\"", "CF1303", "9"},
                {"\"energy\": 20,", "\"energy\": 20, \"result\": [],", "CF1303", "12"},
                {"\"cf:water\"", "\"minecraft:water\"", "CF1303", "13"},
                {"\"cf:water\"", "\"othermod:steam\"", "CF1303", "13"},
                {"\"cf:water\"", "\"testmod:Steam\"", "CF1303", "13"},
                {"\"amount\": 100", "\"amount\": 0", "CF1303", "13"},
                {"\"amount\": 100, ", "", "CF1303", "13"},
                {"\"consume\": false", "\"consume\": 0", "CF1303", "13"},
                {"\"amount\": 5", "\"amount\": 5, \"consume\": true", "CF1303", "14"},
                {"[{ \"fluid\": \"cf:lava\", \"amount\": 5 }]", "{}", "CF1303", "14"},
                {"{ \"fluid\": \"cf:lava\", \"amount\": 5 }", "\"cf:lava\"", "CF1303", "14"},
                {"\"duration\": 200", "\"duration\": 0", "CF1303", "11"},
                {"\"duration\": 200", "\"duration\": 99999999999", "CF1303", "11"},
                {"\"duration\": 200,\n", "", "CF1303", "1"},
                {"\"energy\": 20", "\"energy\": \"20\"", "CF1303", "12"}}) {
            assertTrue(recipe.contains(change[0]), change[0]);
            write(MACHINE_RECIPE, recipe.replace(change[0], change[1]));
            Diagnostic error = assertThrows(DiagnosticException.class, this::generateOne).diagnostics().get(0);
            assertEquals(change[2] + " " + MACHINE_RECIPE + ":" + change[3], error.code() + " " + error.location(), change[1]);
        }
        write(MACHINE_RECIPE, "{ \"type\": \"testmod:crusher\", \"fluid_ingredients\": [], \"results\": [],\n\"duration\": 5 }");
        assertTrue(assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).message().contains("完成品を 1 つ以上"));
        write(MACHINE_RECIPE, "{ \"type\": \"testmod:crusher\", \"fluid_results\": [{ \"fluid\": \"cf:water\", \"amount\": 5 }], \"duration\": 5 }");
        assertEquals(List.of(), generate(), "素材を使わない種類かは、読み込むときに調べる");
        write(MACHINE_RECIPE, "{ \"type\": \"testmod:crusher\", \"fluid_results\": [{ \"fluid\": \"testmod:gas/steam\", \"amount\": 5 }], \"duration\": 5 }");
        assertEquals(List.of(), generate(), "登録したかは、読み込むときに調べる");
        write(MACHINE_RECIPE, recipe.replace("testmod:crusher", "othermod:crusher"));
        Diagnostic error = assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0);
        assertEquals(MACHINE_RECIPE + ":2", error.location());
        assertTrue(error.help().get(0).contains("testmod:<機械のレシピの種類>"), error.toString());
    }

    /** 1.12.2 では、種類の分かれているアイテムと鉱石辞書を、名前空間の付いた ID の形で書く。 */
    @Test
    void writesMetadataAndOreNamesAsIdsInMachineRecipes() throws Exception {
        String recipe = Files.readString(root.resolve(MACHINE_RECIPE));
        write(MACHINE_RECIPE, recipe.replace("cf:stick", "cf:birch_planks").replace("cf:iron_ingot", "cf:charcoal"));
        assertEquals(List.of(), generate("forge-1.12.2"));
        String generated = Files.readString(root.resolve(".crossforge/targets/forge-1.12.2/generated/resources/data/testmod/crossforge2_recipe/crushing/iron.json"));
        for (String expected : List.of("\"tag\": \"ore:oreiron\"", "\"item\": \"minecraft:planks/2\"", "\"item\": \"minecraft:coal/1\"")) {
            assertTrue(generated.contains(expected), generated);
        }
    }

    /** 候補の書き方は版ごとに違い、そのターゲットに無い候補は外す。 */
    @Test
    void writesAlternativesOfIngredients() throws Exception {
        String any = "[\"cf:ores/iron\", \"cf:raw_materials/iron\"]";
        String recipes = "src/common/resources/crossforge/recipes/";
        write(MACHINE_RECIPE, Files.readString(root.resolve(MACHINE_RECIPE)).replace("\"cf:ores/iron\"", any));
        write(RECIPE, Files.readString(root.resolve(RECIPE)).replace("\"cf:stick\"", "[\"cf:stick\", \"testmod:hammer\"]"));
        write(recipes + "alloy.json", Files.readString(root.resolve(recipes + "alloy.json")).replace("\"cf:birch_planks\"", "[\"cf:stick\", \"cf:ores/iron\"]"));
        write(recipes + "tin_ingot.json", Files.readString(root.resolve(recipes + "tin_ingot.json")).replace("\"cf:ores/tin\"", any));
        assertEquals(List.of(), generate("forge-1.12.2", "forge-1.16.5", "neoforge-1.21.1", "neoforge-26.2", "forge-26.4.1"));
        // ターゲット、機械、クラフトの key、不定形、かまど
        String[][] cases = {
                {"forge-1.12.2", "{\"tag\":\"ore:oreiron\",\"count\":1}", "\"S\":[{\"item\":\"minecraft:stick\",\"data\":32767},{\"item\":\"testmod:hammer\",\"data\":32767}]",
                        "[{\"item\":\"minecraft:stick\",\"data\":32767},{\"type\":\"forge:ore_dict\",\"ore\":\"oreIron\"}]", "tin_ingot=ore:oreiron "},
                {"forge-1.16.5", "{\"tag\":\"forge:ores/iron\",\"count\":1}", "\"S\":[{\"item\":\"minecraft:stick\"},{\"item\":\"testmod:hammer\"}]",
                        "[{\"item\":\"minecraft:stick\"},{\"tag\":\"forge:ores/iron\"}]", "\"ingredient\":{\"tag\":\"forge:ores/iron\"}"},
                {"neoforge-1.21.1", "{\"any\":[{\"tag\":\"c:ores/iron\"},{\"tag\":\"c:raw_materials/iron\"}],\"count\":1}", "\"S\":[{\"item\":\"minecraft:stick\"},{\"item\":\"testmod:hammer\"}]",
                        "[{\"item\":\"minecraft:stick\"},{\"tag\":\"c:ores/iron\"}]", "\"ingredient\":[{\"tag\":\"c:ores/iron\"},{\"tag\":\"c:raw_materials/iron\"}]"},
                {"neoforge-26.2", "{\"any\":[{\"tag\":\"c:ores/iron\"},{\"tag\":\"c:raw_materials/iron\"}],\"count\":1}", "\"S\":[\"minecraft:stick\",\"testmod:hammer\"]",
                        "{\"neoforge:ingredient_type\":\"neoforge:compound\",\"children\":[\"minecraft:stick\",\"#c:ores/iron\"]}",
                        "\"ingredient\":{\"neoforge:ingredient_type\":\"neoforge:compound\",\"children\":[\"#c:ores/iron\",\"#c:raw_materials/iron\"]}"},
                {"forge-26.4.1", "{\"type\":\"forge:compound\",\"children\":[\"minecraft:stick\",\"#c:ores/iron\"]}",
                        "\"ingredient\":{\"type\":\"forge:compound\",\"children\":[\"#c:ores/iron\",\"#c:raw_materials/iron\"]}"}};
        for (String[] expected : cases) {
            String actual = read(root.resolve(".crossforge/targets/" + expected[0] + "/generated/resources")).values().stream()
                    .map(text -> text.contains("=") ? text : text.replaceAll("\\s", "")).collect(Collectors.joining("\n"));
            for (String part : List.of(expected).subList(1, expected.length)) {
                assertTrue(actual.contains(part), expected[0] + " " + part + "\n" + actual);
            }
        }
        // 1.12.2 に残る候補が 2 つなら、一覧に並べる
        write(recipes + "tin_ingot.json", Files.readString(root.resolve(recipes + "tin_ingot.json")).replace(any, "[\"cf:ores/iron\", \"cf:charcoal\"]"));
        generate("forge-1.12.2");
        assertTrue(Files.readString(root.resolve(".crossforge/targets/forge-1.12.2/generated/resources/META-INF/crossforge/testmod/smelting.properties"))
                .contains("tin_ingot=ore:oreiron,minecraft:coal/1 testmod:tin_ingot 0.7"));
        write(recipes + "tin_ingot.json", Files.readString(root.resolve(recipes + "tin_ingot.json")).replace("0.7", "0.33333333"));
        generate("forge-1.12.2");
        assertTrue(Files.readString(root.resolve(".crossforge/targets/forge-1.12.2/generated/resources/META-INF/crossforge/testmod/smelting.properties"))
                .contains(" testmod:tin_ingot 0.333333\n"), "ランタイムが読める桁数に丸める");
        write(recipes + "tin_ingot.json", Files.readString(root.resolve(recipes + "tin_ingot.json")).replace("cf:charcoal", "cf:ores/tin").replace("cf:ores/iron", "cf:ores/lead"));
        assertEquals(2, checkGroups(Map.of("cf:dusts/copper", "A.java:1")).stream().filter(warning -> warning.message().contains("forge-1.16.5")).count(), "どの候補も使えない");
        assertEquals(List.of(), checkGroups(Map.of("cf:dusts/copper", "A.java:1", "cf:ores/lead", "A.java:2")), "どれか 1 つが使えればよい");
    }

    @Test
    void warnsAboutGroupsWithoutVanillaItems() throws Exception {
        write(RECIPE, Files.readString(root.resolve(RECIPE)).replace("cf:ingots/iron", "cf:ingots/copper"));
        write(MACHINE_RECIPE, Files.readString(root.resolve(MACHINE_RECIPE)).replace("cf:ores/iron", "cf:ingots/copper"));
        assertEquals(List.of(), generate(), "タグは、共通コードをコンパイルしてから調べる");
        List<Diagnostic> warnings = checkGroups(Map.of("cf:dusts/copper", "A.java:1", "cf:ores/tin", "A.java:2"));
        // 銅のタグが初めから無いのは、1.12.2 から 1.16.5 の 13 個。2 つのレシピで知らせる
        assertEquals(Collections.nCopies(26, "CF1305"), warnings.stream().map(Diagnostic::code).toList(), warnings.toString());
        assertTrue(warnings.get(0).message().contains("forge-1.12.2") && warnings.get(0).message().contains("ingotCopper"), warnings.toString());
        assertTrue(warnings.get(12).message().contains("forge-1.16.5") && warnings.get(12).message().contains("forge:ingots/copper"), warnings.toString());
        // 素材ごとに名前を組み立てたものは、当てはまる総称をすべて付けたとみなす
        assertEquals(List.of(), checkGroups(Map.of("cf:\u0001/copper", "A.java:1", "cf:ores/\u0001", "A.java:2")));
        assertEquals(2 * ModProject.load(root).targets().size(), checkGroups(Map.of("cf:ingots/copper", "A.java:1")).size(), "どのターゲットにも無い総称は、すべてで知らせる");
    }

    @Test
    void rejectsUnusableTags() throws Exception {
        List<Diagnostic> errors = checkGroups(Map.of("cf:ingot/tin", "A.java:3", "cf:dusts/\u0001", "A.java:4", "cf:ores/tin", "A.java:5"));
        assertEquals(ModProject.load(root).targets().size(), errors.size(), errors.toString());
        assertEquals(Set.of("CF1301 A.java:3"), errors.stream().map(error -> error.code() + " " + error.location()).collect(Collectors.toSet()));
        assertEquals(List.of(), checkGroups(Map.of("cf:dusts/copper", "A.java:1", "cf:ores/tin", "A.java:2", "cf:stone_bricks", "A.java:3", "cf:speed", "A.java:4", "cf:stick", "A.java:5")), "同じメソッドに書いた、総称でない名前");
    }

    private List<Diagnostic> checkGroups(Map<String, String> tags) throws Exception {
        ModProject project = ModProject.load(root);
        return new ProjectGenerator("file:///repo$x/").checkGroups(project, new NeutralResources(project), tags);
    }

    @Test
    void rejectsBrokenShapelessAndSmeltingRecipes() throws Exception {
        String shapeless = "src/common/resources/crossforge/recipes/alloy.json";
        String smelting = "src/common/resources/crossforge/recipes/tin_ingot.json";
        for (String[] change : new String[][] {
                {shapeless, "[\"cf:dusts/copper\", \"cf:dusts/copper\", \"cf:birch_planks\", \"testmod:hammer\"]", "[]", "CF1303", "3"},
                {shapeless, "\"testmod:hammer\"]", "\"cf:stick\"" + ", \"cf:stick\"".repeat(6) + "]", "CF1303", "3"},
                {shapeless, "\"testmod:hammer\"]", "{ \"item\": \"testmod:hammer\" }]", "CF1303", "3"},
                {shapeless, "\"testmod:hammer\"]", "[]]", "CF1303", "3"},
                {shapeless, "\"testmod:hammer\"]", "[[\"testmod:hammer\"]]]", "CF1303", "3"},
                {smelting, "\"cf:ores/tin\"", "[\"cf:ores/tin\", \"cf:ores/tin\"]", "CF1303", "3"},
                {smelting, "\"cf:ores/tin\"", "[\"cf:ores/tin\"" + ", \"cf:stick\"".repeat(8) + "]", "CF1303", "3"},
                {smelting, "\"cf:ores/tin\"", "[\"cf:ores/tin\", \"cf:raw_material/iron\"]", "CF1301", "3"},
                {smelting, "\"cf:ores/tin\"", "[\"cf:raw_materials/iron\", \"cf:raw_materials/gold\"]", "CF1301", "3"},
                {shapeless, "cf:birch_planks", "cf:brich_planks", "CF1301", "3"},
                {shapeless, "\"count\": 3", "\"count\": 65", "CF1303", "4"},
                {shapeless, "\"ingredients\"", "\"key\": 1, \"ingredients\"", "CF1303", "3"},
                {smelting, "cf:ores/tin", "cf:ore/tin", "CF1301", "3"},
                {smelting, "\"ingredient\"", "\"ingredients\"", "CF1303", "3"},
                {smelting, "\"testmod:tin_ingot\"", "\"testmod:tin_ingot\", \"count\": 2", "CF1303", "4"},
                {smelting, "\"testmod:tin_ingot\"", "\"cf:ingots/tin\"", "CF1301", "4"},
                {smelting, "0.7", "-1", "CF1303", "5"},
                {smelting, "0.7", "\"0.7\"", "CF1303", "5"},
                {smelting, "\"experience\": 0.7", "\"duration\": 100", "CF1303", "5"}}) {
            rejects(change[0], change[1], change[2], change[3], change[4]);
        }
    }

    @Test
    void rejectsBrokenOres() throws Exception {
        String ore = "src/common/resources/crossforge/ores/tin_ore.json";
        for (String[] change : new String[][] {
                {"crossforge:blob", "minecraft:ore", "2"},
                {"testmod:tin_ore", "minecraft:iron_ore", "3"},
                {"testmod:tin_ore", "testmod:Tin", "3"},
                {"\"size\": 8", "\"size\": 65", "4"},
                {"\"size\": 8", "\"size\": 0", "4"},
                {"\"size\": 8", "\"size\": 1.5", "4"},
                {"\"count\": 10", "\"count\": 65", "5"},
                {"\"min_y\": 0", "\"min_y\": -1", "6"},
                {"\"min_y\": 0", "\"min_y\": 64", "7"},
                {"\"max_y\": 63", "\"max_y\": 128", "7"},
                {"\"max_y\": 63", "\"max_y\": 63, \"chance\": 1", "7"}}) {
            rejects(ore, change[0], change[1], "CF1303", change[2]);
        }
        String vein = "src/common/resources/crossforge/ores/mixed_vein.json";
        for (String[] change : new String[][] {
                {"\"spacing\": 48", "\"spacing\": 15", "3"},
                {"\"chance\": 0.4", "\"chance\": 0", "4"},
                {"\"chance\": 0.4", "\"chance\": 1.01", "4"},
                {"\"chance\": 0.4", "\"chance\": \"0.4\"", "4"},
                {"\"radius\": 12", "\"radius\": 33", "5"},
                {"\"thickness\": 6", "\"thickness\": 0", "6"},
                {"\"density\": 0.3", "\"density\": -0.3", "7"},
                {"\"min_y\": 10", "\"min_y\": -1", "8"},
                {"\"max_y\": 60", "\"max_y\": 14", "9"},
                {"\"max_y\": 60", "\"max_y\": 128", "9"},
                {"\"max_y\": 60", "\"max_y\": 60, \"size\": 1", "9"},
                {"testmod:tin_ore", "cf:iron_ore", "11"},
                {"\"weight\": 2", "\"weight\": 0", "12"},
                {", \"weight\": 2", "", "12"},
                {"\"weight\": 2", "\"weight\": 2, \"count\": 1", "12"}}) {
            rejects(vein, change[0], change[1], "CF1303", change[2]);
        }
    }

    /** 透ける指定は、1.19 から 1.21.11 だけがモデルに書く。 */
    @ParameterizedTest
    @CsvSource({"forge-1.12.2, false", "forge-1.18.2, false", "forge-1.19, true", "neoforge-1.21.11, true", "neoforge-26.2, false"})
    void writesPlants(String target, boolean renderType) throws Exception {
        write(CROSS, "{ \"type\": \"crossforge:cross\", \"texture\": \"testmod:bell\" }");
        write(PLANT, "{ \"type\": \"crossforge:patch\", \"block\": \"testmod:tuft\", \"chance\": 0.1, \"count\": 8 }");
        assertEquals(List.of(), generate(target));
        Path resources = root.resolve(".crossforge/targets").resolve(target).resolve("generated/resources");
        assertEquals(JsonParser.parseString("{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"testmod:block/bell\"}"
                + (renderType ? ",\"render_type\":\"minecraft:cutout\"" : "") + "}"), JsonParser.parseString(Files.readString(resources.resolve("assets/testmod/models/block/tuft.json"))));
        assertEquals(JsonParser.parseString("{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"testmod:block/bell\"}}"),
                JsonParser.parseString(Files.readString(resources.resolve("assets/testmod/models/item/tuft.json"))));
        assertTrue(Files.exists(resources.resolve("assets/testmod/blockstates/tuft.json")));
        assertTrue(Files.readString(resources.resolve("META-INF/crossforge/testmod/ores.properties")).endsWith("\ntuft=patch testmod:tuft 100000 8\n"));
        assertEquals(PLANT, requiredCapabilities().get("worldgen.plant"));
    }

    @Test
    void rejectsBrokenPlants() throws Exception {
        write(CROSS, "{\n\"type\": \"crossforge:cross\",\n\"texture\": \"testmod:bell\"\n}");
        write(PLANT, "{\n\"type\": \"crossforge:patch\",\n\"block\": \"testmod:tuft\",\n\"chance\": 0.1,\n\"count\": 8\n}");
        rejects(CROSS, "testmod:bell", "minecraft:block/dandelion", "CF1303", "3");
        rejects(CROSS, "\"testmod:bell\"", "\"testmod:bell\", \"textures\": {}", "CF1303", "3");
        for (String[] change : new String[][] {
                {"crossforge:patch", "crossforge:blob", "2"},
                {"testmod:tuft", "minecraft:dandelion", "3"},
                {"0.1", "0", "4"},
                {"0.1", "1.1", "4"},
                {"\"count\": 8", "\"count\": 33", "5"},
                {"\"count\": 8", "\"count\": 8, \"size\": 1", "5"}}) {
            rejects(PLANT, change[0], change[1], "CF1303", change[2]);
        }
        String same = PLANT.replace("tuft", "tin_ore");
        write(same, Files.readString(root.resolve(PLANT)));
        Diagnostic error = assertThrows(DiagnosticException.class, this::generateOne).diagnostics().get(0);
        assertEquals("CF1303 " + same, error.code() + " " + error.location());
    }

    @Test
    void rejectsBrokenMobModels() throws Exception {
        for (String[] change : new String[][] {
                {"[64, 32]", "[64]", "2"},
                {"[64, 32]", "[64, 0]", "2"},
                {"[64, 32]", "[48, 32]", "3"},
                {"\"clay\"", "\"missing\"", "3"},
                {"\"clay\"", "\"../clay\"", "3"},
                {"[\"flint\", \"clay\"]", "[]", "3"},
                {"\"shadow\": 0.3", "\"shadow\": -1", "4"},
                {"\"shadow\": 0.3", "\"shade\": 0.3", "4"},
                {"[0, 9, -3]", "[0, 9]", "6"},
                {"[0, 9, -3]", "[0, 9, 257]", "6"},
                {"\"look\"", "\"walk_around\"", "6"},
                {"\"look\"", "\"look\", \"phase\": 0", "6"},
                {"\"phase\": 0.5", "\"phase\": 1.5", "10"},
                {"[1.5, 5, 1]", "[1.4, 5, 1]", "7"},
                {"[1.5, 5, 1]", "[-1.5, 5, 1]", "7"},
                {"[0, 12]", "[0.5, 12]", "7"},
                {"[0, 12]", "[53, 12]", "7"},
                {"[0, 12]", "[0, 24]", "7"},
                {"[0, 12]", "[0, 12], \"mirror\": true", "7"}}) {
            rejects(MODEL, change[0], change[1], "CF1307", change[2]);
        }
        String part = "{ \"pivot\": [0, 0, 0], \"boxes\": [{ \"from\": [0, 0, 0], \"to\": [1, 1, 1], \"uv\": [0, 0] }] }";
        rejects(MODEL, "\"parts\": [", "\"parts\": [" + (part + ",").repeat(31), "CF1307", "5");
        rejects(MODEL, "\"boxes\": [", "\"boxes\": [" + "{ \"from\": [0, 0, 0], \"to\": [1, 1, 1], \"uv\": [0, 0] },".repeat(128), "CF1307", "5");
    }

    @Test
    void rejectsBrokenSpawns() throws Exception {
        for (String[] change : new String[][] {
                {"testmod:fowl", "testmod:ghost", "2"},
                {"testmod:fowl", "minecraft:cow", "2"},
                {"\"plains\"", "\"desert\"", "3"},
                {"\"weight\": 8", "\"weight\": 101", "4"},
                {"\"min\": 2", "\"min\": 0", "5"},
                {"\"min\": 2", "\"min\": 5", "6"},
                {"\"max\": 4", "\"max\": 9", "6"},
                {"\"max\": 4", "\"max\": 4, \"rarity\": 0", "6"},
                {"\"max\": 4", "\"max\": 4, \"rarity\": 1001", "6"},
                {"\"max\": 4", "\"max\": 4, \"light\": 9", "6"}}) {
            rejects(SPAWN, change[0], change[1], "CF1308", change[2]);
        }
    }

    private void rejects(String file, String from, String to, String code, String line) throws Exception {
        String original = Files.readString(root.resolve(file));
        assertTrue(original.contains(from), from);
        write(file, original.replace(from, to));
        Diagnostic error = assertThrows(DiagnosticException.class, this::generateOne, to).diagnostics().get(0);
        assertEquals(code + " " + file + ":" + line, error.code() + " " + error.location(), to);
        write(file, original);
    }

    private static final String VALUES = "src/common/resources/crossforge/values/essence.json";
    private static final String VALUE_TABLE = """
            { "items": [
              { "item": "cf:coal", "values": { "heat": 8 } },
              { "item": ["cf:sand", "cf:red_sand"], "values": { "earth": 2, "wind": 1 } },
              { "item": ["cf:copper_ingot", "cf:birch_planks"], "values": { "life": 2 } },
              { "item": "cf:logs", "values": { "earth": 2 } } ],
              "living": [
              { "living": "cf:zombified_piglin", "values": { "heat": 3 } } ] }
            """;

    @Test
    void writesValueTables() throws Exception {
        write(VALUES, VALUE_TABLE);
        assertEquals(List.of(), generate("forge-1.12.2", "neoforge-1.20.4", "forge-26.4.1"));
        String planks = "{\"item\":\"minecraft:birch_planks\"}";
        String copper = "\"any\":[{\"item\":\"minecraft:copper_ingot\"}," + planks + "]";
        for (String[] target : new String[][] {
                {"forge-1.12.2", "\"item\":\"minecraft:sand/1\"", "\"item\":\"minecraft:planks/2\"", "ore:logwood"},
                {"neoforge-1.20.4", "\"item\":\"minecraft:red_sand\"", copper, "minecraft:logs"},
                {"forge-26.4.1", "\"item\":\"minecraft:red_sand\"", copper, "minecraft:logs"}}) {
            assertEquals("{\"type\":\"crossforge2:values\",\"items\":[{\"name\":\"cf:coal\",\"item\":\"minecraft:coal\",\"values\":{\"heat\":8}},"
                            + "{\"name\":\"cf:sand\",\"any\":[{\"item\":\"minecraft:sand\"},{" + target[1] + "}],\"values\":{\"earth\":2,\"wind\":1}},"
                            + "{\"name\":\"cf:copper_ingot\"," + target[2] + ",\"values\":{\"life\":2}},"
                            + "{\"name\":\"cf:logs\",\"tag\":\"" + target[3] + "\",\"values\":{\"earth\":2}}],"
                            + "\"living\":[{\"name\":\"cf:zombified_piglin\",\"values\":{\"heat\":3}}]}",
                    Files.readString(root.resolve(".crossforge/targets/" + target[0] + "/generated/resources/data/testmod/crossforge2_recipe/values/essence.json"))
                            .replaceAll("\\s", ""), target[0]);
        }
        assertEquals(VALUES, requiredCapabilities().get("values.table"));

        // ランタイムは、小数点や指数の付いた数を整数として読まない
        String table = ".crossforge/targets/forge-26.4.1/generated/resources/data/testmod/crossforge2_recipe/values/essence.json";
        String expected = Files.readString(root.resolve(table));
        write(VALUES, VALUE_TABLE.replace("\"heat\": 8", "\"heat\": 8.0").replace("\"life\": 2", "\"life\": 0.2e1"));
        generate("forge-26.4.1");
        assertEquals(expected, Files.readString(root.resolve(table)));
    }

    @Test
    void rejectsBrokenValueTables() throws Exception {
        write(VALUES, VALUE_TABLE);
        rejects(VALUES, "\"heat\": 8", "\"heat\": 10001", "CF1309", "2");
        rejects(VALUES, "\"heat\": 8", "\"heat\": 1.5", "CF1309", "2");
        rejects(VALUES, "\"values\": { \"heat\": 8 }", "\"value\": 8", "CF1309", "2");
        rejects(VALUES, "\"heat\": 8 }", "\"heat\": 8 }, \"count\": 2", "CF1309", "2");
        rejects(VALUES, "\"living\": [", "\"mobs\": [", "CF1309", "6");
        rejects(VALUES, "\"cf:logs\"", "\"cf:red_sand\"", "CF1309", "5");
        rejects(VALUES, "\"cf:logs\"", "[\"cf:sand\", \"cf:logs\"]", "CF1309", "5");
        rejects(VALUES, "\"cf:logs\"", "\"cf:logz\"", "CF1301", "5");
        rejects(VALUES, "\"cf:zombified_piglin\"", "[\"cf:cow\"]", "CF1309", "7");
        rejects(VALUES, "\"cf:zombified_piglin\"", "\"cf:stick\"", "CF1301", "7");
        write("src/common/resources/crossforge/recipes/values/iron.json", Files.readString(root.resolve(MACHINE_RECIPE)));
        assertEquals("CF1309", assertThrows(DiagnosticException.class, this::generateOne).diagnostics().get(0).code());
    }

    @Test
    void writesTooltipKeysUnchangedToOldLangFiles() throws Exception {
        write("src/common/resources/crossforge/lang/ja_jp.json", "{ \"item.testmod.hammer\": \"a\", \"item.testmod.hammer.uses\": \"b %s\" }");
        generate("forge-1.12.2");
        assertEquals("item.testmod.hammer.name=a\nitem.testmod.hammer.uses.name=b %s\nitem.testmod.hammer.uses=b %s\n",
                Files.readString(root.resolve(".crossforge/targets/forge-1.12.2/generated/resources/assets/testmod/lang/ja_jp.lang")));
    }

    @Test
    void rejectsLineBreaksThatOldLangFilesCannotHold() throws Exception {
        write("src/common/resources/crossforge/lang/ja_jp.json", "{ \"message.testmod.hit\": \"a\\nb\" }");
        assertEquals("CF1303", assertThrows(DiagnosticException.class, () -> generate("forge-1.12.2")).diagnostics().get(0).code());
    }

    @Test
    void tellsWhichCapabilitiesTheResourcesNeed() throws Exception {
        assertEquals(Map.ofEntries(
                Map.entry("block.state", BLOCK_STATE),
                Map.entry("content.lang", "src/common/resources/crossforge/lang/ja_jp.json"),
                Map.entry("content.model.block", "src/common/resources/crossforge/models/block/bell.json"),
                Map.entry("content.model.item", "src/common/resources/crossforge/models/item/hammer.json"),
                Map.entry("content.recipe.crafting", "src/common/resources/crossforge/recipes/alloy.json"),
                Map.entry("content.recipe.group", "src/common/resources/crossforge/recipes/alloy.json"),
                Map.entry("content.recipe.smelting", "src/common/resources/crossforge/recipes/charcoal.json"),
                Map.entry("recipe.machine", MACHINE_RECIPE),
                Map.entry("worldgen.ore", "src/common/resources/crossforge/ores/mixed_vein.json"),
                Map.entry("mob.model", MODEL),
                Map.entry("mob.spawn", SPAWN.replace("plains", "mountains")),
                Map.entry("registry.sound", "src/common/resources/crossforge/sounds/clang.json")), requiredCapabilities());
        // 機械のレシピだけなら、クラフトのレシピの Capability は要らない
        Files.delete(root.resolve(RECIPE));
        Files.delete(root.resolve("src/common/resources/crossforge/recipes/alloy.json"));
        assertFalse(requiredCapabilities().containsKey("content.recipe.crafting"));
    }

    @Test
    void tellsWhichRecipesUseGroups() throws Exception {
        String folder = "src/common/resources/crossforge/recipes/";
        for (String name : List.of("alloy", "charcoal", "hammer", "tin_ingot", "crushing/iron")) {
            Files.delete(root.resolve(folder + name + ".json"));
        }
        String shaped = "\"type\": \"crossforge:shaped\", \"pattern\": [\"I\"], \"key\": { \"I\": %s }, \"result\": { \"item\": \"testmod:hammer\" }";
        String machine = "\"type\": \"testmod:crusher\", \"ingredients\": [{ \"item\": %s }], \"results\": [{ \"item\": \"cf:stick\" }], \"duration\": 200";
        for (String recipe : List.of(shaped, machine,
                "\"type\": \"crossforge:shapeless\", \"ingredients\": [\"cf:stick\", %s], \"result\": { \"item\": \"testmod:hammer\" }",
                "\"type\": \"crossforge:smelting\", \"ingredient\": %s, \"result\": { \"item\": \"testmod:hammer\" }")) {
            for (String group : List.of("\"cf:ingots/tin\"", "\"cf:logs\"", "[\"cf:iron_ingot\", \"cf:ingots/tin\"]")) {
                write(RECIPE, "{ " + recipe.formatted(group) + " }");
                assertEquals(List.of(), generateOne());
                assertEquals(RECIPE, requiredCapabilities().get("content.recipe.group"), recipe + group);
            }
            for (String item : List.of("\"cf:iron_ingot\"", "\"testmod:ingots/tin\"", "[\"cf:iron_ingot\", \"cf:stick\"]")) {
                write(RECIPE, "{ " + recipe.formatted(item) + " }");
                assertEquals(List.of(), generateOne());
                assertFalse(requiredCapabilities().containsKey("content.recipe.group"), recipe + item);
            }
        }
    }

    @Test
    void ignoresFilesTheOsCreates() throws Exception {
        for (String name : List.of(".DS_Store", "._hammer.png", "Thumbs.db", "desktop.ini", ".gitkeep", ".thumbnails/hammer.png")) {
            write("src/common/resources/crossforge/textures/item/" + name, "");
        }
        assertEquals(List.of(), generate());
    }

    @Test
    void readsResourcesWithABom() throws Exception {
        Path lang = root.resolve("src/common/resources/crossforge/lang/ja_jp.json");
        Files.writeString(lang, "\uFEFF" + Files.readString(lang));
        assertEquals(List.of(), generate());
    }

    @Test
    void asksForUtf8Resources() throws Exception {
        Path lang = root.resolve("src/common/resources/crossforge/lang/ja_jp.json");
        Files.write(lang, "{ \"item.testmod.hammer\": \"\u30cf\u30f3\u30de\u30fc\" }".getBytes("Shift_JIS"));
        Diagnostic error = assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0);
        assertEquals("CF1303", error.code());
        assertEquals("src/common/resources/crossforge/lang/ja_jp.json", error.location());
    }

    @Test
    void warnsAboutMissingTextures() throws Exception {
        Files.delete(root.resolve("src/common/resources/crossforge/textures/item/hammer.png"));
        // ハンマーと、同じテクスチャを使う plain と layered のアイテムモデル
        assertEquals(List.of("CF1304", "CF1304", "CF1304"), generate().stream().map(Diagnostic::code).toList());
    }

    @Test
    void rejectsUnsupportedConfiguration() throws Exception {
        assertEquals("CF1001", errorAfterReplacing("\"neoforge-1.21.1\"", "\"forge-1.7.10\"", "forge-1.7.10"));
        assertEquals("CF1002", errorAfterReplacing("\"registry\"", "\"rendering\"", "forge-1.16.5"));
        // API 1 の MOD は、API 2 のモジュールを使えない
        assertEquals("CF1002", errorAfterReplacing("api = \"2.0\"", "api = \"1.1\"", "forge-1.16.5"));
        write("src/common/resources/crossforge/advancements/hammer.json", "{}");
        assertEquals("CF1302", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code());
    }

    /** ローダーに知らせる依存は、全ターゲットの golden にある。 */
    @Test
    void compilesAgainstTheExportsOfOtherMods() throws Exception {
        generate();
        String common = Files.readString(root.resolve(".crossforge/common/build.gradle.kts"));
        assertTrue(common.contains("""
                        from("../../libs/othermod/.crossforge/common/build/classes/java/main")
                        include("com/example/other/api/*.class")
                """), common);
        assertTrue(common.contains("libraries(files(\"../../libs/othermod/.crossforge/common/build/classes/java$version\"))"), common);
        String target = Files.readString(root.resolve(".crossforge/targets/forge-1.16.5/build.gradle.kts"));
        assertTrue(target.contains("runtimeOnly(files(\"../../../libs/othermod/build/crossforge/othermod-1.2.0-forge-1.16.5.jar\"))"), target);

        // ほかの MOD のアイテムは、対応表を引かずに、そのまま使う
        write(RECIPE, Files.readString(root.resolve(RECIPE)).replace("cf:stick", "othermod:rod"));
        assertEquals(List.of(), generate());
        assertTrue(Files.readString(root.resolve(GENERATED_RECIPE)).contains("othermod:rod"));

        // 何も見せない MOD は、登録したものだけを使う。全部を見せてはいけない
        String other = Files.readString(root.resolve("libs/othermod/crossforge.toml"));
        write("libs/othermod/crossforge.toml", other.replace("exports = [\"com.example.other.api\"]", ""));
        generate();
        assertTrue(Files.readString(root.resolve(".crossforge/common/build.gradle.kts")).contains("include(\"none\")"));
    }

    @Test
    void ideProjectNeverOverwritesUserFiles() throws Exception {
        ModProject project = ModProject.load(root);
        ProjectGenerator generator = new ProjectGenerator("file:///repo/");
        generator.generateIde(project);
        generator.generateIde(project);
        assertTrue(Files.readString(root.resolve("settings.gradle.kts")).contains("includeBuild(\".crossforge/targets/neoforge-26.2\")"));
        assertTrue(Files.exists(root.resolve(".idea/runConfigurations/crossforge_neoforge_26_2_Server.xml")));
        write("settings.gradle.kts", "// mine");
        assertEquals("CF1005", assertThrows(DiagnosticException.class, () -> generator.generateIde(project)).diagnostics().get(0).code());
        assertEquals("// mine", Files.readString(root.resolve("settings.gradle.kts")));
        Files.write(root.resolve("settings.gradle.kts"), "// \u81ea\u4f5c".getBytes("Shift_JIS"));
        assertEquals("CF1005", assertThrows(DiagnosticException.class, () -> generator.generateIde(project)).diagnostics().get(0).code());
    }

    @Test
    void refusesToWriteOutsideTheOutputFolder() {
        GeneratedFiles files = new GeneratedFiles(root, root.resolve("out"));
        assertThrows(IllegalArgumentException.class, () -> files.write("../evil.txt", ""));
        assertThrows(IllegalArgumentException.class, () -> files.write("generated/../../evil.txt", ""));
        assertFalse(Files.exists(root.resolve("evil.txt")));
    }

    @Test
    void refusesToFollowLinks() throws Exception {
        Path outside = Files.createDirectories(root.resolve("outside"));
        Path project = Files.createDirectories(root.resolve("mod"));
        link(project.resolve(".crossforge"), outside);
        GeneratedFiles files = new GeneratedFiles(project, project.resolve(".crossforge/common"));
        assertEquals("CF1006", assertThrows(DiagnosticException.class, () -> files.write("build.gradle.kts", "")).diagnostics().get(0).code());
        assertFalse(Files.exists(outside.resolve("common")));
    }

    @Test
    void neverDeletesThroughLinks() throws Exception {
        generate();
        write("outside/precious.txt", "keep");
        link(root.resolve(".crossforge/targets/neoforge-26.2/generated/resources/linked"), root.resolve("outside"));
        assertEquals("CF1006", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code());
        assertEquals("keep", Files.readString(root.resolve("outside/precious.txt")));
    }

    @Test
    void replacesHardLinksInsteadOfWritingThroughThem() throws Exception {
        generate();
        Path recipe = root.resolve(".crossforge/targets/neoforge-26.2/generated/resources/data/testmod/recipe/hammer.json");
        String expected = Files.readString(recipe);
        write("outside/precious.txt", "keep");
        Files.delete(recipe);
        Files.createLink(recipe, root.resolve("outside/precious.txt"));
        generate();
        assertEquals("keep", Files.readString(root.resolve("outside/precious.txt")));
        assertEquals(expected, Files.readString(recipe));
    }

    /** Windows の FileInputStream は、削除の共有を許さずに開く。エディターやウイルス対策の検査と同じく、置き換えを妨げる。 */
    @Test
    void waitsForAFileThatAnotherProgramHolds() throws Exception {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"));
        generate();
        Path recipe = root.resolve(GENERATED_RECIPE);
        write(RECIPE, Files.readString(root.resolve(RECIPE)).replace("\"count\": 2", "\"count\": 3"));
        try (java.io.FileInputStream held = new java.io.FileInputStream(recipe.toFile())) {
            assertEquals("CF1007", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code());
        }
        java.io.FileInputStream held = new java.io.FileInputStream(recipe.toFile());
        Thread release = new Thread(() -> {
            try {
                Thread.sleep(300);
                held.close();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        release.start();
        // 少し待つあいだに閉じられれば、置き換えられる
        generate();
        release.join();
        assertTrue(Files.readString(recipe).contains("\"count\": 3"));
    }

    @Test
    void keepsPermissionsWhenReplacingFiles() throws Exception {
        assumeTrue(java.nio.file.FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
        generate();
        Path recipe = root.resolve(GENERATED_RECIPE);
        Path plain = Files.write(root.resolve("plain.txt"), new byte[0]);
        assertEquals(Files.getPosixFilePermissions(plain), Files.getPosixFilePermissions(recipe));
        java.util.Set<java.nio.file.attribute.PosixFilePermission> chosen = java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-x---");
        Files.setPosixFilePermissions(recipe, chosen);
        write(RECIPE, Files.readString(root.resolve(RECIPE)).replace("\"count\": 2", "\"count\": 3"));
        generate();
        assertEquals(chosen, Files.getPosixFilePermissions(recipe));
    }

    /** Windows では、管理者権限なしで作れるジャンクションを使う。 */
    private static void link(Path link, Path target) throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            assertEquals(0, new ProcessBuilder("cmd", "/c", "mklink", "/J", link.toString(), target.toString()).start().waitFor());
        } else {
            Files.createSymbolicLink(link, target);
        }
    }

    private String errorAfterReplacing(String from, String to, String target) throws IOException {
        String original = Files.readString(root.resolve(ModProject.FILE));
        write(ModProject.FILE, original.replace(from, to));
        String code = assertThrows(DiagnosticException.class, () -> generate(target)).diagnostics().get(0).code();
        write(ModProject.FILE, original);
        return code;
    }

    /** 1 つの誤りを 1 度だけ知らせるかも見るので、2 つで作る。全部を書き出すと長くかかるので、ほかのターゲットの中身を見るテストは名前を渡す。 */
    private List<Diagnostic> generate() throws IOException {
        return generate("forge-1.16.5", "neoforge-26.2");
    }

    private List<Diagnostic> generate(String... targets) throws IOException {
        ModProject all = ModProject.load(root);
        Map<String, Map<String, String>> chosen = new LinkedHashMap<>();
        for (String target : targets) {
            chosen.put(target, all.targets().get(target));
        }
        return generate(new ModProject(all.root(), all.id(), all.name(), all.version(), all.entrypoint(), all.license(), all.exports(), all.api(), all.modules(), all.dependencies(), chosen));
    }

    /** 誤りをくり返して調べるところでは、1 つだけを作る。1.16.5 は、使える総称がいちばん少ない（原石が無い）。 */
    private List<Diagnostic> generateOne() throws IOException {
        return generate(ModProject.load(root).only("forge-1.16.5"));
    }

    private static List<Diagnostic> generate(ModProject project) throws IOException {
        return new ProjectGenerator("file:///repo$x/").generate(project, new NeutralResources(project));
    }

    private void writePng(String texture, int width, int height) throws IOException {
        Path file = root.resolve("src/common/resources/crossforge/textures/" + texture + ".png");
        Files.createDirectories(file.getParent());
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", file.toFile());
    }

    private void write(String path, String text) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private Map<String, String> requiredCapabilities() throws IOException {
        ModProject project = ModProject.load(root);
        return new NeutralResources(project).requiredCapabilities(project.id());
    }

    private static Path fixture(String name) throws URISyntaxException {
        return Path.of(ProjectGeneratorTest.class.getResource(name).toURI());
    }

    private static Map<String, String> read(Path folder) throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path file : walk.filter(path -> Files.isRegularFile(path) && !path.toString().endsWith(".png")).toList()) {
                files.put(folder.relativize(file).toString().replace('\\', '/'), Files.readString(file));
            }
        }
        return files;
    }
}
