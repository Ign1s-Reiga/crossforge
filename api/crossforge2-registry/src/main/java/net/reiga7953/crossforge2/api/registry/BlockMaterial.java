package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Requires;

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
    DIRT,
    /**
     * 草花。草の音。素手ですぐ採れる。タンポポと同じ所にだけ置け、下の土が無くなると壊れて落ちる。水とピストンでも壊れて落ちる。
     * 体がぶつからず、絵の透明な所は透ける。{@link BlockDef#shape} で決まるのは、選んだときの枠だけ。
     * {@code CrossWorld.setBlockState} は土を確かめない。土の無い所に置いたものは、次に隣のブロックが変わったときに落ちる。
     */
    @Requires("block.plant")
    PLANT
}
