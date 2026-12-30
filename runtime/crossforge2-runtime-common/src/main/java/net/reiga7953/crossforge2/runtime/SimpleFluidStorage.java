package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.FluidStorage;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

import java.util.List;
import java.util.Optional;

/** MOD から見た、自分のタンク 1 つ。バケツは 1 杯が丸ごと移るときだけ動かすので、端数は出ない。 */
final class SimpleFluidStorage extends SimpleFluidPort implements FluidStorage {
    private static final int BUCKET_AMOUNT = 1000;
    private static final Id BUCKET = Id.of("minecraft", "bucket");
    /** 中身の入ったバケツ。並びは {@link FluidTank#FLUIDS} と同じ。登録名は、どのターゲットでも同じ。 */
    private static final List<Id> FILLED_BUCKETS = List.of(Id.of("minecraft", "water_bucket"), Id.of("minecraft", "lava_bucket"));

    private final BlockEntityInstance owner;
    private final FluidTank tank;

    SimpleFluidStorage(BlockEntityInstance owner, FluidTank tank) {
        super(new FluidTankPort(owner, List.of(tank), null));
        this.owner = owner;
        this.tank = tank;
    }

    @Override
    public Optional<Id> fluid() {
        return port.fluid(0);
    }

    @Override
    public int amount() {
        return port.amount(0);
    }

    @Override
    public int capacity() {
        return tank.def.capacity();
    }

    @Override
    public int fill(Id fluid, int amount) {
        return changed(tank.insert(fluid, amount, false));
    }

    @Override
    public int drain(int amount) {
        return changed(tank.extract(tank.contents().fluid(), amount, false));
    }

    private int changed(int amount) {
        if (amount > 0) {
            owner.host.markChanged();
        }
        return amount;
    }

    @Override
    public boolean useContainer(BlockUseContext use) {
        if (use.isClientWorld()) {
            return false;
        }
        FluidTank.Contents before = tank.contents();
        Id held = use.stack().itemId();
        Id result = empty(held);
        result = result == null ? fill(held) : result;
        CrossItemStack bucket = result == null ? null : owner.type.stacks.create(result, 1).orElse(null);
        if (bucket == null) {
            tank.restore(before);
            return false;
        }
        owner.host.markChanged();
        owner.host.exchange((CrossPlayer) EventScope.unwrap(use.player()), use.hand(), bucket);
        return true;
    }

    /** 中身の入ったバケツを、タンクに空ける。 @return 替わったあとのバケツ。できなければ、何も変えずに null */
    private Id empty(Id bucket) {
        int number = FILLED_BUCKETS.indexOf(bucket);
        Id fluid = number < 0 ? null : FluidTank.FLUIDS.get(number);
        if (fluid == null || tank.def.isOutput() || !tank.def.isAccepted(fluid) || tank.insert(fluid, BUCKET_AMOUNT, true) < BUCKET_AMOUNT) {
            return null;
        }
        tank.insert(fluid, BUCKET_AMOUNT, false);
        return BUCKET;
    }

    /** 空のバケツを、タンクの液体で満たす。戻り値は {@link #empty} と同じ。 */
    private Id fill(Id bucket) {
        Id fluid = tank.contents().fluid();
        int number = fluid == null ? -1 : FluidTank.FLUIDS.indexOf(fluid);
        if (number < 0 || !bucket.equals(BUCKET) || tank.extract(fluid, BUCKET_AMOUNT, true) < BUCKET_AMOUNT) {
            return null;
        }
        tank.extract(fluid, BUCKET_AMOUNT, false);
        return FILLED_BUCKETS.get(number);
    }

    @Override
    public boolean emptyContainer(SlotsDef from, int fromSlot, SlotsDef to, int toSlot) {
        return useSlots(true, owner.inventory(from), fromSlot, owner.inventory(to), toSlot);
    }

    @Override
    public boolean fillContainer(SlotsDef from, int fromSlot, SlotsDef to, int toSlot) {
        return useSlots(false, owner.inventory(from), fromSlot, owner.inventory(to), toSlot);
    }

    /** 途中で入らないと分かったら、すべてを元に戻す。 */
    private boolean useSlots(boolean emptying, Inventory from, int fromSlot, Inventory to, int toSlot) {
        FluidTank.Contents before = tank.contents();
        CrossItemStack[] fromBefore = from.contents();
        CrossItemStack[] toBefore = to.contents();
        Id held = from.contents()[fromSlot].itemId();
        Id result = emptying ? empty(held) : fill(held);
        CrossItemStack bucket = result == null ? null : owner.type.stacks.create(result, 1).orElse(null);
        if (bucket != null && from.extract(fromSlot, 1, false) == 1 && to.insert(toSlot, bucket, false) == 1) {
            owner.host.markChanged();
            return true;
        }
        from.restore(fromBefore);
        to.restore(toBefore);
        tank.restore(before);
        return false;
    }
}
