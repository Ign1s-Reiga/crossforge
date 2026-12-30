package net.reiga7953.crossforge.cli;

import net.reiga7953.crossforge.project.DiagnosticException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Gradle を起動する前に終わる部分だけを調べる。ビルド全体は TCK の手順で確かめる。 */
class ProjectBuildTest {
    private static final String JAR = "build/crossforge/examplemod-1.0-neoforge-26.2.jar";

    @TempDir
    Path temp;
    Path root;

    @BeforeEach
    void writeProject() throws Exception {
        root = Files.createDirectories(temp.resolve("mod"));
        // 対応していない API の版にして、Gradle を起動する前に止める
        writeProject("9.9");
    }

    private void writeProject(String api) throws Exception {
        Files.writeString(root.resolve("crossforge.toml"), """
                [mod]
                id = "examplemod"
                name = "Example"
                version = "1.0"
                entrypoint = "com.example.ExampleMod"
                license = "MIT"
                [crossforge]
                api = "%s"
                modules = ["core"]
                [targets."neoforge-26.2"]
                neoforge = "26.2.0.95"
                """.formatted(api));
    }

    @Test
    void removesThePreviousOutputEvenWhenItStopsEarly() throws Exception {
        for (String old : new String[] {JAR, "build/crossforge/examplemod-0.9-forge-1.12.2.jar", "build/crossforge/report.json"}) {
            write(root.resolve(old));
        }
        write(root.resolve("build/crossforge/notes.txt"));
        assertEquals("CF1002", code());
        try (var left = Files.list(root.resolve("build/crossforge"))) {
            assertEquals(java.util.List.of("notes.txt"), left.map(file -> file.getFileName().toString()).toList());
        }
    }

    @Test
    void keepsTheOutputOfOtherTargetsWhenOnlyOneIsBuilt() throws Exception {
        write(root.resolve(JAR));
        write(root.resolve("build/crossforge/examplemod-1.0-forge-1.21.1.jar"));
        write(root.resolve("build/crossforge/examplemod-1.0-neoforge-1.21.1.jar"));
        assertEquals("CF1002", code("neoforge-26.2"));
        assertFalse(Files.exists(root.resolve(JAR)));
        assertTrue(Files.exists(root.resolve("build/crossforge/examplemod-1.0-forge-1.21.1.jar")));
        assertTrue(Files.exists(root.resolve("build/crossforge/examplemod-1.0-neoforge-1.21.1.jar")));
    }

    /** 知らない名前も、この MOD に無いターゲットも、何も消さずに断る。 */
    @Test
    void refusesATargetThatCannotBeBuilt() throws Exception {
        write(root.resolve(JAR));
        assertEquals("CF1001", code("neoforge-0.1"));
        assertEquals("CF1001", code("forge-1.21.1"));
        assertTrue(Files.exists(root.resolve(JAR)));
    }

    /** 前提の MOD の JAR が無ければ、Gradle を起動する前に、ビルドのしかたを示して止める。 */
    @Test
    void asksToBuildTheModsItDependsOn() throws Exception {
        writeProject("2.0");
        Path other = Files.createDirectories(temp.resolve("other"));
        Files.writeString(other.resolve("crossforge.toml"), Files.readString(root.resolve("crossforge.toml")).replace("examplemod", "othermod"));
        Files.writeString(root.resolve("crossforge.toml"), Files.readString(root.resolve("crossforge.toml"))
                + "[dependencies.othermod]\nproject = \"../other\"\nversion = \"[1.0,)\"\n");
        var error = assertThrows(DiagnosticException.class, () -> new ProjectBuild(root, "file:///repo/", null).build()).diagnostics().get(0);
        assertEquals("CF1008 crossforge.toml:12", error.code() + " " + error.location());
        assertTrue(error.help().get(0).endsWith("--project " + other.toRealPath() + " --target neoforge-26.2"), error.toString());
        assertFalse(Files.exists(root.resolve(".crossforge/logs/common.log")));
    }

    @Test
    void stopsAtAFolderWithTheNameOfAnOutput() throws Exception {
        Files.createDirectories(root.resolve("build/crossforge/report.json"));
        assertEquals("CF1005", code());
        assertTrue(Files.isDirectory(root.resolve("build/crossforge/report.json")));
    }

    @Test
    void neverTouchesFilesThroughALinkedOutputFolder() throws Exception {
        Path outside = Files.createDirectories(temp.resolve("outside"));
        write(outside.resolve("crossforge/examplemod-1.0-neoforge-26.2.jar"));
        link(root.resolve("build"), outside);
        assertEquals("CF1006", code());
        assertEquals("keep", Files.readString(outside.resolve("crossforge/examplemod-1.0-neoforge-26.2.jar")));
    }

    /** Gradle が書くフォルダにリンクがあれば、Gradle を起動する前に止める。 */
    @Test
    void neverStartsGradleOverALinkedBuildFolder() throws Exception {
        writeProject("2.0");
        Path outside = Files.createDirectories(temp.resolve("outside"));
        write(outside.resolve("classes/keep.txt"));
        Files.createDirectories(root.resolve(".crossforge/common"));
        link(root.resolve(".crossforge/common/build"), outside);
        assertEquals("CF1006", code());
        assertEquals("keep", Files.readString(outside.resolve("classes/keep.txt")));
        assertFalse(Files.exists(root.resolve(".crossforge/logs/common.log")));
    }

    /** 先が消えたリンクも、リンクそのものは残っているので止める。 */
    @Test
    void stopsAtALinkWhoseTargetIsGone() throws Exception {
        writeProject("2.0");
        Path gone = Files.createDirectories(temp.resolve("gone"));
        Files.createDirectories(root.resolve(".crossforge/common"));
        link(root.resolve(".crossforge/common/build"), gone);
        Files.delete(gone);
        assertEquals("CF1006", code());
        assertFalse(Files.exists(gone));
    }

    /** 読めないフォルダは、リンクかどうかを確かめられないので止める。権限で読めなくできる POSIX でだけ調べる。 */
    @Test
    void stopsAtAFolderItCannotRead() throws Exception {
        assumeTrue(java.nio.file.FileSystems.getDefault().supportedFileAttributeViews().contains("posix")
                && !"root".equals(System.getProperty("user.name")));
        writeProject("2.0");
        Path hidden = Files.createDirectories(root.resolve(".crossforge/common/build/hidden"));
        Files.setPosixFilePermissions(hidden, java.util.Set.of());
        try {
            assertEquals("CF1006", code());
        } finally {
            Files.setPosixFilePermissions(hidden, java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
        }
    }

    private String code() {
        return code(null);
    }

    private String code(String target) {
        return assertThrows(DiagnosticException.class, () -> new ProjectBuild(root, "file:///repo/", target).build()).diagnostics().get(0).code();
    }

    private static void write(Path file) throws Exception {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "keep");
    }

    /** Windows では、管理者権限なしで作れるジャンクションを使う。 */
    private static void link(Path link, Path target) throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            assertEquals(0, new ProcessBuilder("cmd", "/c", "mklink", "/J", link.toString(), target.toString()).start().waitFor());
        } else {
            Files.createSymbolicLink(link, target);
        }
    }
}
