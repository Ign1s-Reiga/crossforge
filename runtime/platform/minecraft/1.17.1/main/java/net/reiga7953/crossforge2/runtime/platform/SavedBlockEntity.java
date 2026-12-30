package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;

/** 状態と中身の保存と、クライアントに送る値。1.18 から、自分の分だけを書くメソッドに分かれた。 */
abstract class SavedBlockEntity extends PlatformBlockEntity {
    /** クライアントに届く内容のうち、CrossForge のものを入れる名前。保存する {@link #ROOT} とは分ける。 */
    private static final String SYNCED = "crossforge2_synced";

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
    public CompoundTag save(CompoundTag tag) {
        CompoundTag saved = new CompoundTag();
        core.save(new SavedTag.Writer(saved));
        tag.put(ROOT, saved);
        return super.save(tag);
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

    /** ブロックの状態が変わったときにも呼ばれるので、送る値が無ければ何も送らない。 */
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        CompoundTag tag = getUpdateTag();
        return tag.contains(SYNCED) ? new ClientboundBlockEntityDataPacket(getBlockPos(), -1, tag) : null;
    }

    /** バニラのブロックエンティティ以外は、届いた内容を自分で読む。 */
    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        load(packet.getTag());
    }
}
