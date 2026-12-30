package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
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
abstract class StateBlock extends Block {
    /** {@link #createBlockStateDefinition} は親のコンストラクタの中で呼ばれ、まだフィールドを読めない。登録は 1 つのスレッドで行われる。 */
    private static List<BlockProperty<?>> constructing;

    final BlockDef def;
    private final Map<BlockState, CrossBlockState> cross = new HashMap<>();
    private final Map<CrossBlockState, BlockState> natives = new HashMap<>();
    /** 立方体なら空。 */
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    StateBlock(Id id, BlockBehaviour.Properties properties, BlockDef def) {
        super(prepare(id, properties, def));
        this.def = def;
        for (BlockState state : stateDefinition.getPossibleStates()) {
            CrossBlockState converted = convert(id, def, state);
            cross.put(state, converted);
            natives.put(converted, state);
            def.shape().ifPresent(shape -> shapes.put(state, shape.boxes(converted).stream()
                    .map(box -> box(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1())).reduce(Shapes.empty(), Shapes::or)));
        }
        // ゲームの既定は、真偽値が true になる
        registerDefaultState(natives.get(SimpleBlockState.initial(id, def.properties())));
    }

    private static BlockBehaviour.Properties prepare(Id id, BlockBehaviour.Properties properties, BlockDef def) {
        constructing = def.properties();
        if (def.shape().isPresent()) {
            properties.noOcclusion();
        }
        // ゲームは状態を作るときに明るさを聞く。まだ対応表が無いので、その場で直す
        return properties.lightLevel(state -> def.light().applyAsInt(convert(id, def, state)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        constructing.forEach(property -> builder.add(NativeValues.property(property)));
    }

    private static CrossBlockState convert(Id id, BlockDef def, BlockState state) {
        CrossBlockState converted = SimpleBlockState.initial(id, def.properties());
        for (BlockProperty<?> property : def.properties()) {
            converted = with(converted, property, state);
        }
        return converted;
    }

    private static <T> CrossBlockState with(CrossBlockState state, BlockProperty<T> property, BlockState from) {
        Object value = null;
        for (Property<?> found : from.getProperties()) {
            value = found.getName().equals(property.name()) ? from.getValue(found) : value;
        }
        Object converted = value instanceof Direction direction ? NativeValues.direction(direction) : value;
        return state.with(property, property.values().get(property.values().indexOf(converted)));
    }

    CrossBlockState toCross(BlockState state) {
        return cross.get(state);
    }

    /** このブロックの状態でなければ null。 */
    BlockState toNative(CrossBlockState state) {
        return natives.get(state);
    }

    /** 当たり判定は、指定しなければこれと同じになる。 */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.getOrDefault(state, Shapes.block());
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isPlant() ? Shapes.empty() : super.getCollisionShape(state, level, pos, context);
    }

    // ---- 草花

    final boolean isPlant() {
        return def.material() == BlockMaterial.PLANT;
    }

    /** 土の種類は版と MOD で違うので、バニラのタンポポに聞く。無くなったあとは {@link CrossForgeBlock} の updateShape が消す。 */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return isPlant() ? Blocks.DANDELION.defaultBlockState().canSurvive(level, pos) : super.canSurvive(state, level, pos);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockProperty<net.reiga7953.crossforge2.api.world.Direction> facing = def.facingProperty().orElse(null);
        if (facing == null) {
            return defaultBlockState();
        }
        Direction side = def.placement().get() == Placement.CLICKED_FACE ? context.getClickedFace() : context.getNearestLookingDirection().getOpposite();
        if (!facing.values().contains(NativeValues.direction(side))
                || facing.values().size() == 4 && def.placement().get() == Placement.TOWARD_PLAYER) {
            side = context.getHorizontalDirection().getOpposite();
        }
        return toNative(toCross(defaultBlockState()).with(facing, NativeValues.direction(side)));
    }
}
