package net.reiga7953.crossforge.cli;

import net.reiga7953.crossforge.generator.ToolVersions;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 生成したビルドを、それぞれが持つ wrapper で起動する。 */
final class GradleRunner {
    private static final Pattern COMPILE_ERROR = Pattern.compile("(?m)^\\s*(.+\\.java):(\\d+): (?:error|エラー): (.+?)\\s*$");
    /** 「What went wrong」の欄で、原因を順にたどっている行。 */
    private static final Pattern CAUSE = Pattern.compile("(?m)^ *> (.+?)\\s*$");

    private GradleRunner() {
    }

    /**
     * 出力は標準出力とログの両方に流す。失敗したら CF1501 で止める。
     *
     * @param javaOptions Gradle と、そこから起動する Java に渡す JAVA_TOOL_OPTIONS。空なら何も足さない
     * @param location 失敗したときに示す、crossforge.toml の中の場所
     */
    static void run(ModProject project, Path build, String task, String javaOptions, Path log, String location) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", build.resolve("gradle/wrapper/gradle-wrapper.jar").toString(),
                "org.gradle.wrapper.GradleWrapperMain", task, "--console=plain")
                .directory(build.toFile())
                .redirectErrorStream(true);
        if (!javaOptions.isEmpty()) {
            builder.environment().merge("JAVA_TOOL_OPTIONS", javaOptions, (own, added) -> own + " " + added);
        }
        Process process = builder.start();
        process.getOutputStream().close();
        Files.createDirectories(log.getParent());
        // 前回のログに上書きしない。ハードリンクだった場合に、共有している中身を書き換えない
        Files.deleteIfExists(log);
        try (InputStream in = process.getInputStream(); OutputStream file = Files.newOutputStream(log, StandardOpenOption.CREATE_NEW)) {
            byte[] buffer = new byte[8192];
            for (int read; (read = in.read(buffer)) >= 0; ) {
                System.out.write(buffer, 0, read);
                System.out.flush();
                file.write(buffer, 0, read);
            }
        }
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            String output = decode(Files.readAllBytes(log), Charset.forName(System.getProperty("native.encoding")));
            throw new DiagnosticException(explain(project, build.getFileName() + " の Gradle ビルドが失敗しました（終了コード " + exitCode + "）",
                    output, log, location));
        }
    }

    /** Gradle の出力は、環境によって UTF-8 か OS の文字コードになる。化けた文字があっても、診断は止めない。 */
    static String decode(byte[] output, Charset nativeEncoding) {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(output)).toString();
        } catch (CharacterCodingException e) {
            return new String(output, nativeEncoding);
        }
    }

    /** 失敗したビルドの出力から、MOD の作者が書いたファイルの場所を示す診断を作る。 */
    static List<Diagnostic> explain(ModProject project, String summary, String output, Path log, String location) {
        // 共通コードを下げるタスクは、見つけた問題を診断の形で表示する
        List<Diagnostic> diagnostics = new ArrayList<>(Diagnostic.parse(output));
        Matcher error = COMPILE_ERROR.matcher(output);
        while (error.find()) {
            Path file = path(error.group(1));
            String place = file == null ? error.group(1) : (file.startsWith(project.root()) ? project.root().relativize(file) : file).toString();
            // 生成したコードの内容を決めているのは crossforge.toml
            diagnostics.add(file != null && file.startsWith(project.work())
                    ? Diagnostic.error("CF1501", "生成したコードをコンパイルできません: " + error.group(3), location, "生成したコード: " + file + ":" + error.group(2))
                    : Diagnostic.error("CF1501", "コンパイルできません: " + error.group(3), place.replace('\\', '/') + ":" + error.group(2),
                            "共通コードは Java " + new ToolVersions().get("java.common") + " と CrossForge の API だけで書きます。使う API モジュールは crossforge.toml の modules に並べます"));
        }
        if (!diagnostics.isEmpty()) {
            diagnostics.add(Diagnostic.error("CF1501", summary, log.toString(), "上のエラーを直します"));
        } else {
            int reason = Math.max(0, output.indexOf("* What went wrong:"));
            int end = output.indexOf("* Try:", reason);
            diagnostics.add(Diagnostic.error("CF1501", summary, location, "元のログ: " + log,
                    CAUSE.matcher(output.substring(reason, end < 0 ? output.length() : end)).results()
                            .map(cause -> "原因: " + cause.group(1)).distinct().toArray(String[]::new)));
        }
        // Gradle は同じコンパイルエラーを、出た場所と最後のまとめの 2 回表示する
        return diagnostics.stream().distinct().toList();
    }

    /** 文字コードが合わずに化けたパスは、パスとして読めない。そのときは null。 */
    private static Path path(String text) {
        try {
            return Path.of(text).normalize();
        } catch (InvalidPathException e) {
            return null;
        }
    }
}
