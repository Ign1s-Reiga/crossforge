package net.reiga7953.crossforge2.api.registry;

/**
 * ブロックの材質。地図の色と音符ブロックの音色を決め、音、合う道具、道具が無いとドロップしないかの初めの値にもなる。
 * 初めの値は、{@link BlockDef} の {@code sound} や {@code tool} で個別に変えられる。
 */
public enum BlockMaterial {
    /** 石の音。つるはしで速く掘れ、つるはしでだけ採れる。 */
    STONE,
    /** 金属の音。つるはしで速く掘れ、つるはしでだけ採れる。 */
    METAL,
    /** 木の音。斧で速く掘れる。素手でも採れる。溶岩で燃える。 */
    WOOD,
    /** 砂利の音。シャベルで速く掘れる。素手でも採れる。 */
    DIRT
}
