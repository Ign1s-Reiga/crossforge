package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 状態と中身の保存と、ブロックが替わるときのドロップ。 */
abstract class SavedBlockEntity extends SentBlockEntity {
    SavedBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    /** クライアントに届いた {@link #getUpdateTag} の内容も、ここに来る。 */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read(ROOT, CompoundTag.CODEC).ifPresent(saved -> loadCore(reader(saved, input)));
        input.read(SYNCED, CompoundTag.CODEC).ifPresent(synced -> core.loadSynced(reader(synced, input)));
    }

    private static SavedTag.Reader reader(CompoundTag tag, ValueInput input) {
        return new SavedTag.Reader(tag, input.lookup().createSerializationContext(NbtOps.INSTANCE));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        core.save(new SavedTag.Writer(output.child(ROOT)));
    }

    /** ブロックが別のものに替わるときに呼ばれる。/setblock と /clone は、中身を落とさずに消すために、これを呼ばない。 */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!level.isClientSide()) {
            dropContents();
        }
    }
}
