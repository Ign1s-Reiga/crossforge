package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.reiga7953.crossforge2.tck.TckFluidPort;

import java.util.ArrayList;
import java.util.List;

record TckFluidHandler(ResourceHandler<FluidResource> handler) implements TckFluidPort {
    private static FluidResource fluid(String id) {
        return FluidResource.of(BuiltInRegistries.FLUID.getOptional(TckVersion.id(id)).orElseThrow());
    }

    @Override
    public String contents() {
        List<String> tanks = new ArrayList<>();
        for (int tank = 0; tank < handler.size(); tank++) {
            FluidResource fluid = handler.getResource(tank);
            tanks.add((fluid.isEmpty() ? "empty" : BuiltInRegistries.FLUID.getKey(fluid.getFluid()))
                    + " " + handler.getAmountAsLong(tank) + "/" + handler.getCapacityAsLong(tank, fluid));
        }
        return String.join(", ", tanks);
    }

    private int insert(FluidResource fluid, int amount, boolean commit) {
        try (Transaction transaction = Transaction.open(null)) {
            int inserted = handler.insert(fluid, amount, transaction);
            if (commit) {
                transaction.commit();
            }
            return inserted;
        }
    }

    @Override
    public int insert(String fluid, int amount, boolean commit) {
        return insert(fluid(fluid), amount, commit);
    }

    @Override
    public int extract(String fluid, int amount, boolean commit) {
        try (Transaction transaction = Transaction.open(null)) {
            int extracted = handler.extract(fluid(fluid), amount, transaction);
            if (commit) {
                transaction.commit();
            }
            return extracted;
        }
    }

    @Override
    public int insertWithData(String fluid, int amount) {
        return insert(fluid(fluid).with(DataComponents.RARITY, Rarity.EPIC), amount, true);
    }
}
