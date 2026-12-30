package net.reiga7953.crossforge.downgrader;

import net.reiga7953.crossforge.project.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DowngraderTest {
    private static final Path STUBS = Path.of(System.getProperty("stubs"));
    private static final Path HELPERS = Path.of(System.getProperty("helpers.java8"));

    @TempDir
    Path folder;

    /** パッケージ sample の 1 ファイルを Java 17 向けにコンパイルし、中身の並びと時刻を time で変えた JAR にする。 */
    private Path jar(String source, long time) throws IOException {
        Path root = Files.createDirectories(folder.resolve("in " + time));
        Path file = Files.writeString(root.resolve("Sample.java"), "package sample;\n" + source);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "17", "-d", root.toString(), file.toString()));
        Path jar = root.resolve("sample.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar)); Stream<Path> classes = Files.list(root.resolve("sample"))) {
            List<Path> order = classes.sorted((a, b) -> time > 0 ? a.compareTo(b) : b.compareTo(a)).toList();
            for (Path path : order) {
                ZipEntry entry = new ZipEntry("sample/" + path.getFileName());
                entry.setTime(time);
                zip.putNextEntry(entry);
                zip.write(Files.readAllBytes(path));
            }
        }
        return jar;
    }

    private static List<Diagnostic> downgrade(Path input, Path output) throws IOException {
        return Downgrader.downgrade(8, input, output, STUBS, List.of(), List.of(HELPERS), "src");
    }

    @Test
    void writesTheSameBytesWithReferencesToTheMovedHelpers() throws IOException {
        String source = "public record Sample(int a) { record Other(String b) { } }";
        Path first = folder.resolve("first.jar");
        Path second = folder.resolve("other/second.jar");
        assertEquals(List.of(), downgrade(jar(source, 1_000_000_000_000L), first));
        assertEquals(List.of(), downgrade(jar(source, 0), second));
        assertArrayEquals(Files.readAllBytes(first), Files.readAllBytes(second));
        try (ZipFile zip = new ZipFile(first.toFile())) {
            ClassReader reader = new ClassReader(zip.getInputStream(zip.getEntry("sample/Sample.class")));
            assertEquals("net/reiga7953/crossforge2/jvmdg/j16/stub/java_base/J_L_Record", reader.getSuperName());
        }
    }

    @Test
    void writesNothingWhenACheckFails() throws IOException {
        Path output = folder.resolve("out/failed.jar");
        List<Diagnostic> diagnostics = downgrade(jar("""
                record Sample(byte a) {
                    Object missing() {
                        return Character.UnicodeBlock.ADLAM;
                    }
                }
                """, 0), output);
        // 最後の 1 つは、JvmDowngrader が作った toString の中の StringBuilder.append(byte)
        assertEquals(List.of("CF1102 src/sample/Sample.java:2", "CF1503 src/sample/Sample.java:4", "CF1503 src/sample/Sample.java"),
                diagnostics.stream().map(diagnostic -> diagnostic.code() + " " + diagnostic.location()).toList());
        try (Stream<Path> files = Files.list(output.getParent())) {
            assertFalse(files.findAny().isPresent());
        }
    }
}
