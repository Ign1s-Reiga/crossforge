package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fmlserverevents.FMLServerStartedEvent;

import java.util.function.Consumer;

/** {@link PlatformTck} が使うイベントのうち、Forge の版で名前が変わるもの。 */
final class TckEvents {
    private TckEvents() {
    }

    static void registerItem(IEventBus modBus, ResourceLocation name) {
        modBus.addGenericListener(Item.class, (RegistryEvent.Register<Item> event) ->
                event.getRegistry().register(new Item(new Item.Properties()).setRegistryName(name)));
    }

    static void onSound(Consumer<String> listener) {
        MinecraftForge.EVENT_BUS.addListener((PlaySoundAtEntityEvent event) -> {
            if (event.getSound() != null) {
                listener.accept(TckVersion.name(event.getSound()));
            }
        });
    }

    static void onJoin(Consumer<Entity> listener) {
        MinecraftForge.EVENT_BUS.addListener((EntityJoinWorldEvent event) -> listener.accept(event.getEntity()));
    }

    static void onStarted(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((FMLServerStartedEvent event) -> listener.accept(event.getServer()));
    }
}
