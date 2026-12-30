package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Side;

/** 道具と武器、アイテムの色を、ゲームにつなぐ。使う定義が無ければ、何も登録せず、イベントも聞かない。 */
final class GearSupport extends GearItems {
    private GearSupport() {
    }

    static void listen(IEventBus modBus) {
        modBus.addListener(GearSupport::onRegister);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(modBus);
        }
    }

    /** 登録は、全 MOD の構築が終わったあとに来る。 */
    private static void onRegister(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> {
            if (GEARS.changesDrops()) {
                helper.register(Locations.of(PlatformGears.DROPS), GearDrops.CODEC);
            }
            if (!GEARS.cores.isEmpty()) {
                NeoForge.EVENT_BUS.addListener(GearSupport::onAnvil);
            }
        });
    }

    /** 名前だけは変えられる。 */
    private static void onAnvil(AnvilUpdateEvent event) {
        if (GearTool.core(event.getLeft()) != null && !event.getRight().isEmpty()) {
            event.setCanceled(true);
        }
    }

    /** 専用サーバーでは読み込まれない。 */
    private static final class Client {
        static void listen(IEventBus modBus) {
            modBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(ItemColors::of, COLORED.toArray(Item[]::new)));
        }
    }
}
