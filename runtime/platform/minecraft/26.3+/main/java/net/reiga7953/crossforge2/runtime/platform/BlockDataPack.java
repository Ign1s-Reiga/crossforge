package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** {@link BlockDataFiles} をデータパックとして見せる。優先順位は一番下なので、MOD やデータパックのルートテーブルで上書きできる。 */
record BlockDataPack(Map<Id, BlockDef> blocks) implements Pack.ResourcesSupplier {
    static RepositorySource source(Map<Id, BlockDef> blocks) {
        Component title = Component.literal("CrossForge 2");
        return consumer -> consumer.accept(new Pack(
                new PackLocationInfo("crossforge2_blocks", title, PackSource.BUILT_IN, Optional.empty()), new BlockDataPack(blocks),
                new Pack.Metadata(title, PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of(), true),
                new PackSelectionConfig(true, Pack.Position.BOTTOM, true)));
    }

    @Override
    public PackMetadataResources openMetadata(PackLocationInfo info) {
        return open(info);
    }

    @Override
    public Stream<PackResources> openResources(PackLocationInfo info, Pack.Metadata metadata) {
        return Stream.of(open(info));
    }

    private PackResources open(PackLocationInfo info) {
        return new BlockDataResources(info, CrossForgeRuntime.get().dataFiles(blocks, "loot_table", "tags/block", "tags/item").washPlantsAway(blocks));
    }
}
