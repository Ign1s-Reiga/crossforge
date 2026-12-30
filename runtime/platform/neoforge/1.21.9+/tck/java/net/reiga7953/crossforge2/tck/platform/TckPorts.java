package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.reiga7953.crossforge2.tck.TckEnergyPort;
import net.reiga7953.crossforge2.tck.TckFluidPort;
import net.reiga7953.crossforge2.tck.TckPort;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** ほかの MOD と同じ問い合わせ方で得た、出し入れの口。 */
final class TckPorts {
    private TckPorts() {
    }

    static Optional<TckPort> find(ServerLevel level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.Item.BLOCK, pos, side)).map(TckItemHandler::new);
    }

    static void onInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        BlockCapabilityCache.create(Capabilities.Item.BLOCK, level, pos, side, () -> true, listener).getCapability();
    }

    static Optional<TckEnergyPort> findEnergy(ServerLevel level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.Energy.BLOCK, pos, side)).map(TckEnergyHandler::new);
    }

    static void onEnergyInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, pos, side, () -> true, listener).getCapability();
    }

    static Optional<TckFluidPort> findFluid(ServerLevel level, BlockPos pos, Direction side) {
        return Optional.ofNullable(level.getCapability(Capabilities.Fluid.BLOCK, pos, side)).map(TckFluidHandler::new);
    }

    static void onFluidInvalidated(ServerLevel level, BlockPos pos, Direction side, Runnable listener) {
        BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, level, pos, side, () -> true, listener).getCapability();
    }

    static void inTransaction(Runnable action) {
        try (Transaction root = Transaction.open(null)) {
            action.run();
        }
    }

    /**
     * 入れ子の取り引きを、2 つの面から混ぜて使い、内側だけの取り消し、外側の取り消し、確定のあとの中身を調べる。
     * 面ごとか、アイテムとエネルギーと液体で別々に記録を持つと、外側の取り消しで中身が変わる。
     */
    static void checkTransactions(ServerLevel level, BlockPos pos, Direction first, Direction second) {
        ResourceHandler<ItemResource> a = level.getCapability(Capabilities.Item.BLOCK, pos, first);
        ResourceHandler<ItemResource> b = level.getCapability(Capabilities.Item.BLOCK, pos, second);
        EnergyHandler energyA = level.getCapability(Capabilities.Energy.BLOCK, pos, first);
        EnergyHandler energyB = level.getCapability(Capabilities.Energy.BLOCK, pos, second);
        ItemResource dirt = ItemResource.of(Items.DIRT);
        try (Transaction root = Transaction.open(null)) {
            for (int slot = 0; slot < a.size(); slot++) {
                a.extract(slot, a.getResource(slot).isEmpty() ? dirt : a.getResource(slot), 64, root);
            }
            root.commit();
        }
        try (Transaction root = Transaction.open(null)) {
            a.insert(0, dirt, 10, root);
            energyA.insert(100, root);
            root.commit();
        }
        expect(List.of("10", "0", "0", "0", "0", "100"), contents(b, energyB), "初めの確定");
        List<String> before = contents(a, energyA);
        try (Transaction root = Transaction.open(null)) {
            a.insert(0, dirt, 1, root);
            energyB.extract(30, root);
            List<String> outer = contents(a, energyA);
            try (Transaction inner = Transaction.open(root)) {
                b.extract(0, dirt, 5, inner);
                energyA.insert(7, inner);
                b.insert(1, dirt, 7, inner);
            }
            expect(outer, contents(a, energyA), "内側の取り消し");
            try (Transaction inner = Transaction.open(root)) {
                energyA.insert(9, inner);
                b.insert(1, dirt, 3, inner);
                a.extract(0, dirt, 2, inner);
                inner.commit();
            }
        }
        expect(before, contents(b, energyB), "外側の取り消し");
        // 先に変えたのがエネルギーでも、アイテムも元に戻る
        try (Transaction root = Transaction.open(null)) {
            energyA.extract(50, root);
            a.insert(2, dirt, 4, root);
            // アイテムを一緒に動かすと、エネルギーの口が記録を取り忘れていても分からない
            List<String> outer = contents(b, energyB);
            try (Transaction inner = Transaction.open(root)) {
                energyB.insert(5, inner);
            }
            expect(outer, contents(a, energyA), "エネルギーを入れただけの内側の取り消し");
            try (Transaction inner = Transaction.open(root)) {
                energyA.extract(5, inner);
            }
            expect(outer, contents(b, energyB), "エネルギーを出しただけの内側の取り消し");
        }
        expect(before, contents(b, energyB), "エネルギーから始めた取り消し");
        try (Transaction root = Transaction.open(null)) {
            a.insert(0, dirt, 1, root);
            try (Transaction inner = Transaction.open(root)) {
                b.insert(1, dirt, 3, inner);
                energyB.insert(5, inner);
                inner.commit();
            }
            root.commit();
        }
        expect(List.of("11", "3", "0", "0", "0", "105"), contents(a, energyA), "確定");
        checkFluids(level, pos, first, second);
    }

    private static void checkFluids(ServerLevel level, BlockPos pos, Direction first, Direction second) {
        ResourceHandler<ItemResource> items = level.getCapability(Capabilities.Item.BLOCK, pos, first);
        ResourceHandler<FluidResource> a = level.getCapability(Capabilities.Fluid.BLOCK, pos, first);
        ResourceHandler<FluidResource> b = level.getCapability(Capabilities.Fluid.BLOCK, pos, second);
        FluidResource water = FluidResource.of(Fluids.WATER);
        FluidResource lava = FluidResource.of(Fluids.LAVA);
        ItemResource dirt = ItemResource.of(Items.DIRT);
        try (Transaction root = Transaction.open(null)) {
            a.insert(0, water, 100, root);
            root.commit();
        }
        expect(List.of("minecraft:water", "100", "11"), fluids(b, items), "液体の確定");
        try (Transaction root = Transaction.open(null)) {
            // 別の液体に入れ替わっても、種類ごと戻る
            a.extract(0, water, 100, root);
            b.insert(0, lava, 30, root);
            items.extract(0, dirt, 1, root);
            List<String> outer = fluids(a, items);
            try (Transaction inner = Transaction.open(root)) {
                b.extract(0, lava, 30, inner);
                a.insert(0, water, 7, inner);
            }
            expect(outer, fluids(b, items), "液体の内側の取り消し");
            try (Transaction inner = Transaction.open(root)) {
                a.insert(0, lava, 5, inner);
                inner.commit();
            }
            expect(List.of("minecraft:lava", "35", "10"), fluids(b, items), "液体の内側の確定");
        }
        expect(List.of("minecraft:water", "100", "11"), fluids(a, items), "液体の外側の取り消し");
        try (Transaction root = Transaction.open(null)) {
            a.insert(0, water, 1, root);
            try (Transaction inner = Transaction.open(root)) {
                b.extract(0, water, 51, inner);
                inner.commit();
            }
            root.commit();
        }
        expect(List.of("minecraft:water", "50", "11"), fluids(b, items), "液体の入れ子の確定");
    }

    private static List<String> fluids(ResourceHandler<FluidResource> fluids, ResourceHandler<ItemResource> items) {
        return List.of(BuiltInRegistries.FLUID.getKey(fluids.getResource(0).getFluid()).toString(), String.valueOf(fluids.getAmountAsLong(0)),
                String.valueOf(items.getAmountAsInt(0)));
    }

    private static List<String> contents(ResourceHandler<ItemResource> handler, EnergyHandler energy) {
        List<String> contents = new ArrayList<>();
        for (int slot = 0; slot < handler.size(); slot++) {
            contents.add(String.valueOf(handler.getAmountAsInt(slot)));
        }
        contents.add(String.valueOf(energy.getAmountAsLong()));
        return contents;
    }

    private static void expect(List<String> expected, List<String> actual, String what) {
        if (!expected.equals(actual)) {
            throw new IllegalStateException(what + "のあとの中身が違います: " + expected + " のはずが " + actual);
        }
    }
}
