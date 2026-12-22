package net.reiga7953.crossforge2.api;

/** 機能ごとの対応状態（設計書 13 章）。 */
public enum CapabilityStatus {
    /** プラットフォームに同じ概念がある。 */
    NATIVE,
    /** 別の仕組みに写すが、観測できる挙動は同じ。 */
    ADAPTED,
    /** ランタイムが自前で再現する。 */
    EMULATED,
    /** 動くが既知の差がある。 */
    LIMITED,
    /** 提供しない。 */
    UNSUPPORTED,
    /** ターゲット固有実装が必要。 */
    TARGET_SPECIFIC;

    /** 共通コードからそのまま使ってよい状態かどうか。 */
    public boolean isUsable() {
        return this == NATIVE || this == ADAPTED || this == EMULATED || this == LIMITED;
    }
}
