package dev.crossforge.runtime;

/** 番号つきの実行時エラー（設計書 15 章）。 */
public final class CrossForgeException extends IllegalStateException {
    private final String code;

    public CrossForgeException(String code, String message) {
        super("[" + code + "] " + message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
