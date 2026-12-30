package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 登録された道具と武器。使う定義が登録されたときにだけ、イベントを聞く。 */
final class PlatformGears implements GearBackend {
    final Map<Id, GearCore> cores = new HashMap<>();

    @Override
    public void registerGear(Id id, GearCore core) {
        cores.put(id, core);
    }

    @Override
    public int rawDamage(CrossItemStack stack) {
        return ((PlatformStack) stack).stack().getItemDamage();
    }

    @Override
    public void setRawDamage(CrossItemStack stack, int damage) {
        ((PlatformStack) stack).stack().setItemDamage(damage);
    }

    /** 登録が締め切られたあとに呼ぶ。 */
    void listen() {
        if (!cores.isEmpty()) {
            MinecraftForge.EVENT_BUS.register(new Anvils());
        }
        if (cores.values().stream().anyMatch(GearCore::changesDrops)) {
            MinecraftForge.EVENT_BUS.register(new Drops());
        }
    }

    /** イベントを受けるクラスは、public でなければならない。 */
    public static final class Anvils {
        /** 名前だけは変えられる。 */
        @SubscribeEvent
        public void onAnvil(AnvilUpdateEvent event) {
            if (GearItem.core(event.getLeft()) != null && !event.getRight().isEmpty()) {
                event.setCanceled(true);
            }
        }
    }

    public static final class Drops {
        /** 爆発と、水で流れたものでは、掘った人がいない。 */
        @SubscribeEvent
        public void onDrops(BlockEvent.HarvestDropsEvent event) {
            if (event.getHarvester() == null) {
                return;
            }
            GearItem.Mined mined = GearItem.mined(event.getHarvester(), event.getWorld(), event.getPos(), event.getState());
            GearCore core = GearItem.core(mined.tool);
            if (core == null || !core.changesDrops()) {
                return;
            }
            List<ItemStack> drops = event.getDrops();
            drops.removeIf(ItemStack::isEmpty);
            drops.replaceAll(drop -> ((PlatformStack) core.drop(new PlatformStack(mined.tool), new PlatformWorld(event.getWorld()), NativeValues.position(event.getPos()),
                    mined.state, new PlatformStack(drop))).stack());
            drops.removeIf(ItemStack::isEmpty);
        }
    }
}
