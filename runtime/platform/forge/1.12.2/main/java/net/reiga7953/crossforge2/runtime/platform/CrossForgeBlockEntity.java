package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.BeamQuads;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityHost;
import net.reiga7953.crossforge2.spi.SlotPort;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * すべての種類で共通のブロックエンティティ。1.12.2 では、クラス 1 つに登録名が 1 つしか付かないので、どの定義かを保存する。
 *
 * <p>{@link IInventory} なのは {@link #clear} のためだけで、枠は 0 個に見せる。中身の出し入れは {@link PlatformItemHandler} が受け持つ。
 */
public final class CrossForgeBlockEntity extends TileEntity implements ITickable, IInventory, BlockEntityHost {
    /** 保存した内容のうち、CrossForge のものを入れる名前。 */
    static final String ROOT = "crossforge2";
    private static final String TYPE = "type";
    /** クライアントに届く内容のうち、値を入れる名前。 */
    private static final String SYNCED = "crossforge2_synced";
    private static final String STATES = "states";

    /** 読み込んだ種類がいまの MOD に無ければ、次の 2 つは null。 */
    private BlockEntityKind kind;
    private BlockEntityCore core;
    private Object empty;
    /** 種類が分からなかった内容。そのまま保存し直す。 */
    private NBTTagCompound unknown;
    /** メタデータに入らない状態を持つ、ブロックの状態。そのほかの項目には意味が無い。描画のスレッドからも読まれる。 */
    private volatile IBlockState stored;
    private boolean ticked;

    /** ゲームが、保存された内容から作るときに使う。 */
    public CrossForgeBlockEntity() {
    }

    CrossForgeBlockEntity(BlockEntityKind kind, IBlockState state) {
        create(kind);
        stored = state;
    }

    private void create(BlockEntityKind kind) {
        this.kind = kind;
        core = kind.factory.create(this);
        empty = core.snapshot();
        stored = kind.block.getDefaultState();
    }

    /** すでにあるもの。作ることも、読み込みを起こすこともしない。描画のスレッドからも呼ばれる。 */
    static CrossForgeBlockEntity find(IBlockAccess world, BlockPos pos) {
        TileEntity found;
        if (world instanceof World) {
            found = PlatformWorld.isLoaded((World) world, pos)
                    ? ((World) world).getChunkFromBlockCoords(pos).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK) : null;
        } else {
            found = world instanceof ChunkCache ? ((ChunkCache) world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK) : world.getTileEntity(pos);
        }
        return found instanceof CrossForgeBlockEntity ? (CrossForgeBlockEntity) found : null;
    }

    Optional<BlockEntityCore> core() {
        return Optional.ofNullable(core);
    }

    // ---- 状態

    IBlockState stored() {
        return stored;
    }

    void store(IBlockState state) {
        stored = state;
    }

    /** 既定の実装は、状態が変わっただけでも true を返し、中身ごと作り直させる。 */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState before, IBlockState after) {
        return before.getBlock() != after.getBlock();
    }

    /** ブロックの状態が変わるたびに呼ばれる。 */
    @Override
    public void updateContainingBlockInfo() {
        super.updateContainingBlockInfo();
        if (core != null) {
            core.stateChanged();
        }
    }

    // ---- 保存と通信

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (!tag.hasKey(ROOT, Constants.NBT.TAG_COMPOUND)) {
            return;
        }
        NBTTagCompound saved = tag.getCompoundTag(ROOT);
        if (kind == null) {
            BlockEntityKind found = ((PlatformBackend) CrossForgeRuntime.get().backend()).registration.blockEntities.kinds.get(saved.getString(TYPE));
            if (found == null) {
                unknown = saved;
                return;
            }
            create(found);
        }
        readStates(saved);
        core.load(new SavedTag.Reader(saved));
        ticked = false;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagCompound saved = new NBTTagCompound();
        if (core == null) {
            if (unknown != null) {
                tag.setTag(ROOT, unknown);
            }
            return tag;
        }
        core.save(new SavedTag.Writer(saved));
        saved.setString(TYPE, kind.id.toString());
        writeStates(saved);
        tag.setTag(ROOT, saved);
        return tag;
    }

    private void writeStates(NBTTagCompound saved) {
        if (!kind.block.storedProperties().isEmpty()) {
            NBTTagCompound states = new NBTTagCompound();
            for (IProperty<?> property : kind.block.storedProperties()) {
                states.setString(property.getName(), name(property));
            }
            saved.setTag(STATES, states);
        }
    }

    private <T extends Comparable<T>> String name(IProperty<T> property) {
        return property.getName(stored.getValue(property));
    }

    /** 読めない値と、書かれていない値は、いまのままにする。 */
    private void readStates(NBTTagCompound saved) {
        IBlockState state = stored;
        for (IProperty<?> property : kind.block.storedProperties()) {
            state = read(state, property, saved.getCompoundTag(STATES).getString(property.getName()));
        }
        stored = state;
    }

    private static <T extends Comparable<T>> IBlockState read(IBlockState state, IProperty<T> property, String value) {
        com.google.common.base.Optional<T> parsed = property.parseValue(value);
        return parsed.isPresent() ? state.withProperty(property, parsed.get()) : state;
    }

    /** クライアントに送るのは、見た目に要る状態と、synced の値だけ。 */
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        if (kind != null) {
            NBTTagCompound saved = new NBTTagCompound();
            writeStates(saved);
            tag.setTag(ROOT, saved);
            NBTTagCompound synced = new NBTTagCompound();
            core.saveSynced(new SavedTag.Writer(synced));
            if (!synced.hasNoTags()) {
                tag.setTag(SYNCED, synced);
            }
        }
        return tag;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound tag = kind == null ? null : getUpdateTag();
        return tag == null || kind.block.storedProperties().isEmpty() && !tag.hasKey(SYNCED) ? null : new SPacketUpdateTileEntity(pos, -1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        if (kind != null) {
            readStates(tag.getCompoundTag(ROOT));
            if (tag.hasKey(SYNCED, Constants.NBT.TAG_COMPOUND)) {
                core.loadSynced(new SavedTag.Reader(tag.getCompoundTag(SYNCED)));
            }
            world.markBlockRangeForRenderUpdate(pos, pos);
        }
    }

    // ---- 光線

    boolean hasBeams() {
        return kind != null && kind.factory.hasBeams();
    }

    List<BeamQuads> beams() {
        return core == null ? Collections.emptyList() : core.beams();
    }

    /** 描く範囲。光線の端まで広げる。 */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB box = new AxisAlignedBB(pos);
        for (BeamQuads beam : beams()) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                double x = pos.getX() + xyz[i];
                double y = pos.getY() + xyz[i + 1];
                double z = pos.getZ() + xyz[i + 2];
                box = box.union(new AxisAlignedBB(x, y, z, x, y, z));
            }
        }
        return box;
    }

    // ---- 呼ばれる時期

    /** 毎 tick の処理が要らないものも、置いたか読み込んだあとに 1 回は呼ぶ。 */
    @Override
    public void update() {
        if (!world.isRemote && core != null && (!ticked || kind.factory.ticks())) {
            ticked = true;
            core.serverTick();
        }
    }

    void neighborChanged() {
        if (core != null) {
            core.neighborChanged();
        }
    }

    void unloaded() {
        if (core != null) {
            core.unloaded();
        }
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        unloaded();
    }

    /** ブロックが無くなったときに呼ばれる。 */
    @Override
    public void invalidate() {
        super.invalidate();
        unloaded();
    }

    void dropContents() {
        if (core != null) {
            core.removed().forEach(this::drop);
        }
    }

    // ---- 落ちるアイテムに写す中身。DataKey の値は、API 1 と同じ別の複合タグにある

    /** 落ちるもののうち、このブロックのアイテム 1 個だけに中身を写す。2 個以上に写すと、中身が増える。 */
    void keepOn(List<ItemStack> drops) {
        if (core == null || !core.hasKept()) {
            return;
        }
        for (int i = 0; i < drops.size(); i++) {
            ItemStack stack = drops.get(i);
            if (!stack.isEmpty() && stack.getItem() == Item.getItemFromBlock(kind.block)) {
                ItemStack one = ItemHandlerHelper.copyStackWithSize(stack, 1);
                core.saveKept(new SavedTag.Writer(one.getOrCreateSubCompound(ROOT)));
                drops.set(i, one);
                if (stack.getCount() > 1) {
                    drops.add(ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - 1));
                }
                return;
            }
        }
    }

    void placedFrom(ItemStack stack) {
        NBTTagCompound kept = stack.getSubCompound(ROOT);
        if (core != null && kept != null) {
            core.loadKept(new SavedTag.Reader(kept));
        }
    }

    // ---- ほかの MOD への口

    @Override
    public boolean hasCapability(Capability<?> capability, EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? ownPort(side).isPresent()
                : capability == CapabilityEnergy.ENERGY ? ownEnergyPort(side).isPresent()
                : capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY ? ownFluidPort(side).isPresent() : super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return ownPort(side).map(port -> CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.<T>cast(new PlatformItemHandler(port))).orElse(null);
        }
        if (capability == CapabilityEnergy.ENERGY) {
            return ownEnergyPort(side).map(port -> CapabilityEnergy.ENERGY.<T>cast(new PlatformEnergyHandler(port))).orElse(null);
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return ownFluidPort(side).map(port -> CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.<T>cast(new PlatformFluidHandler(port))).orElse(null);
        }
        return super.getCapability(capability, side);
    }

    private Optional<SlotPort> ownPort(EnumFacing side) {
        return core == null ? Optional.empty() : core.itemPort(side == null ? null : NativeValues.direction(side));
    }

    private Optional<AmountPort> ownEnergyPort(EnumFacing side) {
        return core == null ? Optional.empty() : core.energyPort(side == null ? null : NativeValues.direction(side));
    }

    private Optional<TankPort> ownFluidPort(EnumFacing side) {
        return core == null ? Optional.empty() : core.fluidPort(side == null ? null : NativeValues.direction(side));
    }

    // ---- 共通部から呼ばれるもの

    @Override
    public CrossWorld world() {
        return new PlatformWorld(world);
    }

    @Override
    public BlockPosition position() {
        return NativeValues.position(pos);
    }

    @Override
    public CrossBlockState state() {
        return BlockStates.get(world, pos);
    }

    @Override
    public void markChanged() {
        markDirty();
    }

    @Override
    public void redstoneChanged() {
        world.notifyNeighborsOfStateChange(pos, kind.block, false);
    }

    /** 同じ tick に何度呼んでも、ゲームが tick の終わりに 1 回だけ getUpdatePacket を送る。 */
    @Override
    public void sendToClients() {
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 2);
    }

    /** この版には口が無効になったことを知らせる仕組みが無いので、隣の変化として知らせる。 */
    @Override
    public void portsChanged() {
        world.notifyNeighborsOfStateChange(pos, kind.block, false);
    }

    @Override
    public Optional<SlotPort> itemPort(Direction side) {
        BlockPos at = pos.offset(NativeValues.direction(side));
        return PlatformWorld.isLoaded(world, at) ? NeighborPort.find(world, at, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public Optional<AmountPort> energyPort(Direction side) {
        BlockPos at = pos.offset(NativeValues.direction(side));
        return PlatformWorld.isLoaded(world, at) ? NeighborEnergyPort.find(world, at, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public Optional<TankPort> fluidPort(Direction side) {
        BlockPos at = pos.offset(NativeValues.direction(side));
        return PlatformWorld.isLoaded(world, at) ? NeighborFluidPort.find(world, at, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public void exchange(CrossPlayer player, Hand hand, CrossItemStack result) {
        EntityPlayer user = ((PlatformPlayer) player).player();
        if (user.capabilities.isCreativeMode) {
            return;
        }
        EnumHand used = NativeValues.hand(hand);
        ItemStack held = user.getHeldItem(used);
        held.shrink(1);
        ItemStack filled = ((PlatformStack) result).stack();
        if (held.isEmpty()) {
            user.setHeldItem(used, filled);
        } else if (!user.inventory.addItemStackToInventory(filled)) {
            user.dropItem(filled, false);
        }
    }

    @Override
    public void drop(CrossItemStack stack) {
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), ((PlatformStack) stack).stack().copy());
    }

    /** addItemStackToInventory は、クリエイティブモードで持ちきれない分を消すので使わない。 */
    @Override
    public int give(CrossPlayer player, CrossItemStack given) {
        EntityPlayer target = ((PlatformPlayer) player).player();
        NonNullList<ItemStack> slots = target.inventory.mainInventory;
        ItemStack stack = ((PlatformStack) given).stack();
        int left = stack.getCount();
        for (int step = 0; step < slots.size() * 2 && left > 0; step++) {
            int slot = step % slots.size();
            ItemStack current = slots.get(slot);
            // 1 周目は同じアイテムに重ね、2 周目で空きに入れる
            if (step < slots.size() ? PlatformStack.same(current, stack) : current.isEmpty()) {
                int count = Math.min(left, stack.getMaxStackSize() - current.getCount());
                if (count > 0) {
                    slots.set(slot, ItemHandlerHelper.copyStackWithSize(stack, current.getCount() + count));
                    left -= count;
                }
            }
        }
        target.inventory.markDirty();
        return stack.getCount() - left;
    }

    // ---- 空のインベントリ

    /** /setblock、/fill、/clone と構造物の設置が、替える前に呼ぶ。消さないと、移した先と落としたもので 2 倍になる。 */
    @Override
    public void clear() {
        if (core != null) {
            core.restore(empty);
            markDirty();
        }
    }

    @Override
    public int getSizeInventory() {
        return 0;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeStackFromSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
    }

    @Override
    public int getInventoryStackLimit() {
        return 0;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return false;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public String getName() {
        return ROOT;
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }
}
