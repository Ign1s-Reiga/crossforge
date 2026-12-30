package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** ほかの MOD から見た、CrossForge のブロックの液体の口。journal はアイテムの口と同じもので、確定したときの処理もそこにある。 */
record PlatformFluidHandler(TankPort port, SnapshotJournal<Object> journal) implements ResourceHandler<FluidResource> {
    @Override
    public int size() {
        return port.size();
    }

    @Override
    public FluidResource getResource(int index) {
        return port.fluid(index).map(Fluids::resource).orElse(FluidResource.EMPTY);
    }

    @Override
    public long getAmountAsLong(int index) {
        return port.amount(index);
    }

    /** 取り出すだけのタンクでも、いま入っている液体の量は、入る量と並べて表示できるようにする。 */
    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return resource.isEmpty() || isValid(index, resource) || resource.equals(getResource(index)) ? port.capacity(index) : 0;
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return Fluids.id(resource).filter(fluid -> port.accepts(index, fluid)).isPresent();
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        Optional<Id> fluid = Fluids.id(resource);
        if (index < 0 || fluid.isEmpty() || port.insert(index, fluid.get(), amount, true) == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        return port.insert(index, fluid.get(), amount, false);
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        Optional<Id> fluid = Fluids.id(resource);
        if (index < 0 || fluid.isEmpty() || port.extract(index, fluid.get(), amount, true) == 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        return port.extract(index, fluid.get(), amount, false);
    }
}
