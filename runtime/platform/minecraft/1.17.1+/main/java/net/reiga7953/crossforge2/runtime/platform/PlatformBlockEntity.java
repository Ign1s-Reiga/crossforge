package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.BeamQuads;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityHost;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SlotPort;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** ブロックエンティティのうち、どの版でも同じところ。保存とほかの MOD への窓口は CrossForgeBlockEntity にある。 */
abstract class PlatformBlockEntity extends BlockEntity implements BlockEntityHost, Clearable {
    /** 保存した内容のうち、CrossForge のものを入れる名前。 */
    static final String ROOT = "crossforge2";

    final BlockEntityCore core;
    private final boolean ticks;
    private final Object empty;
    private boolean ticked;

    PlatformBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind.type, pos, state);
        ticks = kind.factory.ticks();
        core = kind.factory.create(this);
        empty = core.snapshot();
    }

    final void loadCore(SaveReader saved) {
        core.load(saved);
        ticked = false;
    }

    /** 毎 tick の処理が要らないものも、置いたか読み込んだあとに 1 回は呼ぶ。 */
    final void serverTick() {
        if (ticks || !ticked) {
            ticked = true;
            core.serverTick();
        }
    }

    /** ブロックが別のものに替わるときに呼ぶ。 */
    final void dropContents() {
        core.removed().forEach(this::drop);
    }

    /** 落ちるもののうち、このブロックのアイテム 1 個だけに中身を写す。2 個以上に写すと、中身が増える。 */
    final List<ItemStack> keepOn(List<ItemStack> drops) {
        if (!core.hasKept()) {
            return drops;
        }
        List<ItemStack> kept = new ArrayList<>(drops);
        for (int i = 0; i < kept.size(); i++) {
            ItemStack stack = kept.get(i);
            if (!stack.isEmpty() && stack.is(getBlockState().getBlock().asItem())) {
                ItemStack one = PlatformStack.copy(stack, 1);
                KeptData.write(core, level, one);
                kept.set(i, one);
                if (stack.getCount() > 1) {
                    kept.add(PlatformStack.copy(stack, stack.getCount() - 1));
                }
                break;
            }
        }
        return kept;
    }

    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        core.stateChanged();
    }

    /** チャンクが外れたときと、ブロックが無くなったときに呼ばれる。 */
    @Override
    public void setRemoved() {
        super.setRemoved();
        core.unloaded();
    }

    /** 1.21.4 までの /clone、/fill、/setblock と構造物の設置が、替える前に呼ぶ。消さないと、移した先と落としたもので 2 倍になる。 */
    @Override
    public void clearContent() {
        core.restore(empty);
        setChanged();
    }

    @Override
    public CrossWorld world() {
        return new PlatformWorld(level);
    }

    @Override
    public BlockPosition position() {
        return NativeValues.position(getBlockPos());
    }

    @Override
    public CrossBlockState state() {
        return BlockStates.of(getBlockState());
    }

    @Override
    public void markChanged() {
        setChanged();
    }

    @Override
    public void redstoneChanged() {
        if (!level.isClientSide()) {
            level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
        }
    }

    /** 同じ tick に何度呼んでも、ゲームが tick の終わりに 1 回だけ getUpdatePacket を送る。 */
    @Override
    public void sendToClients() {
        if (level instanceof ServerLevel server) {
            server.getChunkSource().blockChanged(getBlockPos());
        }
    }

    @Override
    public Optional<SlotPort> itemPort(Direction side) {
        BlockPos pos = getBlockPos().relative(NativeValues.direction(side));
        return new PlatformWorld(level).isLoaded(pos) ? NeighborPort.find(level, pos, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public Optional<AmountPort> energyPort(Direction side) {
        BlockPos pos = getBlockPos().relative(NativeValues.direction(side));
        return new PlatformWorld(level).isLoaded(pos) ? NeighborEnergyPort.find(level, pos, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    @Override
    public Optional<TankPort> fluidPort(Direction side) {
        BlockPos pos = getBlockPos().relative(NativeValues.direction(side));
        return new PlatformWorld(level).isLoaded(pos) ? NeighborFluidPort.find(level, pos, NativeValues.direction(side.opposite())) : Optional.empty();
    }

    /** 描く範囲。光線の端まで広げる。Forge が呼ぶ。NeoForge では BeamRenderer が呼ぶ。 */
    public AABB getRenderBoundingBox() {
        AABB box = new AABB(getBlockPos());
        for (BeamQuads beam : core.beams()) {
            float[] xyz = beam.xyz();
            for (int i = 0; i < xyz.length; i += 3) {
                double x = getBlockPos().getX() + xyz[i];
                double y = getBlockPos().getY() + xyz[i + 1];
                double z = getBlockPos().getZ() + xyz[i + 2];
                box = box.minmax(new AABB(x, y, z, x, y, z));
            }
        }
        return box;
    }

    /** 持ちきれない分を落とすことも、クリエイティブモードでの扱いも、バニラのバケツと同じにする。 */
    @Override
    public void exchange(CrossPlayer player, Hand hand, CrossItemStack result) {
        Player user = ((PlatformPlayer) player).player();
        InteractionHand used = hand == Hand.MAIN_HAND ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        user.setItemInHand(used, ItemUtils.createFilledResult(user.getItemInHand(used), user, ((PlatformStack) result).stack()));
    }

    @Override
    public void drop(CrossItemStack stack) {
        BlockPos pos = getBlockPos();
        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), ((PlatformStack) stack).stack().copy());
    }

    /** Inventory.add は、クリエイティブモードで持ちきれない分を消すので使わない。 */
    @Override
    public int give(CrossPlayer player, CrossItemStack stack) {
        Inventory inventory = ((PlatformPlayer) player).player().getInventory();
        int left = stack.count();
        for (int step = 0; step < Inventory.INVENTORY_SIZE * 2 && left > 0; step++) {
            int slot = step % Inventory.INVENTORY_SIZE;
            ItemStack current = inventory.getItem(slot);
            // 1 周目は同じアイテムに重ね、2 周目で空きに入れる
            if (step < Inventory.INVENTORY_SIZE ? PlatformStack.same(current, ((PlatformStack) stack).stack()) : current.isEmpty()) {
                int count = Math.min(left, ((PlatformStack) stack).stack().getMaxStackSize() - current.getCount());
                if (count > 0) {
                    inventory.setItem(slot, PlatformStack.copy(((PlatformStack) stack).stack(), current.getCount() + count));
                    left -= count;
                }
            }
        }
        return stack.count() - left;
    }
}
