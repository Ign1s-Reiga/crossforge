package net.reiga7953.crossforge2.api.fluid;

/** 液体の定義。 */
public final class FluidDef {
    private int color = 0xFFFFFF;

    private FluidDef() {
    }

    public static FluidDef create() {
        return new FluidDef();
    }

    /** 同じ内容の、別の定義。登録したあとの変更が効かないように、ランタイムが使う。 */
    public FluidDef copy() {
        return create().color(color);
    }

    /** 画面のタンクと、ほかの MOD の画面で見える色。指定しなければ白。 */
    public FluidDef color(int rgb) {
        if (rgb < 0 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("液体の色は 0 から 0xFFFFFF で指定します: " + rgb);
        }
        this.color = rgb;
        return this;
    }

    public int color() {
        return color;
    }
}
