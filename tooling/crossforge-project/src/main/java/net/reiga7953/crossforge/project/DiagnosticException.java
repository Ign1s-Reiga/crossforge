package net.reiga7953.crossforge.project;

import java.util.List;
import java.util.stream.Collectors;

/** ビルドを止める診断。1 件以上のエラーを持つ。 */
public final class DiagnosticException extends RuntimeException {
    private final List<Diagnostic> diagnostics;

    public DiagnosticException(List<Diagnostic> diagnostics) {
        super(diagnostics.stream().map(Diagnostic::toString).collect(Collectors.joining("\n")));
        this.diagnostics = List.copyOf(diagnostics);
    }

    public DiagnosticException(Diagnostic diagnostic) {
        this(List.of(diagnostic));
    }

    public List<Diagnostic> diagnostics() {
        return diagnostics;
    }
}
