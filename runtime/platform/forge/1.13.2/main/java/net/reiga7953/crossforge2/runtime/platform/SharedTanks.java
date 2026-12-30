package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.INBTBase;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.reiga7953.crossforge2.spi.TankPort;

/**
 * CrossForge の MOD どうしだけで通じる、液体の口。この版の Forge は液体の登録を外していて、FluidStack が種類を持てない。
 * CrossForge を使わない MOD とは、液体をやり取りできない（Capability Matrix の transfer.fluid）。
 */
final class SharedTanks {
    @CapabilityInject(TankPort.class)
    static Capability<TankPort> PORT;

    private SharedTanks() {
    }

    static void register() {
        CapabilityManager.INSTANCE.register(TankPort.class, new Capability.IStorage<TankPort>() {
            @Override
            public INBTBase writeNBT(Capability<TankPort> capability, TankPort port, EnumFacing side) {
                return null;
            }

            @Override
            public void readNBT(Capability<TankPort> capability, TankPort port, EnumFacing side, INBTBase saved) {
            }
        }, () -> {
            throw new UnsupportedOperationException();
        });
    }
}
