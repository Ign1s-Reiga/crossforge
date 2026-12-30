package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.reiga7953.crossforge2.tck.TckEnergyPort;
import net.reiga7953.crossforge2.tck.TckFluidPort;
import net.reiga7953.crossforge2.tck.TckPort;

import java.util.Optional;

/** ほかの MOD と同じ問い合わせ方で得た、出し入れの口。 */
final class TckPorts {
    private TckPorts() {
    }

    private static <T> LazyOptional<T> query(Capability<T> capability, ServerLevel level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) == null ? LazyOptional.empty() : level.getBlockEntity(pos).getCapability(capability, side);
    }

    static Optional<TckPort> find(ServerLevel level, BlockPos pos, Direction side) {
        return query(TckCapabilities.ITEMS, level, pos, side).resolve().map(TckItemHandler::new);
    }

    static void onInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        query(TckCapabilities.ITEMS, level, pos, side).addListener(old -> listener.run());
    }

    static Optional<TckEnergyPort> findEnergy(ServerLevel level, BlockPos pos, Direction side) {
        return query(TckCapabilities.ENERGY, level, pos, side).resolve().map(TckEnergyHandler::new);
    }

    static void onEnergyInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        query(TckCapabilities.ENERGY, level, pos, side).addListener(old -> listener.run());
    }

    static Optional<TckFluidPort> findFluid(ServerLevel level, BlockPos pos, Direction side) {
        return query(TckCapabilities.FLUIDS, level, pos, side).resolve().map(TckFluidHandler::new);
    }

    static void onFluidInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        query(TckCapabilities.FLUIDS, level, pos, side).addListener(old -> listener.run());
    }

    /** 1.21.9 より前の口には、取り引きが無い。 */
    static void inTransaction(Runnable action) {
    }

    static void checkTransactions(ServerLevel level, BlockPos pos, Direction first, Direction second) {
    }
}
