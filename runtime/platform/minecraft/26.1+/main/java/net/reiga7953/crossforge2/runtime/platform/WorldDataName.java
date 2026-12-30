package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.resources.Identifier;

/** 保存のファイルの名前。26.1 から、名前空間ごとのフォルダに分かれる。 */
final class WorldDataName {
    static final Identifier OWNERS = Identifier.fromNamespaceAndPath("crossforge2", "owners");

    private WorldDataName() {
    }
}
