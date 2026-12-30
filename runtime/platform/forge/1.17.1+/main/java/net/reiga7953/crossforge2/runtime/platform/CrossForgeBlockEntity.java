package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

final class CrossForgeBlockEntity extends SavedBlockEntity {
    /** 渡してある口。面を指定しないものは null がキー。 */
    private final Map<Direction, LazyOptional<IItemHandler>> itemHandlers = new HashMap<>();
    private final Map<Direction, LazyOptional<IEnergyStorage>> energyHandlers = new HashMap<>();
    private final Map<Direction, LazyOptional<IFluidHandler>> fluidHandlers = new HashMap<>();

    CrossForgeBlockEntity(BlockEntityKind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        net.reiga7953.crossforge2.api.world.Direction from = side == null ? null : NativeValues.direction(side);
        if (capability == Ports.ITEMS) {
            return find(itemHandlers, side, () -> core.itemPort(from).map(PlatformItemHandler::new)).cast();
        }
        if (capability == Ports.ENERGY) {
            return find(energyHandlers, side, () -> core.energyPort(from).map(PlatformEnergyHandler::new)).cast();
        }
        if (capability == Ports.FLUIDS) {
            return find(fluidHandlers, side, () -> core.fluidPort(from).map(PlatformFluidHandler::new)).cast();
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
    public void invalidateCaps() {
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
        level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
    }
}
