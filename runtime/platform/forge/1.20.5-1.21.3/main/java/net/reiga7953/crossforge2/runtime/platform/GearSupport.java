package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.GrindstoneEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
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
        event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> {
            if (GEARS.changesDrops()) {
                helper.register(Locations.of(PlatformGears.DROPS), GearDrops.CODEC);
            }
            if (!GEARS.cores.isEmpty()) {
                MinecraftForge.EVENT_BUS.addListener(GearSupport::onAnvil);
                MinecraftForge.EVENT_BUS.addListener(GearSupport::onGrindstone);
            }
        });
    }

    /** 名前だけは変えられる。 */
    private static void onAnvil(AnvilUpdateEvent event) {
        if (GearTool.core(event.getLeft()) != null && !event.getRight().isEmpty()) {
            event.setCanceled(true);
        }
    }

    /** この版の Forge には、アイテムごとに止める設定が無い。作業台は {@link RepairRecipe} が止める。 */
    private static void onGrindstone(GrindstoneEvent.OnPlaceItem event) {
        if (GearTool.core(event.getTopItem()) != null || GearTool.core(event.getBottomItem()) != null) {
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
