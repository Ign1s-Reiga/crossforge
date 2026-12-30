package net.reiga7953.crossforge.project;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 番号つきの診断（設計書 15 章）。番号、原因、場所、取れる手段の 4 点を必ず持つ。
 *
 * @param location プロジェクトのフォルダから見たファイル。行が分かれば "ファイル:行"
 */
public record Diagnostic(Severity severity, String code, String message, String location, List<String> help) {
    private static final Pattern LINE = Pattern.compile("(.+):(\\d+)");
    /** {@link #text} の形。 */
    private static final Pattern RENDERED = Pattern.compile("(?m)^(error|warning)\\[(CF\\d+)]: (.+)\\R  --> (.+)((?:\\R *(?:\\d+ )?\\|.*)*)((?:\\R   = .+)+)");

    public enum Severity {
        ERROR, WARNING
    }

    public static Diagnostic error(String code, String message, String location, String help, String... moreHelp) {
        return new Diagnostic(Severity.ERROR, code, message, location, list(help, moreHelp));
    }

    public static Diagnostic warning(String code, String message, String location, String help, String... moreHelp) {
        return new Diagnostic(Severity.WARNING, code, message, location, list(help, moreHelp));
    }

    /** {@link #render} か {@link #toString} の出力が混ざった、別のプロセスの出力から読み戻す。 */
    public static List<Diagnostic> parse(String output) {
        return RENDERED.matcher(output).results().map(found -> new Diagnostic(Severity.valueOf(found.group(1).toUpperCase(Locale.ROOT)),
                found.group(2), found.group(3), found.group(4), found.group(6).trim().lines().map(line -> line.trim().substring(2)).toList())).toList();
    }

    private static List<String> list(String first, String... more) {
        return Stream.concat(Stream.of(first), Stream.of(more)).toList();
    }

    /**
     * text が最初に現れる行まで示した場所。見つからなければファイルだけを示す。
     * shortcut: 同じ文字列が前の行にもあるとそちらを指す。紛らわしい例が出たら、位置を持つパーサーに替える
     */
    public static String locate(Path file, String location, String text) {
        try {
            List<String> lines = Files.readAllLines(file);
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).contains(text)) {
                    return location + ":" + (i + 1);
                }
            }
            return location;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 場所が行まで分かっていれば、その行の内容を添えた表示。 */
    public String render(Path root) {
        Matcher matcher = LINE.matcher(location);
        if (!matcher.matches() || !Files.isRegularFile(root.resolve(matcher.group(1)))) {
            return toString();
        }
        String number = matcher.group(2);
        try (Stream<String> lines = Files.lines(root.resolve(matcher.group(1)))) {
            String margin = " ".repeat(number.length());
            return lines.skip(Integer.parseInt(number) - 1).findFirst()
                    .map(line -> text("\n" + margin + " |\n" + number + " | " + line + "\n" + margin + " |")).orElse(toString());
        } catch (IOException | UncheckedIOException e) {
            // 診断そのものを失わないよう、ソースを読めなくても表示は続ける
            return toString();
        }
    }

    @Override
    public String toString() {
        return text("");
    }

    private String text(String snippet) {
        StringBuilder text = new StringBuilder(severity == Severity.ERROR ? "error" : "warning")
                .append('[').append(code).append("]: ").append(message).append("\n  --> ").append(location).append(snippet);
        help.forEach(line -> text.append("\n   = ").append(line));
        return text.toString();
    }
}
