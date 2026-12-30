package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;

import java.util.function.Supplier;

/** {@link BlockDataPack} を、パックの一覧に載せる形にする。 */
final class BlockDataEntry {
    /** 1.19.4 のデータパックの形式の番号。ほかの版で違っても、パックの一覧の表示が変わるだけ。 */
    private static final int DATA_FORMAT = 12;

    private BlockDataEntry() {
    }

    static Pack create(String id, Component title, Supplier<PackResources> resources) {
        return Pack.create(id, title, true, name -> resources.get(), new Pack.Info(title, DATA_FORMAT, DATA_FORMAT, FeatureFlagSet.of(), true),
                PackType.SERVER_DATA, Pack.Position.BOTTOM, true, PackSource.BUILT_IN);
    }
}
