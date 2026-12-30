package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.Optional;

/** ほかの MOD との液体の口。この版の Forge の Capability は使えないので、CrossForge の MOD どうしだけをつなぐ。 */
final class NativeTanks {
    private NativeTanks() {
    }

    /** 液体を登録するしくみが無いので、何もしない。 */
    static void listen(IEventBus modBus, Registration registration) {
    }

    static boolean matches(Capability<?> capability) {
        return capability == SharedTanks.PORT;
    }

    static Object expose(TankPort port) {
        return port;
    }

    static Optional<TankPort> find(World level, BlockPos pos, Direction side) {
        TileEntity be = level.getTileEntity(pos);
        return be == null ? Optional.empty() : Optional.ofNullable(be.getCapability(SharedTanks.PORT, side).orElse(null));
    }
}
