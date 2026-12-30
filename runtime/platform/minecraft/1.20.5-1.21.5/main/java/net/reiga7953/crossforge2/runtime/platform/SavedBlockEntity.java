package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** 状態と中身の保存。レジストリを使うものがあるので、読み書きの入口と一緒に受け取る。 */
abstract class SavedBlockEntity extends SyncedBlockEntity {
    SavedBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    /** クライアントに届いた {@link #getUpdateTag} の内容も、ここに来る。 */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.get(ROOT) instanceof CompoundTag saved) {
            loadCore(new SavedTag.Reader(saved, registries));
        }
        if (tag.get(SYNCED) instanceof CompoundTag synced) {
            core.loadSynced(new SavedTag.Reader(synced, registries));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag saved = new CompoundTag();
        core.save(new SavedTag.Writer(saved, registries));
        tag.put(ROOT, saved);
    }

    /**
     * ブロックが別のものに替わるときに、1.21.5 の Minecraft が呼ぶ。/setblock と /clone は、中身を落とさずに消すために、これを呼ばない。
     * 1.21.4 までの Minecraft にはこのメソッドが無く、代わりに CrossForgeEntityBlock の onRemove が落とすので、@Override を付けられない。
     */
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (!level.isClientSide()) {
            dropContents();
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        CompoundTag synced = new CompoundTag();
        core.saveSynced(new SavedTag.Writer(synced, registries));
        if (!synced.isEmpty()) {
            tag.put(SYNCED, synced);
        }
        return tag;
    }
}
