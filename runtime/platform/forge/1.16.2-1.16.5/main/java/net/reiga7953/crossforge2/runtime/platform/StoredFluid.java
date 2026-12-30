package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorldReader;
import net.minecraftforge.fluids.FluidAttributes;

/** タンクの中だけにある液体。ワールドに置くブロックも、バケツも、流れる側の液体も無い。 */
final class StoredFluid extends Fluid {
    private static final ResourceLocation TEXTURE = new ResourceLocation("block/water_still");

    private final int argb;

    StoredFluid(int argb) {
        this.argb = argb;
    }

    /** ほかの MOD の画面での見た目で、灰色の水に色を掛ける。翻訳キーは、登録名から fluid.(MOD ID).(名前) になる。 */
    @Override
    protected FluidAttributes createAttributes() {
        return FluidAttributes.builder(TEXTURE, TEXTURE).color(argb).build(this);
    }

    @Override
    public Item getBucket() {
        return Items.AIR;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, IBlockReader level, BlockPos pos, Fluid other, Direction direction) {
        return true;
    }

    @Override
    protected Vector3d getFlow(IBlockReader level, BlockPos pos, FluidState state) {
        return Vector3d.ZERO;
    }

    @Override
    public int getTickDelay(IWorldReader level) {
        return 0;
    }

    @Override
    protected float getExplosionResistance() {
        return 0;
    }

    @Override
    public float getHeight(FluidState state, IBlockReader level, BlockPos pos) {
        return 0;
    }

    @Override
    public float getOwnHeight(FluidState state) {
        return 0;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return Blocks.AIR.defaultBlockState();
    }

    /** 流れる側だと、ほかの MOD が、取り出せない液体とみなすことがある。 */
    @Override
    public boolean isSource(FluidState state) {
        return true;
    }

    @Override
    public int getAmount(FluidState state) {
        return 8;
    }

    @Override
    public VoxelShape getShape(FluidState state, IBlockReader level, BlockPos pos) {
        return VoxelShapes.empty();
    }
}
