package net.reiga7953.crossforge2.runtime;

/** 番号つきの実行時エラー（設計書 15 章）。場所はスタックトレースが示す。 */
public final class CrossForgeException extends IllegalStateException {
    private final String code;

    /** @param help 取れる手段 */
    public CrossForgeException(String code, String message, String help) {
        super("[" + code + "] " + message + "（対処: " + help + "）");
        this.code = code;
    }

    public String code() {
        return code;
    }
}
