package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ProjectGeneratorTest {
    private static final String RECIPE = "src/common/resources/crossforge/recipes/hammer.json";
    private static final String GENERATED_RECIPE = ".crossforge/targets/neoforge-26.2/generated/resources/data/testmod/recipe/hammer.json";

    @TempDir
    Path root;

    @BeforeEach
    void copyFixture() throws Exception {
        for (Map.Entry<String, String> file : read(fixture("/project")).entrySet()) {
            write(file.getKey(), file.getValue());
        }
        for (String texture : List.of("item/hammer", "block/bell")) {
            Path file = root.resolve("src/common/resources/crossforge/textures/" + texture + ".png");
            Files.createDirectories(file.getParent());
            Files.write(file, new byte[] {1, 2, 3});
        }
    }

    /** 期待値は src/test/resources/golden。出力を変えたら、差分を確認して期待値も直す。 */
    @ParameterizedTest
    @ValueSource(strings = {"forge-1.12.2", "neoforge-1.21.1", "neoforge-26.2"})
    void matchesGoldenFiles(String target) throws Exception {
        assertEquals(List.of(), generate());
        Path generated = root.resolve(".crossforge/targets").resolve(target).resolve("generated");
        for (String texture : target.startsWith("forge") ? List.of("items/hammer", "blocks/bell") : List.of("item/hammer", "block/bell")) {
            Files.delete(generated.resolve("resources/assets/testmod/textures/" + texture + ".png"));
        }
        String range = Generation.runtimeRange(new ToolVersions().get("crossforge"), "2.0");
        Map<String, String> actual = read(generated);
        actual.replaceAll((path, text) -> text.replace(range, "[<crossforge>,3.0)"));
        assertEquals(read(fixture("/golden/" + target)), actual);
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
        assertTrue(Files.readString(root.resolve(".crossforge/common/build.gradle.kts")).contains(":crossforge-networking:"));
    }

    @Test
    void buildScriptsUseCatalogVersionsAndSettings() throws Exception {
        generate();
        String forge = Files.readString(root.resolve(".crossforge/targets/forge-1.12.2/build.gradle.kts"));
        assertTrue(forge.contains("JavaLanguageVersion.of(8)") && forge.contains("mcpMappingVersion.set(\"39\")") && forge.contains(":dev\")"), forge);
        String neoforge = Files.readString(root.resolve(".crossforge/targets/neoforge-26.2/build.gradle.kts"));
        assertTrue(neoforge.contains("JavaLanguageVersion.of(25)") && neoforge.contains("version = \"26.2.0.95\""), neoforge);
        assertTrue(neoforge.contains("maven(\"file:///repo\\$x/\")"), neoforge);
        assertTrue(Files.exists(root.resolve(".crossforge/common/gradle/wrapper/gradle-wrapper.jar")));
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
        write(RECIPE, recipe.replace("crossforge:shaped", "crossforge:shapeless"));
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
            List<Diagnostic> errors = assertThrows(DiagnosticException.class, this::generate).diagnostics();
            assertEquals(List.of("CF1303"), errors.stream().map(Diagnostic::code).toList(), change[1]);
        }
        write(RECIPE, recipe.replace("\"count\": 2", "\"count\": 0"));
        assertEquals(RECIPE + ":5", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).location());
        write(RECIPE, recipe.replace(pattern, "[\"  \", \"  \"]").replaceAll("\"key\": \\{[^}]*}", "\"key\": {}"));
        assertEquals("CF1303", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code());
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
    void reportsContentMissingFromOneTarget() throws Exception {
        String recipe = Files.readString(root.resolve(RECIPE));
        write(RECIPE, recipe.replace("cf:stick", "cf:copper_ingot"));
        List<Diagnostic> errors = assertThrows(DiagnosticException.class, this::generate).diagnostics();
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).message().contains("forge-1.12.2 に存在しません"), errors.toString());
        // 鉱石辞書は、ほかの MOD が登録していれば使えるので、止めずに知らせる
        write(RECIPE, recipe.replace("cf:stick", "cf:ingots/copper"));
        assertEquals(List.of("CF1305"), generate().stream().map(Diagnostic::code).toList());
    }

    @Test
    void warnsAboutMissingTextures() throws Exception {
        Files.delete(root.resolve("src/common/resources/crossforge/textures/item/hammer.png"));
        // ハンマーと、同じテクスチャを使う plain のアイテムモデル
        assertEquals(List.of("CF1304", "CF1304"), generate().stream().map(Diagnostic::code).toList());
    }

    @Test
    void rejectsUnsupportedConfiguration() throws Exception {
        assertEquals("CF1001", errorAfterReplacing("forge-1.12.2", "forge-1.7.10"));
        assertEquals("CF1002", errorAfterReplacing("14.23.5.2847", "14.23.5.2860"));
        assertEquals("CF1002", errorAfterReplacing("mcp =", "mapping ="));
        assertEquals("CF1002", errorAfterReplacing("\"registry\"", "\"rendering\""));
        // API 1 の MOD は、API 2 のモジュールを使えない
        assertEquals("CF1002", errorAfterReplacing("api = \"2.0\"", "api = \"1.1\""));
        write("src/common/resources/crossforge/blockstates/hammer.json", "{}");
        assertEquals("CF1302", assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code());
    }

    @Test
    void ideProjectNeverOverwritesUserFiles() throws Exception {
        ModProject project = ModProject.load(root);
        ProjectGenerator generator = new ProjectGenerator("file:///repo/");
        generator.generateIde(project);
        generator.generateIde(project);
        assertTrue(Files.readString(root.resolve("settings.gradle.kts")).contains("includeBuild(\".crossforge/targets/neoforge-26.2\")"));
        assertTrue(Files.exists(root.resolve(".idea/runConfigurations/crossforge_forge_1_12_2_Server.xml")));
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
        link(root.resolve(".crossforge/targets/forge-1.12.2/generated/resources/linked"), root.resolve("outside"));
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

    private String errorAfterReplacing(String from, String to) throws IOException {
        String original = Files.readString(root.resolve(ModProject.FILE));
        write(ModProject.FILE, original.replace(from, to));
        String code = assertThrows(DiagnosticException.class, this::generate).diagnostics().get(0).code();
        write(ModProject.FILE, original);
        return code;
    }

    private List<Diagnostic> generate() throws IOException {
        ModProject project = ModProject.load(root);
        return new ProjectGenerator("file:///repo$x/").generate(project, new NeutralResources(project));
    }

    private void write(String path, String text) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static Path fixture(String name) throws URISyntaxException {
        return Path.of(ProjectGeneratorTest.class.getResource(name).toURI());
    }

    private static Map<String, String> read(Path folder) throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                files.put(folder.relativize(file).toString().replace('\\', '/'), Files.readString(file));
            }
        }
        return files;
    }
}
