package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.flag.FeatureFlagSet;

import java.util.List;
import java.util.function.Supplier;

/** {@link BlockDataPack} を、パックの一覧に載せる形にする。 */
final class BlockDataEntry {
    private BlockDataEntry() {
    }

    /** パックの形式の番号。バニラのパックなら、読み込むときに調べて互換性を決める。ここでは互換性を直接渡すので、番号は使われない。 */
    private static final int FORMAT = 18;

    static Pack create(String id, Component title, Supplier<PackResources> resources) {
        return Pack.create(id, title, true, new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(String name) {
                return resources.get();
            }

            @Override
            public PackResources openFull(String name, Pack.Info info) {
                return resources.get();
            }
        }, new Pack.Info(title, FORMAT, FORMAT, PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of(), true), Pack.Position.BOTTOM, true, PackSource.BUILT_IN);
    }
}
