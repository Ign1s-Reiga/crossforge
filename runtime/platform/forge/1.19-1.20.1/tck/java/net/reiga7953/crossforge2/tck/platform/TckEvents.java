package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

import java.util.function.Consumer;

/** {@link PlatformTck} が使うイベントのうち、Forge の版で名前が変わるもの。 */
final class TckEvents {
    private TckEvents() {
    }

    static void registerItem(IEventBus modBus, ResourceLocation name) {
        modBus.addListener((RegisterEvent event) ->
                event.register(ForgeRegistries.Keys.ITEMS, name, () -> new Item(new Item.Properties())));
    }

    static void onSound(Consumer<String> listener) {
        MinecraftForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> {
            if (event.getSound() != null) {
                listener.accept(TckVersion.name(event.getSound()));
            }
        });
    }

    static void onJoin(Consumer<Entity> listener) {
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> listener.accept(event.getEntity()));
    }

    static void onStarted(Consumer<MinecraftServer> listener) {
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> listener.accept(event.getServer()));
    }
}
