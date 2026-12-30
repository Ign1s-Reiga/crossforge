package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.reiga7953.crossforge2.tck.TckEnergyPort;
import net.reiga7953.crossforge2.tck.TckFluidPort;
import net.reiga7953.crossforge2.tck.TckPort;

import java.util.Optional;

/** ほかの MOD と同じ問い合わせ方で得た、出し入れの口。 */
final class TckPorts {
    private TckPorts() {
    }

    static Optional<TckPort> find(ServerLevel level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side)).map(TckItemHandler::new);
    }

    static void onInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos, side, () -> true, listener).getCapability();
    }

    static Optional<TckEnergyPort> findEnergy(ServerLevel level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side)).map(TckEnergyHandler::new);
    }

    static void onEnergyInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level, pos, side, () -> true, listener).getCapability();
    }

    static Optional<TckFluidPort> findFluid(ServerLevel level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side)).map(TckFluidHandler::new);
    }

    static void onFluidInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, level, pos, side, () -> true, listener).getCapability();
    }

    /** 1.21.9 より前の口には、取り引きが無い。 */
    static void inTransaction(Runnable action) {
    }

    static void checkTransactions(ServerLevel level, BlockPos pos, Direction first, Direction second) {
    }
}
