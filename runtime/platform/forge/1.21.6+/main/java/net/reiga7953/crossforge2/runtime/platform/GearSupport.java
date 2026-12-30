package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.GrindstoneEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** 道具と武器、アイテムの色を、ゲームにつなぐ。使う定義が無ければ、何も登録せず、イベントも聞かない。 */
final class GearSupport extends GearItems {
    private GearSupport() {
    }

    static void listen(BusGroup modBus) {
        RegisterEvent.getBus(modBus).addListener(GearSupport::onRegister);
    }

    /** 登録は、全 MOD の構築が終わったあとに来る。 */
    private static void onRegister(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> {
            if (GEARS.changesDrops()) {
                helper.register(Locations.of(PlatformGears.DROPS), GearDrops.CODEC);
            }
            if (!GEARS.cores.isEmpty()) {
                AnvilUpdateEvent.BUS.addListener(GearSupport::refusesAnvil);
                GrindstoneEvent.OnPlaceItem.BUS.addListener(GearSupport::refusesGrindstone);
            }
        });
    }

    /** 名前だけは変えられる。 @return 取り消すなら true */
    private static boolean refusesAnvil(AnvilUpdateEvent event) {
        return GearTool.core(event.getLeft()) != null && !event.getRight().isEmpty();
    }

    /** この版の Forge には、アイテムごとに止める設定が無い。作業台は {@link RepairRecipe} が止める。 @return 取り消すなら true */
    private static boolean refusesGrindstone(GrindstoneEvent.OnPlaceItem event) {
        return GearTool.core(event.getTopItem()) != null || GearTool.core(event.getBottomItem()) != null;
    }
}
