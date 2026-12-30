package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.StateContainer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorldReaderBase;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.SimpleBlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** {@link BlockDef} の状態を持つブロック。API の状態との対応表は、作ったときに 1 度だけ作る。 */
abstract class StateBlock extends LootBlock {
    /** {@link #createBlockStateDefinition} は親のコンストラクタの中で呼ばれ、まだフィールドを読めない。登録は 1 つのスレッドで行われる。 */
    private static List<BlockProperty<?>> constructing;

    final BlockDef def;
    private final Map<IBlockState, CrossBlockState> cross = new HashMap<>();
    private final Map<CrossBlockState, IBlockState> natives = new HashMap<>();
    /** 立方体なら空。 */
    private final Map<IBlockState, VoxelShape> shapes = new HashMap<>();

    StateBlock(Id id, Block.Properties properties, BlockDef def) {
        // ゲームは状態を作るときに明るさを聞く。まだ対応表が無いので、その場で直す
        super(prepare(properties, def), state -> def.light().applyAsInt(convert(id, def, state)));
        this.def = def;
        for (IBlockState state : stateContainer.getValidStates()) {
            CrossBlockState converted = convert(id, def, state);
            cross.put(state, converted);
            natives.put(converted, state);
            def.shape().ifPresent(shape -> shapes.put(state, shape.boxes(converted).stream()
                    .map(box -> makeCuboidShape(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1())).reduce(VoxelShapes.empty(), VoxelShapes::or)));
        }
        // ゲームの既定は、真偽値が true になる
        setDefaultState(natives.get(SimpleBlockState.initial(id, def.properties())));
    }

    private static Block.Properties prepare(Block.Properties properties, BlockDef def) {
        constructing = def.properties();
        return properties;
    }

    @Override
    protected void fillStateContainer(StateContainer.Builder<Block, IBlockState> builder) {
        constructing.forEach(property -> builder.add(NativeValues.property(property)));
    }

    private static CrossBlockState convert(Id id, BlockDef def, IBlockState state) {
        CrossBlockState converted = SimpleBlockState.initial(id, def.properties());
        for (BlockProperty<?> property : def.properties()) {
            converted = with(converted, property, state);
        }
        return converted;
    }

    private static <T> CrossBlockState with(CrossBlockState state, BlockProperty<T> property, IBlockState from) {
        Object value = BlockStates.value(from, property.name());
        Object converted = value instanceof EnumFacing ? NativeValues.direction((EnumFacing) value) : value;
        return state.with(property, property.values().get(property.values().indexOf(converted)));
    }

    CrossBlockState toCross(IBlockState state) {
        return cross.get(state);
    }

    /** このブロックの状態でなければ null。 */
    IBlockState toNative(CrossBlockState state) {
        return natives.get(state);
    }

    /** 当たり判定は、指定しなければこれと同じになる。 */
    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(IBlockState state, IBlockReader level, BlockPos pos) {
        return shapes.getOrDefault(state, VoxelShapes.fullCube());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(IBlockState state, IBlockReader level, BlockPos pos) {
        return isPlant() ? VoxelShapes.empty() : super.getCollisionShape(state, level, pos);
    }

    // ---- 草花

    final boolean isPlant() {
        return def.material() == BlockMaterial.PLANT;
    }

    /** 土の種類は版と MOD で違うので、バニラのタンポポに聞く。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean isValidPosition(IBlockState state, IWorldReaderBase level, BlockPos pos) {
        return isPlant() ? Blocks.DANDELION.getDefaultState().isValidPosition(level, pos) : super.isValidPosition(state, level, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState updatePostPlacement(IBlockState state, EnumFacing side, IBlockState neighbor, IWorld level, BlockPos pos, BlockPos from) {
        return isPlant() && !isValidPosition(state, level, pos) ? Blocks.AIR.getDefaultState() : super.updatePostPlacement(state, side, neighbor, level, pos, from);
    }

    /** 画像の透明な所を透かす。 */
    @Override
    public BlockRenderLayer getRenderLayer() {
        return isPlant() ? BlockRenderLayer.CUTOUT : super.getRenderLayer();
    }

    @Override
    public IBlockState getStateForPlacement(BlockItemUseContext context) {
        BlockProperty<net.reiga7953.crossforge2.api.world.Direction> facing = def.facingProperty().orElse(null);
        if (facing == null) {
            return getDefaultState();
        }
        EnumFacing side = def.placement().get() == Placement.CLICKED_FACE ? context.getFace() : context.getNearestLookingDirection().getOpposite();
        if (!facing.values().contains(NativeValues.direction(side))
                || facing.values().size() == 4 && def.placement().get() == Placement.TOWARD_PLAYER) {
            side = context.getPlacementHorizontalFacing().getOpposite();
        }
        return toNative(toCross(getDefaultState()).with(facing, NativeValues.direction(side)));
    }
}
