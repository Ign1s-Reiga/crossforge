package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 道具と武器、アイテムの色を、ゲームにつなぐ。 */
final class GearSupport {
    private static final PlatformGears GEARS = new PlatformGears("forge");
    private static final List<Item> COLORED = new ArrayList<>();

    private GearSupport() {
    }

    static Optional<GearBackend> backend() {
        return Optional.of(GEARS);
    }

    static Item item(Item.Properties properties, Id id, ItemDef def) {
        GearCore core = GEARS.cores.get(id);
        Item item = core == null ? new CrossForgeItem(properties, def) : new GearItem(properties, def, core);
        if (def.colors() != null) {
            COLORED.add(item);
        }
        return item;
    }

    static void listen(IEventBus modBus) {
        modBus.addListener(GearSupport::onRegister);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            Client.listen(modBus);
        }
    }

    /** 登録は、全 MOD の構築が終わったあとに来る。使う定義が無ければ、何も登録せず、イベントも聞かない。 */
    private static void onRegister(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> {
            if (GEARS.changesDrops()) {
                helper.register(Locations.of(PlatformGears.DROPS), GearDrops.CODEC);
            }
            if (!GEARS.cores.isEmpty()) {
                MinecraftForge.EVENT_BUS.addListener(GearSupport::onAnvil);
                MinecraftForge.EVENT_BUS.addListener(GearGrindstone::onOpen);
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
