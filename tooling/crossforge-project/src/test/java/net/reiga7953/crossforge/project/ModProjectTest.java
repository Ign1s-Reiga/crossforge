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
