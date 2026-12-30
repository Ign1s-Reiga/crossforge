package net.reiga7953.crossforge2.tck.platform;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.spi.TankPort;
import net.reiga7953.crossforge2.tck.TckFluidPort;

import java.util.ArrayList;
import java.util.List;

/** この版の Forge には液体の種類が無いので、CrossForge の MOD どうしで使う口を包む。 */
final class TckFluidHandler implements TckFluidPort {
    @CapabilityInject(TankPort.class)
    static Capability<TankPort> PORT;

    private final TankPort port;

    TckFluidHandler(TankPort port) {
        this.port = port;
    }

    @Override
    public String contents() {
        List<String> tanks = new ArrayList<>();
        for (int tank = 0; tank < port.size(); tank++) {
            tanks.add(port.fluid(tank).map(Id::toString).orElse("empty") + " " + port.amount(tank) + "/" + port.capacity(tank));
        }
        return String.join(", ", tanks);
    }

    @Override
    public int insert(String fluid, int amount, boolean commit) {
        int inserted = port.insert(TankPort.ANY, Id.parse(fluid), amount, !commit);
        if (commit && inserted > 0) {
            port.committed();
        }
        return inserted;
    }

    @Override
    public int extract(String fluid, int amount, boolean commit) {
        int extracted = port.extract(TankPort.ANY, Id.parse(fluid), amount, !commit);
        if (commit && extracted > 0) {
            port.committed();
        }
        return extracted;
    }

    /** この口は、データの付いた液体を表せない。 */
    @Override
    public int insertWithData(String fluid, int amount) {
        return 0;
    }
}
