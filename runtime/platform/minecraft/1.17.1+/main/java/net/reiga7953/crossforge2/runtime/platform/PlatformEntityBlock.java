package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;

/** ブロックエンティティを持つブロックのうち、どの版でも同じところ。 */
abstract class PlatformEntityBlock extends KeepingBlock implements EntityBlock {
    private final BlockEntityKind kind;

    PlatformEntityBlock(Id id, BlockBehaviour.Properties properties, BlockDef def, BlockEntityKind kind) {
        super(id, properties, def);
        this.kind = kind;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrossForgeBlockEntity(kind, pos, state);
    }

    /** アイテムから置いたあとに、両側で呼ばれる。 */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PlatformBlockEntity be) {
            KeptData.read(level, stack).ifPresent(be.core::loadKept);
            if (placer instanceof Player player) {
                be.core.placed(new PlatformPlayer(player));
            }
        }
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return kind.factory.emitsRedstone();
    }

    /** @param toward 信号を受ける側から見た、このブロックの向き */
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction toward) {
        return kind.factory.emitsRedstone() && level.getBlockEntity(pos) instanceof PlatformBlockEntity be
                ? be.core.redstoneOutput(NativeValues.direction(toward).opposite()) : 0;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != kind.type ? null : (world, pos, current, be) -> ((PlatformBlockEntity) be).serverTick();
    }
}
