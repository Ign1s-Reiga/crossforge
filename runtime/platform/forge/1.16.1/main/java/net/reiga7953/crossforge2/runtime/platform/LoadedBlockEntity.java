package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;

/** 保存した内容と、届いた内容を読むメソッドの引数は、1.16 で変わる。 */
abstract class LoadedBlockEntity extends TileEntity {
    LoadedBlockEntity(TileEntityType<?> type) {
        super(type);
    }

    /** 保存した内容。 */
    abstract void loaded(CompoundNBT tag);

    /** サーバーから届いた内容。 */
    abstract void received(CompoundNBT tag);

    @Override
    public void func_230337_a_(BlockState state, CompoundNBT tag) {
        super.func_230337_a_(state, tag);
        loaded(tag);
    }

    @Override
    public void handleUpdateTag(BlockState state, CompoundNBT tag) {
        received(tag);
    }
}
