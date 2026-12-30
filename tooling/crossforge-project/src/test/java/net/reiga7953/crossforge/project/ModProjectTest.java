package net.reiga7953.crossforge.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModProjectTest {
    private static final String VALID = """
            [mod]
            id = "examplemod"
            name = "Example Mod"
            version = "1.0"
            entrypoint = "com.example.ExampleMod"
            license = "MIT"
            [crossforge]
            api = "2.0"
            modules = ["core", "item-data"]
            [targets."forge-1.12.2"]
            mcp = "stable_39"
            [targets."neoforge-26.2"]
            neoforge = "26.2.0.95"
            """;

    @TempDir
    Path root;

    private ModProject load(String toml) throws IOException {
        Files.writeString(root.resolve(ModProject.FILE), toml);
        return ModProject.load(root);
    }

    private List<Diagnostic> errors(String toml) {
        return assertThrows(DiagnosticException.class, () -> load(toml)).diagnostics();
    }

    @Test
    void readsEveryField() throws IOException {
        ModProject project = load(VALID);
        assertEquals("examplemod", project.id());
        assertEquals(List.of("core", "item-data"), project.modules());
        assertEquals(List.of("forge-1.12.2", "neoforge-26.2"), List.copyOf(project.targets().keySet()));
        assertEquals(Map.of("mcp", "stable_39"), project.targets().get("forge-1.12.2"));
    }

    @Test
    void rejectsValuesThatWouldEscapeGeneratedCode() {
        Diagnostic name = errors(VALID.replace("\"Example Mod\"", "'x\", modid=\"evil'")).get(0);
        assertEquals("CF1002", name.code());
        assertEquals("crossforge.toml:3", name.location());
        assertEquals("CF1002", errors(VALID.replace("Example Mod", "${evil}")).get(0).code());
        assertEquals("CF1002", errors(VALID.replace("com.example.ExampleMod", "com.example.A; evil()")).get(0).code());
        assertEquals("CF1002", errors(VALID.replace("stable_39", "x\\\"); evil(\\\"")).get(0).code());
    }

    @Test
    void rejectsTargetNamesThatAreNotPlainFolderNames() {
        for (String name : List.of("../../evil-1.0", "forge-1.12.2/..", "C:evil-1", "forge")) {
            assertEquals("CF1002", errors(VALID.replace("forge-1.12.2", name)).get(0).code(), name);
        }
        String withoutTables = VALID.substring(0, VALID.indexOf("[targets.")) + "[targets]\n\"forge-1.12.2\" = 1\n";
        assertEquals("CF1002", errors(withoutTables).get(0).code());
    }

    @Test
    void rejectsIdsUsedByTheGameAndLoaders() {
        for (String id : List.of("minecraft", "forge", "neoforge", "cf", "crossforge", "crossforge2")) {
            Diagnostic error = errors(VALID.replace("\"examplemod\"", "\"" + id + "\"")).get(0);
            assertEquals("CF1002", error.code(), id);
            assertEquals("crossforge.toml:2", error.location(), id);
        }
    }

    private static final String DEPENDENT = VALID.replace("[targets.\"forge", "[dependencies.othermod]\nproject = \"libs/other\"\nversion = \"[1.1,2.0)\"\n[targets.\"forge");

    private void writeOther(String toml) throws IOException {
        Files.createDirectories(root.resolve("libs/other"));
        Files.writeString(root.resolve("libs/other").resolve(ModProject.FILE), toml);
    }

    @Test
    void readsTheModsItDependsOn() throws IOException {
        // 互いに前提にしていても、読み込みは終わる
        writeOther(DEPENDENT.replace("othermod", "examplemod").replace("id = \"examplemod\"", "id = \"othermod\"\nexports = [\"com.example.other.api\"]")
                .replace("version = \"1.0\"", "version = \"1.10\""));
        ModProject project = load(DEPENDENT);
        ModProject.Dependency other = project.dependencies().get("othermod");
        assertEquals("[1.1,2.0)", other.range());
        assertEquals(List.of("com.example.other.api"), other.project().exports());
        assertEquals("libs/other/build/crossforge/othermod-1.10-forge-1.12.2.jar", other.jar("forge-1.12.2"));
        assertEquals(project.dependencies(), project.only("forge-1.12.2").dependencies());
        assertTrue(project.isModContent("othermod:rod") && project.isModContent("examplemod:rod") && !project.isModContent("cf:stick") && !project.isModContent("rod"));
    }

    @Test
    void rejectsModsItCannotDependOn() throws IOException {
        assertEquals("CF1008 crossforge.toml:11", place(DEPENDENT), "フォルダが無い");
        String other = VALID.replace("\"examplemod\"", "\"othermod\"").replace("version = \"1.0\"", "version = \"1.1\"");
        writeOther(other);
        load(DEPENDENT);
        writeOther(VALID);
        assertEquals("CF1008 crossforge.toml:11", place(DEPENDENT), "ID が違う");
        for (String version : List.of("1.0", "2.0", "2.0.0", "1.1-beta", "x")) {
            writeOther(other.replace("version = \"1.1\"", "version = \"" + version + "\""));
            assertEquals("CF1008 crossforge.toml:12", place(DEPENDENT), version);
        }
        writeOther(other);
        for (String[] change : new String[][] {{"[1.1,2.0)", "1.1"}, {"[1.1,2.0)", "[1.1,2.0);required:evil"}, {"libs/other", "C:/other"}, {"libs/other", "/other"},
                {"libs/other", "libs\\\\other"}, {"[dependencies.othermod]", "[dependencies.examplemod]"}, {"[dependencies.othermod]", "[dependencies.crossforge2]"},
                {"[dependencies.othermod]", "[dependencies.Other]"}, {"project =", "folder ="}, {"[dependencies.othermod]", "[[dependencies]]"}}) {
            assertEquals("CF1002", errors(DEPENDENT.replace(change[0], change[1])).get(0).code(), change[1]);
        }
        for (String exports : List.of("\"com.example\"", "[\"com.example.*\"]", "[1]")) {
            assertEquals("CF1002", errors(VALID.replace("license", "exports = " + exports + "\nlicense")).get(0).code(), exports);
        }
    }

    private String place(String toml) {
        Diagnostic error = errors(toml).get(0);
        return error.code() + " " + error.location();
    }

    @Test
    void readsUtf8WithABom() throws IOException {
        assertEquals("examplemod", load("\uFEFF" + VALID).id());
    }

    @Test
    void asksForUtf8() throws IOException {
        Files.write(root.resolve(ModProject.FILE), VALID.replace("Example Mod", "\u4f8b").getBytes("Shift_JIS"));
        Diagnostic error = assertThrows(DiagnosticException.class, () -> ModProject.load(root)).diagnostics().get(0);
        assertEquals("CF1003", error.code());
        assertEquals(ModProject.FILE, error.location());
    }

    @Test
    void reportsAllProblemsAtOnce() {
        List<Diagnostic> errors = errors("[mod]\nid = 1\n");
        assertTrue(errors.size() > 5, errors.toString());
        assertEquals("CF1003", errors("[mod\n").get(0).code());
    }
}
