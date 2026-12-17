package dev.crossforge.cli;

import dev.crossforge.project.Diagnostic;
import dev.crossforge.project.DiagnosticException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** 生成したビルドを、それぞれが持つ wrapper で起動する。 */
final class GradleRunner {
    private GradleRunner() {
    }

    /** 出力は標準出力とログの両方に流す。失敗したら CF1501 で、ログの場所を添えて止める。 */
    static void run(Path build, String task, Path log) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", build.resolve("gradle/wrapper/gradle-wrapper.jar").toString(),
                "org.gradle.wrapper.GradleWrapperMain", task, "--console=plain")
                .directory(build.toFile())
                .redirectErrorStream(true)
                .start();
        process.getOutputStream().close();
        Files.createDirectories(log.getParent());
        try (InputStream in = process.getInputStream(); OutputStream file = Files.newOutputStream(log)) {
            byte[] buffer = new byte[8192];
            for (int read; (read = in.read(buffer)) >= 0; ) {
                System.out.write(buffer, 0, read);
                System.out.flush();
                file.write(buffer, 0, read);
            }
        }
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new DiagnosticException(Diagnostic.error("CF1501",
                    build.getFileName() + " の Gradle ビルドが失敗しました（終了コード " + exitCode + "）", log.toString(), "ログの「What went wrong」に原因があります"));
        }
    }
}
