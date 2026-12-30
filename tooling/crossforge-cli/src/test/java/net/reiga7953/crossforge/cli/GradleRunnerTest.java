package net.reiga7953.crossforge.cli;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.ModProject;
import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradleRunnerTest {
    private static final Path ROOT = Path.of("mod").toAbsolutePath();
    private static final ModProject PROJECT = new ModProject(ROOT, "examplemod", "Example", "1.0", "com.example.ExampleMod", "MIT",
            List.of(), "2.0", List.of("core"), Map.of(), Map.of());

    private static List<Diagnostic> explain(String output) {
        return GradleRunner.explain(PROJECT, "失敗", output, Path.of("build.log"), "crossforge.toml:5");
    }

    @Test
    void pointsAtTheSourceOfCompileErrors() {
        String error = ROOT.resolve("src/common/java/com/example/ExampleMod.java") + ":40: エラー: シンボルを見つけられません\r\n";
        List<Diagnostic> diagnostics = explain("> Task :compileJava FAILED\r\n" + error + "* What went wrong:\r\n  " + error);
        assertEquals(List.of("src/common/java/com/example/ExampleMod.java:40", "build.log"), diagnostics.stream().map(Diagnostic::location).toList());
        assertTrue(diagnostics.get(0).message().endsWith("シンボルを見つけられません"), diagnostics.toString());
    }

    @Test
    void showsTheProblemsOfDowngrading() {
        Diagnostic problem = Diagnostic.error("CF1503", "メソッドがありません", "src/common/java/com/example/ExampleMod.java:7", "書き直す");
        List<Diagnostic> diagnostics = explain("> Task :downgradeJava8 FAILED\n" + problem + "\n* What went wrong:\n> Process finished with exit value 1\n");
        assertEquals(List.of("CF1503", "CF1501"), diagnostics.stream().map(Diagnostic::code).toList());
        assertEquals(problem, diagnostics.get(0));
    }

    @Test
    void readsOutputInUtf8OrTheNativeEncoding() {
        Charset japaneseWindows = Charset.forName("windows-31j");
        String error = "ExampleMod.java:40: エラー: シンボルを見つけられません";
        assertEquals(error, GradleRunner.decode(error.getBytes(StandardCharsets.UTF_8), japaneseWindows));
        assertEquals(error, GradleRunner.decode(error.getBytes(japaneseWindows), japaneseWindows));
    }

    @Test
    void pointsAtTheConfigurationForGeneratedCode() {
        Path generated = ROOT.resolve(".crossforge/targets/neoforge-26.2/generated/java/com/example/cfgen/ExampleModNeoForge262.java");
        assertEquals("crossforge.toml:5", explain(generated + ":9: error: cannot find symbol\n").get(0).location());
    }

    @Test
    void keepsPathsThatCannotBeRead() {
        // 文字コードが合わずに化けたパスは、Windows では ? になってパスとして読めない。どの OS でも読めない NUL で代える
        List<Diagnostic> diagnostics = explain("src/Ex\u0000mple.java:7: error: cannot find symbol\n");
        assertEquals(List.of("src/Ex\u0000mple.java:7", "build.log"), diagnostics.stream().map(Diagnostic::location).toList());
    }

    @Test
    void showsTheCausesOfOtherFailures() {
        List<Diagnostic> diagnostics = explain("""
                > Task :compileJava FAILED
                * What went wrong:
                Execution failed for task ':compileJava'.
                > Could not resolve all dependencies.
                   > Could not find net.neoforged:neoforge:1.
                   > Could not find net.neoforged:neoforge:1.
                * Try:
                > Run with --scan
                """);
        assertEquals(1, diagnostics.size());
        assertEquals(List.of("元のログ: build.log", "原因: Could not resolve all dependencies.", "原因: Could not find net.neoforged:neoforge:1."),
                diagnostics.get(0).help());
    }
}
