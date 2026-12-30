package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;

/** クライアントに送る値。中身は getUpdateTag で作り、チャンクと一緒にも送られる。 */
abstract class SyncedBlockEntity extends PlatformBlockEntity {
    /** クライアントに届く内容のうち、CrossForge のものを入れる名前。保存する {@link #ROOT} とは分ける。 */
    static final String SYNCED = "crossforge2_synced";

    SyncedBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    /** ブロックの状態が変わったときにも呼ばれるので、送る値が無ければ何も送らない。 */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        ClientboundBlockEntityDataPacket packet = ClientboundBlockEntityDataPacket.create(this);
        return packet.getTag() == null || packet.getTag().isEmpty() ? null : packet;
    }
}
