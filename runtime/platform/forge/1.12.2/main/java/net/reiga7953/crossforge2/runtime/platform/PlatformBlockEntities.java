package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.BlockEntityBackend;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class PlatformBlockEntities implements BlockEntityBackend {
    private final Map<Id, CrossForgeBlock> blocks;
    /** キーは、ブロックの ID を文字列にしたもの。保存にも使う。 */
    final Map<String, BlockEntityKind> kinds = new HashMap<>();

    PlatformBlockEntities(Map<Id, CrossForgeBlock> blocks) {
        this.blocks = blocks;
    }

    @Override
    public void registerBlockEntity(Id id, BlockEntityFactory factory) {
        CrossForgeBlock block = blocks.get(id);
        block.kind = new BlockEntityKind(id, block, factory);
        kinds.put(id.toString(), block.kind);
    }

    @Override
    public Optional<BlockEntityCore> find(CrossWorld world, BlockPosition position) {
        World found = ((PlatformWorld) world).world();
        BlockPos pos = NativeValues.position(position);
        // 置いた直後やクライアントでは、getTileEntity が初めて呼ばれたときに作られる
        return PlatformWorld.isLoaded(found, pos) && found.getTileEntity(pos) instanceof CrossForgeBlockEntity
                ? ((CrossForgeBlockEntity) found.getTileEntity(pos)).core() : Optional.empty();
    }
}
