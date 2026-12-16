package dev.crossforge.api.event;

/**
 * 使用の結果。現代版の 4 値に合わせる。
 * forge-1.12.2 は CONSUME を SUCCESS として扱う（Capability Matrix の item.use に limited として記録）。
 */
public enum UseResult {
    SUCCESS,
    CONSUME,
    PASS,
    FAIL
}
