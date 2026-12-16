package dev.crossforge.project;

import java.util.List;

/**
 * 番号つきの診断（設計書 15 章）。番号、原因、場所、取れる手段を持つ。
 *
 * @param location 無ければ null
 */
public record Diagnostic(Severity severity, String code, String message, String location, List<String> help) {
    public enum Severity {
        ERROR, WARNING
    }

    public static Diagnostic error(String code, String message, String location, String... help) {
        return new Diagnostic(Severity.ERROR, code, message, location, List.of(help));
    }

    public static Diagnostic warning(String code, String message, String location, String... help) {
        return new Diagnostic(Severity.WARNING, code, message, location, List.of(help));
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder(severity == Severity.ERROR ? "error" : "warning")
                .append('[').append(code).append("]: ").append(message);
        if (location != null) {
            text.append("\n  --> ").append(location);
        }
        help.forEach(line -> text.append("\n   = ").append(line));
        return text.toString();
    }
}
