package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.SimpleBlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@link BlockDef} の挙動に委譲するブロック。
 *
 * <p>状態は、宣言した順に、組み合わせが 16 通りに収まるところまでをメタデータに割り当てる。残りは {@link CrossForgeBlockEntity} が持ち、
 * ワールドから読んだ状態には入っていない（{@link #getActualState} で補う）。番号の付け方を変えると、保存したワールドの状態がずれる。
 */
final class CrossForgeBlock extends Block {
    private static final int METADATA = 16;
    /** {@link #createBlockState} は親のコンストラクタの中で呼ばれ、まだフィールドを読めない。登録は 1 つのスレッドで行われる。 */
    private static BlockDef constructing;

    final BlockDef def;
    /** メタデータに入らない項目。 */
    private final List<IProperty<?>> stored = new ArrayList<>();
    private final IBlockState[] byMeta;
    private final Map<IBlockState, Integer> metas = new IdentityHashMap<>();
    private final Map<IBlockState, CrossBlockState> cross = new IdentityHashMap<>();
    private final Map<CrossBlockState, IBlockState> natives = new HashMap<>();
    /** 立方体なら空。 */
    private final Map<IBlockState, List<AxisAlignedBB>> shapes = new IdentityHashMap<>();
    /** ブロックエンティティを付けなければ null。登録のあとで付く。 */
    BlockEntityKind kind;
    /** プレイヤーが壊している間だけ、もうワールドに無いブロックエンティティ。 */
    private CrossForgeBlockEntity harvested;

    CrossForgeBlock(Id id, BlockDef def) {
        super(prepare(def));
        this.def = def;
        setHardness(def.hardness());
        // setResistance は渡した値を 3 倍し、爆発の計算では 5 で割って使う。現代版の数値で同じ強さになるように換算する
        setResistance(def.resistance() * 5.0f / 3.0f);
        setSoundType(NativeValues.sound(def.sound()));
        setCreativeTab(NativeValues.tab(def.creativeTab()));

        int combinations = 1;
        for (BlockProperty<?> property : def.properties()) {
            if (stored.isEmpty() && combinations * property.values().size() <= METADATA) {
                combinations *= property.values().size();
            } else {
                stored.add(blockState.getProperty(property.name()));
            }
        }
        byMeta = new IBlockState[combinations];
        CrossBlockState initial = SimpleBlockState.initial(id, def.properties());
        for (IBlockState state : blockState.getValidStates()) {
            CrossBlockState converted = initial;
            int meta = 0;
            int step = 1;
            boolean isBase = true;
            for (BlockProperty<?> property : def.properties()) {
                IProperty<?> own = blockState.getProperty(property.name());
                int index = indexOf(property, state.getValue(own));
                converted = with(converted, property, index);
                if (stored.contains(own)) {
                    isBase &= index == 0;
                } else {
                    meta += index * step;
                    step *= property.values().size();
                }
            }
            metas.put(state, meta);
            cross.put(state, converted);
            natives.put(converted, state);
            CrossBlockState shaped = converted;
            def.shape().ifPresent(shape -> shapes.put(state, shape.boxes(shaped).stream().map(box -> new AxisAlignedBB(
                    box.x0() / 16.0, box.y0() / 16.0, box.z0() / 16.0, box.x1() / 16.0, box.y1() / 16.0, box.z1() / 16.0)).collect(Collectors.toList())));
            if (isBase) {
                byMeta[meta] = state;
            }
        }
        setDefaultState(byMeta[0]);
        // すべての状態に設定するので、状態の番号が決まってから呼ぶ
        if (BlockDataFiles.hasTool(def)) {
            setHarvestLevel(def.tool().name().toLowerCase(Locale.ROOT), def.toolTier().map(tier -> tier.ordinal() + 1).orElse(0));
        }
    }

    // ---- 材質

    private static Material prepare(BlockDef def) {
        constructing = def;
        Material material = material(def.material());
        BlockDef usual = BlockDef.create(def.material());
        // 草花はすぐ壊れるので、道具は関係ない。水とピストンで壊れる性質を残す
        return def.material() == BlockMaterial.PLANT || def.tool() == usual.tool() && def.requiresTool() == usual.requiresTool() ? material : new CustomMaterial(material, def.requiresTool());
    }

    private static Material material(BlockMaterial material) {
        switch (material) {
            case STONE:
                return Material.ROCK;
            case METAL:
                return Material.IRON;
            case WOOD:
                return Material.WOOD;
            case PLANT:
                return Material.PLANTS;
            default:
                return Material.GROUND;
        }
    }

    /** 道具の指定が材質の見本と違うブロックの材質。バニラの材質だと、道具のほうが、指定と関係なく掘れる材質を決めている。 */
    private static final class CustomMaterial extends Material {
        CustomMaterial(Material like, boolean requiresTool) {
            super(like.getMaterialMapColor());
            if (requiresTool) {
                setRequiresTool();
            }
            if (like.getCanBurn()) {
                setBurning();
            }
        }
    }

    // ---- 状態

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, constructing.properties().stream().map(CrossForgeBlock::property).toArray(IProperty<?>[]::new));
    }

    private static IProperty<?> property(BlockProperty<?> property) {
        Object first = property.values().get(0);
        if (first instanceof Boolean) {
            return PropertyBool.create(property.name());
        }
        if (first instanceof Integer) {
            return PropertyInteger.create(property.name(), (Integer) first, (Integer) first + property.values().size() - 1);
        }
        List<EnumFacing> facings = new ArrayList<>();
        property.values().forEach(value -> facings.add(NativeValues.direction((Direction) value)));
        return PropertyDirection.create(property.name(), facings);
    }

    private static int indexOf(BlockProperty<?> property, Object value) {
        return property.values().indexOf(value instanceof EnumFacing ? NativeValues.direction((EnumFacing) value) : value);
    }

    private static <T> CrossBlockState with(CrossBlockState state, BlockProperty<T> property, int index) {
        return state.with(property, property.values().get(index));
    }

    /** @param state {@link #getActualState} で補ったもの */
    CrossBlockState toCross(IBlockState state) {
        return cross.get(state);
    }

    IBlockState toNative(CrossBlockState state) {
        return natives.get(state);
    }

    /** ワールドから読んだ状態で聞かれるので、メタデータに入らない項目は、いつも初めの値になる。 */
    @Override
    @SuppressWarnings("deprecation")
    public int getLightValue(IBlockState state) {
        return def.light().applyAsInt(cross.get(state));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return metas.get(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return meta < byMeta.length ? byMeta[meta] : getDefaultState();
    }


    List<IProperty<?>> storedProperties() {
        return stored;
    }

    /** メタデータに入らない項目を、初めの値に戻したもの。 */
    IBlockState withoutStored(IBlockState state) {
        return byMeta[metas.get(state)];
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        CrossForgeBlockEntity entity = stored.isEmpty() ? null : CrossForgeBlockEntity.find(world, pos);
        if (entity != null && entity.stored() != null && entity.stored().getBlock() == this) {
            for (IProperty<?> property : stored) {
                state = copy(entity.stored(), state, property);
            }
        }
        return state;
    }

    static <T extends Comparable<T>> IBlockState copy(IBlockState from, IBlockState to, IProperty<T> property) {
        return to.withProperty(property, from.getValue(property));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing clicked, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        BlockProperty<Direction> facing = def.facingProperty().orElse(null);
        if (facing == null) {
            return getDefaultState();
        }
        boolean isClickedFace = def.placement().get() == Placement.CLICKED_FACE;
        Vec3d look = placer.getLookVec();
        EnumFacing side = isClickedFace ? clicked : EnumFacing.getFacingFromVector((float) look.x, (float) look.y, (float) look.z).getOpposite();
        if (!facing.values().contains(NativeValues.direction(side)) || facing.values().size() == 4 && !isClickedFace) {
            side = placer.getHorizontalFacing().getOpposite();
        }
        return toNative(toCross(getDefaultState()).with(facing, NativeValues.direction(side)));
    }

    // ---- 形

    /** 親のコンストラクタの中でも聞かれる。 */
    private boolean isCube() {
        return !(def == null ? constructing : def).shape().isPresent();
    }

    /** true だと、隣のブロックの面が描かれない。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean isOpaqueCube(IBlockState state) {
        return isCube();
    }

    /** true だと、中で息が詰まる。 */
    @Override
    @SuppressWarnings("deprecation")
    public boolean isFullCube(IBlockState state) {
        return isCube();
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return isCube() ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    /** 枠は 1 つの箱でしか出せないので、すべての箱を囲む。バニラの柵も同じ。 */
    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return isCube() ? FULL_BLOCK_AABB : shapes.get(getActualState(state, world, pos)).stream().reduce(AxisAlignedBB::union).get();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox, List<AxisAlignedBB> found,
                                      Entity entity, boolean isActualState) {
        if (isPlant()) {
            return;
        }
        if (isCube()) {
            super.addCollisionBoxToList(state, world, pos, entityBox, found, entity, isActualState);
            return;
        }
        shapes.get(isActualState ? state : getActualState(state, world, pos)).forEach(box -> addCollisionBoxToList(pos, entityBox, found, box));
    }

    // ---- 草花

    private boolean isPlant() {
        return def.material() == BlockMaterial.PLANT;
    }

    /** null なら、体も弾も通り抜ける。 */
    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return isPlant() ? NULL_AABB : super.getCollisionBoundingBox(state, world, pos);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && (!isPlant() || hasSoil(world, pos));
    }

    /** 土の種類は MOD で違うので、バニラのタンポポに聞く。 */
    private static boolean hasSoil(World world, BlockPos pos) {
        return Blocks.YELLOW_FLOWER.canBlockStay(world, pos, Blocks.YELLOW_FLOWER.getDefaultState());
    }

    /** 透明な所のある絵を描く。 */
    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getBlockLayer() {
        return isPlant() ? BlockRenderLayer.CUTOUT : super.getBlockLayer();
    }

    // ---- 操作

    /** 戻り値は処理したかどうかだけなので、CONSUME は SUCCESS と、FAIL は PASS と同じになる。 */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (def.useHandler() == null) {
            return super.onBlockActivated(world, pos, state, player, hand, facing, hitX, hitY, hitZ);
        }
        UseResult result = CrossForgeRuntime.get().useBlock(def.useHandler(), new PlatformPlayer(player),
                new PlatformStack(player.getHeldItem(hand)), NativeValues.hand(hand), new PlatformWorld(world), NativeValues.position(pos));
        return result == UseResult.SUCCESS || result == UseResult.CONSUME;
    }

    // ---- レッドストーン

    @Override
    @SuppressWarnings("deprecation")
    public boolean canProvidePower(IBlockState state) {
        return kind != null && kind.factory.emitsRedstone();
    }

    /** @param toward 信号を受ける側から見た、このブロックの向き */
    @Override
    @SuppressWarnings("deprecation")
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing toward) {
        CrossForgeBlockEntity entity = canProvidePower(state) ? CrossForgeBlockEntity.find(world, pos) : null;
        return entity == null ? 0 : entity.core().map(core -> core.redstoneOutput(NativeValues.direction(toward).opposite())).orElse(0);
    }

    // ---- ブロックエンティティ

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return kind != null;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return kind == null ? null : new CrossForgeBlockEntity(kind, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from) {
        super.neighborChanged(state, world, pos, neighbor, from);
        if (isPlant() && !hasSoil(world, pos)) {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
            return;
        }
        CrossForgeBlockEntity entity = CrossForgeBlockEntity.find(world, pos);
        if (entity != null) {
            entity.neighborChanged();
        }
    }

    /** 別のブロックに替わるときにだけ呼ばれる。 */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        CrossForgeBlockEntity entity = CrossForgeBlockEntity.find(world, pos);
        if (entity != null) {
            entity.dropContents();
        }
        super.breakBlock(world, pos, state);
    }

    /** アイテムから置いたあとに、両側で呼ばれる。 */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        // 置いた直後は、getTileEntity が初めて呼ばれたときに作られる
        if (!world.isRemote && kind != null && world.getTileEntity(pos) instanceof CrossForgeBlockEntity) {
            CrossForgeBlockEntity entity = (CrossForgeBlockEntity) world.getTileEntity(pos);
            entity.placedFrom(stack);
            if (placer instanceof EntityPlayer) {
                entity.core().ifPresent(core -> core.placed(new PlatformPlayer((EntityPlayer) placer)));
            }
        }
    }

    /** プレイヤーが壊したときは、ブロックを消したあとで、落とすものを決める。 */
    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity entity, ItemStack tool) {
        harvested = entity instanceof CrossForgeBlockEntity ? (CrossForgeBlockEntity) entity : null;
        try {
            super.harvestBlock(world, player, pos, state, entity, tool);
        } finally {
            harvested = null;
        }
    }

    /** 爆発などでは、ブロックを消す前に呼ばれる。 */
    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        super.getDrops(drops, world, pos, state, fortune);
        CrossForgeBlockEntity entity = harvested != null && harvested.getPos().equals(pos) ? harvested : CrossForgeBlockEntity.find(world, pos);
        if (entity != null) {
            entity.keepOn(drops);
        }
    }
}
