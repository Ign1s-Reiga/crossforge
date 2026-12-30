package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.function.Consumer;

/** {@link PlatformTck} が聞くイベントのうち、NeoForge の版で変わるもの。 */
final class TckEvents {
    private TckEvents() {
    }

    static void onDrop(Consumer<ItemStack> listener) {
        NeoForge.EVENT_BUS.addListener(BlockDropsEvent.class, event -> event.getDrops().forEach(drop -> listener.accept(drop.getItem())));
    }

    static void onServerTick(Consumer<MinecraftServer> listener) {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> listener.accept(event.getServer()));
    }
}
