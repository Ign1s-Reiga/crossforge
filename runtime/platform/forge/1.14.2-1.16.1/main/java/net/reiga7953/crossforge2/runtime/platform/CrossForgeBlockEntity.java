package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.IClearable;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.BeamQuads;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityHost;
import net.reiga7953.crossforge2.spi.SlotPort;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

final class CrossForgeBlockEntity extends LoadedBlockEntity implements BlockEntityHost, ITickableTileEntity, IClearable {
    /** 保存した内容のうち、CrossForge のものを入れる名前。 */
    static final String ROOT = "crossforge2";
    /** クライアントに届く内容のうち、CrossForge のものを入れる名前。保存する {@link #ROOT} とは分ける。 */
    private static final String SYNCED = "crossforge2_synced";
    /** 手持ちとホットバーの枠の数。防具とオフハンドを含まない。 */
    private static final int INVENTORY_SIZE = 36;

    final BlockEntityCore core;
    private final boolean ticks;
    private final Object empty;
    private boolean ticked;
    /** 渡してある口。面を指定しないものは null がキー。 */
    private final Map<Direction, LazyOptional<IItemHandler>> itemHandlers = new HashMap<>();
    private final Map<Direction, LazyOptional<IEnergyStorage>> energyHandlers = new HashMap<>();
    private final Map<Direction, LazyOptional<Object>> fluidHandlers = new HashMap<>();

    CrossForgeBlockEntity(BlockEntityKind kind) {
        super(kind.type);
        ticks = kind.factory.ticks();
        core = kind.factory.create(this);
        empty = core.snapshot();
    }

    /** クライアントに届く内容には入っていない。 */
    @Override
    void loaded(CompoundNBT tag) {
        INBT saved = tag.get(ROOT);
        if (saved instanceof CompoundNBT) {
            core.load(new SavedTag.Reader((CompoundNBT) saved));
            ticked = false;
        }
    }

    @Override
    public CompoundNBT write(CompoundNBT tag) {
        super.write(tag);
        CompoundNBT saved = new CompoundNBT();
        core.save(new SavedTag.Writer(saved));
        tag.put(ROOT, saved);
        return tag;
    }

    // ---- クライアントに送る値

    @Override
    public CompoundNBT getUpdateTag() {
        CompoundNBT tag = super.getUpdateTag();
        CompoundNBT synced = new CompoundNBT();
        core.saveSynced(new SavedTag.Writer(synced));
        if (!synced.isEmpty()) {
            tag.put(SYNCED, synced);
        }
        return tag;
    }

    /** ブロックの状態が変わったときにも呼ばれるので、送る値が無ければ何も送らない。 */
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        CompoundNBT tag = getUpdateTag();
        return tag.contains(SYNCED) ? new SUpdateTileEntityPacket(getPos(), -1, tag) : null;
    }

    @Override
    public void onDataPacket(NetworkManager network, SUpdateTileEntityPacket packet) {
        received(packet.getNbtCompound());
    }

    @Override
    void received(CompoundNBT tag) {
        INBT synced = tag.get(SYNCED);
        if (synced instanceof CompoundNBT) {
            core.loadSynced(new SavedTag.Reader((CompoundNBT) synced));
        }
    }

    /** 描く範囲。光線の端まで広げる。 */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB box = new AxisAlignedBB(getPos());
        for (BeamQuads beam : core.beams()) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                double x = getPos().getX() + xyz[i];
                double y = getPos().getY() + xyz[i + 1];
                double z = getPos().getZ() + xyz[i + 2];
                box = box.union(new AxisAlignedBB(x, y, z, x, y, z));
            }
        }
        return box;
    }

    /** 毎 tick の処理が要らないものも、置いたか読み込んだあとに 1 回は呼ぶ。 */
    @Override
    public void tick() {
        if (!world.isRemote() && (ticks || !ticked)) {
            ticked = true;
            core.serverTick();
        }
    }

    /** ブロックが別のものに替わるときに呼ぶ。 */
    void dropContents() {
        core.removed().forEach(this::drop);
    }

    /**
     * 落ちるもののうち、このブロックのアイテム 1 個だけに中身を写す。2 個以上に写すと、中身が増える。DataKey の名前には「:」があるので、同じ複合タグの中で重ならない。
     *
     * @param block 壊れたあとの getBlockState は、覚えていなければ空気を返すので、呼ぶ側から受け取る
     */
    List<ItemStack> keepOn(List<ItemStack> drops, Item block) {
        if (!core.hasKept()) {
            return drops;
        }
        List<ItemStack> kept = new ArrayList<>(drops);
        for (int i = 0; i < kept.size(); i++) {
            ItemStack stack = kept.get(i);
            if (!stack.isEmpty() && stack.getItem() == block) {
                ItemStack one = PlatformStack.copy(stack, 1);
                core.saveKept(new SavedTag.Writer(one.getOrCreateChildTag(ROOT)));
                kept.set(i, one);
                if (stack.getCount() > 1) {
                    kept.add(PlatformStack.copy(stack, stack.getCount() - 1));
                }
                break;
            }
        }
        return kept;
    }

    /** アイテムから置いた直後に、サーバー側で呼ぶ。 */
    void loadKept(ItemStack stack) {
        CompoundNBT saved = stack.getChildTag(ROOT);
        if (saved != null) {
            core.loadKept(new SavedTag.Reader(saved));
        }
    }

    /** ブロックの状態が変わったときに呼ばれる。 */
    @Override
    public void updateContainingBlockInfo() {
        super.updateContainingBlockInfo();
        core.stateChanged();
    }

    @Override
    public void remove() {
        super.remove();
        core.unloaded();
    }

    /** この版は、チャンクが外れたときに remove を呼ばない。 */
    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        core.unloaded();
    }

    /** /clone、/fill、/setblock と構造物の設置が、替える前に呼ぶ。消さないと、移した先と落としたもので 2 倍になる。 */
    @Override
    public void clear() {
        core.restore(empty);
        markDirty();
    }

    @Override
    public CrossWorld world() {
        return new PlatformWorld(world);
    }

    @Override
    public BlockPosition position() {
        return NativeValues.position(getPos());
    }

    @Override
    public CrossBlockState state() {
        return BlockStates.of(getBlockState());
    }

    @Override
    public void markChanged() {
        markDirty();
    }

    @Override
    public void redstoneChanged() {
        if (!world.isRemote()) {
            world.notifyNeighborsOfStateChange(getPos(), getBlockState().getBlock());
        }
    }

    /** 同じ tick に何度呼んでも、ゲームが tick の終わりに 1 回だけ getUpdatePacket を送る。 */
    @Override
    public void sendToClients() {
        if (!world.isRemote()) {
            world.notifyBlockUpdate(getPos(), getBlockState(), getBlockState(), Constants.BlockFlags.DEFAULT);
        }
    }

    @Override
    public Optional<SlotPort> itemPort(net.reiga7953.crossforge2.api.world.Direction side) {
        BlockPos pos = getPos().offset(NativeValues.direction(side));
        return new PlatformWorld(world).isLoaded(pos) ? NeighborPort.find(world, pos, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public Optional<AmountPort> energyPort(net.reiga7953.crossforge2.api.world.Direction side) {
        BlockPos pos = getPos().offset(NativeValues.direction(side));
        return new PlatformWorld(world).isLoaded(pos) ? NeighborEnergyPort.find(world, pos, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public Optional<TankPort> fluidPort(net.reiga7953.crossforge2.api.world.Direction side) {
        BlockPos pos = getPos().offset(NativeValues.direction(side));
        return new PlatformWorld(world).isLoaded(pos) ? NativeTanks.find(world, pos, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    /** 持ちきれない分を落とすことも、クリエイティブモードでの扱いも、バニラのバケツと同じにする。 */
    @Override
    public void exchange(CrossPlayer player, Hand hand, CrossItemStack result) {
        PlayerEntity user = ((PlatformPlayer) player).player();
        net.minecraft.util.Hand used = hand == Hand.MAIN_HAND ? net.minecraft.util.Hand.MAIN_HAND : net.minecraft.util.Hand.OFF_HAND;
        ItemStack held = user.getHeldItem(used);
        ItemStack given = ((PlatformStack) result).stack();
        // DrinkHelper.createFilledResult は 1.16.2 からなので、同じことをここで行う
        if (user.abilities.isCreativeMode) {
            if (!user.inventory.hasItemStack(given)) {
                user.inventory.addItemStackToInventory(given);
            }
            return;
        }
        held.shrink(1);
        if (held.isEmpty()) {
            user.setHeldItem(used, given);
        } else if (!user.inventory.addItemStackToInventory(given)) {
            user.dropItem(given, false);
        }
    }

    @Override
    public void drop(CrossItemStack stack) {
        BlockPos pos = getPos();
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), ((PlatformStack) stack).stack().copy());
    }

    /** addItemStackToInventory は、クリエイティブモードで持ちきれない分を消すので使わない。 */
    @Override
    public int give(CrossPlayer player, CrossItemStack stack) {
        PlayerInventory inventory = ((PlatformPlayer) player).player().inventory;
        int left = stack.count();
        for (int step = 0; step < INVENTORY_SIZE * 2 && left > 0; step++) {
            int slot = step % INVENTORY_SIZE;
            ItemStack current = inventory.getStackInSlot(slot);
            // 1 周目は同じアイテムに重ね、2 周目で空きに入れる
            if (step < INVENTORY_SIZE ? PlatformStack.same(current, ((PlatformStack) stack).stack()) : current.isEmpty()) {
                int count = Math.min(left, ((PlatformStack) stack).stack().getMaxStackSize() - current.getCount());
                if (count > 0) {
                    inventory.setInventorySlotContents(slot, PlatformStack.copy(((PlatformStack) stack).stack(), current.getCount() + count));
                    left -= count;
                }
            }
        }
        return stack.count() - left;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        net.reiga7953.crossforge2.api.world.Direction from = side == null ? null : NativeValues.direction(side);
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return find(itemHandlers, side, () -> core.itemPort(from).map(PlatformItemHandler::new)).cast();
        }
        if (capability == CapabilityEnergy.ENERGY) {
            return find(energyHandlers, side, () -> core.energyPort(from).map(PlatformEnergyHandler::new)).cast();
        }
        if (NativeTanks.matches(capability)) {
            return find(fluidHandlers, side, () -> core.fluidPort(from).map(NativeTanks::expose)).cast();
        }
        return super.getCapability(capability, side);
    }

    private static <T> LazyOptional<T> find(Map<Direction, LazyOptional<T>> handlers, Direction side, Supplier<Optional<T>> port) {
        LazyOptional<T> handler = handlers.get(side);
        if (handler == null) {
            T found = port.get().orElse(null);
            if (found == null) {
                return LazyOptional.empty();
            }
            handler = LazyOptional.of(() -> found);
            handlers.put(side, handler);
        }
        return handler;
    }

    @Override
    protected void invalidateCaps() {
        super.invalidateCaps();
        invalidateHandlers();
    }

    private void invalidateHandlers() {
        List<LazyOptional<?>> old = new ArrayList<>(itemHandlers.values());
        old.addAll(energyHandlers.values());
        old.addAll(fluidHandlers.values());
        // 知らせた先が、その場で取り直すことがある
        itemHandlers.clear();
        energyHandlers.clear();
        fluidHandlers.clear();
        old.forEach(LazyOptional::invalidate);
    }

    /** 口が無かった面を覚えている MOD には、隣の変化として知らせる。 */
    @Override
    public void portsChanged() {
        invalidateHandlers();
        world.notifyNeighborsOfStateChange(getPos(), getBlockState().getBlock());
    }
}
