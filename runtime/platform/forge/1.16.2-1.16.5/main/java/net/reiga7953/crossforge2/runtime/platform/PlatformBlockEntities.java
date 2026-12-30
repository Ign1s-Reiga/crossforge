package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.BlockEntityBackend;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

final class PlatformBlockEntities implements BlockEntityBackend {
    /** キーはブロックの ID。 */
    final Map<Id, BlockEntityKind> kinds = new LinkedHashMap<>();

    @Override
    public void registerBlockEntity(Id block, BlockEntityFactory factory) {
        kinds.put(block, new BlockEntityKind(factory));
    }

    Block createBlock(Id id, Block.Properties properties, BlockDef def) {
        BlockEntityKind kind = kinds.get(id);
        if (kind == null) {
            return new CrossForgeBlock(id, properties, def);
        }
        kind.block = new CrossForgeEntityBlock(id, properties, def, kind);
        return kind.block;
    }

    @Override
    public Optional<BlockEntityCore> find(CrossWorld world, BlockPosition position) {
        PlatformWorld found = (PlatformWorld) world;
        BlockPos pos = NativeValues.position(position);
        TileEntity be = found.isLoaded(pos) ? found.level().getBlockEntity(pos) : null;
        return be instanceof CrossForgeBlockEntity ? Optional.of(((CrossForgeBlockEntity) be).core) : Optional.empty();
    }
}
