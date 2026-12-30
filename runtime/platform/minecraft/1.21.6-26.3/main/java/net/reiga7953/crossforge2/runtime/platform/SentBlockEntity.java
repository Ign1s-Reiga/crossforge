package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;

/** クライアントに送る内容を作るところ。引数の型が 26.4 で変わった。 */
abstract class SentBlockEntity extends SyncedBlockEntity {
    SentBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        core.saveSynced(new SavedTag.Writer(output));
        CompoundTag synced = output.buildResult();
        if (!synced.isEmpty()) {
            tag.put(SYNCED, synced);
        }
        return tag;
    }
}
