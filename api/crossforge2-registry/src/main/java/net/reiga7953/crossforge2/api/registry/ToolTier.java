package net.reiga7953.crossforge2.api.registry;

/** ブロックを採るのに要る道具の等級。指定した等級か、それより上の道具でだけ採れる。 */
public enum ToolTier {
    /** 石の道具か、それより上。 */
    STONE,
    /** 鉄の道具か、それより上。 */
    IRON,
    /** ダイヤモンドの道具か、それより上。 */
    DIAMOND
}
