package net.reiga7953.crossforge2.runtime.platform;

/** データパックの出どころ。 */
final class ModPacks {
    /** 前提MODのパックを、一覧に出さないか。この範囲の /reload は、隠したパックを、必須のものでも開き直さない。 */
    static final boolean HIDDEN = false;

    private ModPacks() {
    }

    /** MOD の JAR を読むデータパックか。ワールドのものは file/ で始まる。 */
    static boolean contains(String packId) {
        return packId.startsWith("mod:");
    }
}
