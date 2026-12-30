package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.function.Consumer;

/** {@link PlatformTck} が聞くイベントのうち、NeoForge の版で変わるもの。 */
final class TckEvents {
    private TckEvents() {
    }

    /** ドロップのイベントが無いので、ワールドに出たアイテムを拾う。手順は、壊す直前に空にし、直後に読む。 */
    static void onDrop(Consumer<ItemStack> listener) {
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, event -> {
            if (event.getEntity() instanceof ItemEntity item) {
                listener.accept(item.getItem());
            }
        });
    }

    static void onServerTick(Consumer<MinecraftServer> listener) {
        NeoForge.EVENT_BUS.addListener(TickEvent.ServerTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END) {
                listener.accept(event.getServer());
            }
        });
    }
}
