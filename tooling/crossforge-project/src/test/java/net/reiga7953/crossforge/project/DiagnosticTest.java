package net.reiga7953.crossforge.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiagnosticTest {
    @TempDir
    Path root;

    private static String render(Path root, String location) {
        return Diagnostic.error("CF0000", "原因", location, "手段 1", "手段 2").render(root);
    }

    @Test
    void showsTheSourceLine() throws IOException {
        Files.writeString(root.resolve("a.txt"), "1\n".repeat(9) + "  here\n");
        assertEquals("""
                error[CF0000]: 原因
                  --> a.txt:10
                   |
                10 |   here
                   |
                   = 手段 1
                   = 手段 2""", render(root, "a.txt:10"));
    }

    @Test
    void omitsTheSourceLineWhenItIsNotAvailable() throws IOException {
        Files.writeString(root.resolve("a.txt"), "1\n");
        Files.write(root.resolve("binary"), new byte[] {(byte) 0xff, (byte) 0xfe, '\n'});
        for (String location : new String[] {"a.txt", "a.txt:2", "missing.txt:1", "binary:1"}) {
            assertEquals("error[CF0000]: 原因\n  --> " + location + "\n   = 手段 1\n   = 手段 2", render(root, location));
        }
    }

    /** Gradle の中で動く道具の診断は、ほかの出力に混ざって届く。 */
    @Test
    void readsBackWhatItRendered() throws IOException {
        Files.writeString(root.resolve("a.txt"), "1\n".repeat(9) + "  | = here\n");
        List<Diagnostic> diagnostics = List.of(Diagnostic.error("CF1503", "原因 --> x", "a.txt:10", "手段 1", "手段 2"),
                Diagnostic.warning("CF1202", "行の無いもの", "a.txt", "手段"));
        String output = "> Task :downgradeJava8 FAILED\n" + diagnostics.get(0).render(root) + "\n" + diagnostics.get(1).render(root)
                + "\n\nFAILURE: Build failed with an exception.\n";
        assertEquals(diagnostics, Diagnostic.parse(output));
        assertEquals(diagnostics, Diagnostic.parse(output.replace("\n", "\r\n")));
    }

    @Test
    void locatesText() throws IOException {
        Path file = Files.writeString(root.resolve("a.txt"), "x\nkey = 1\n");
        assertEquals("a.txt:2", Diagnostic.locate(file, "a.txt", "key"));
        assertEquals("a.txt", Diagnostic.locate(file, "a.txt", "other"));
    }
}
