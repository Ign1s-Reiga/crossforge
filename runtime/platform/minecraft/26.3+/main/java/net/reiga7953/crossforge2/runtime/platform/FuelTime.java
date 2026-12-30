package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/**
 * かまどで燃える時間。26.3 からはアイテムの {@code cooking_fuel} が持ち、かまどの種類などで変わる式で書かれている。
 * ワールドに置いていない、ふつうのかまどに計算させる。
 */
final class FuelTime extends FurnaceBlockEntity {
    private FuelTime() {
        super(BlockPos.ZERO, Blocks.FURNACE.defaultBlockState());
    }

    static int of(MinecraftServer server, ItemStack stack) {
        ServerLevel level = server.overworld();
        return new FuelTime().getBurnDuration(level, stack);
    }
}
