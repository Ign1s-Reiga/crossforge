package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** 状態と中身の保存。1.20.4 までは、レジストリを受け取らない。 */
abstract class SavedBlockEntity extends SyncedBlockEntity {
    SavedBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    /** クライアントに届いた {@link #getUpdateTag} の内容も、ここに来る。 */
    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.get(ROOT) instanceof CompoundTag saved) {
            loadCore(new SavedTag.Reader(saved));
        }
        if (tag.get(SYNCED) instanceof CompoundTag synced) {
            core.loadSynced(new SavedTag.Reader(synced));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag saved = new CompoundTag();
        core.save(new SavedTag.Writer(saved));
        tag.put(ROOT, saved);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        CompoundTag synced = new CompoundTag();
        core.saveSynced(new SavedTag.Writer(synced));
        if (!synced.isEmpty()) {
            tag.put(SYNCED, synced);
        }
        return tag;
    }
}
