package net.reiga7953.crossforge2.runtime.platform;

/** データパックの出どころ。 */
final class ModPacks {
    /** 前提MODのパックを、一覧に出さないか。 */
    static final boolean HIDDEN = true;

    private ModPacks() {
    }

    /** MOD の JAR を読むデータパックか。ワールドのものは file/ で始まる。 */
    static boolean contains(String packId) {
        return packId.startsWith("mod/");
    }
}
