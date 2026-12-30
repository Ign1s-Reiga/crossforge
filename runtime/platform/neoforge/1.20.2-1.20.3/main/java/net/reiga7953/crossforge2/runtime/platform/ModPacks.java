package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.fml.ModList;

/** データパックの出どころ。 */
final class ModPacks {
    private ModPacks() {
    }

    /** MOD の JAR を読むデータパックか。この版の NeoForge は JAR のファイル名を名前にする。ワールドのものは .zip かフォルダなので重ならない。 */
    static boolean contains(String packId) {
        return ModList.get().getModFiles().stream().anyMatch(mod -> mod.getFile().getFileName().equals(packId));
    }
}
