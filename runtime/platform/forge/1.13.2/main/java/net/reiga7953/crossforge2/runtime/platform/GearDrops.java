package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.List;

/** 道具で掘ったブロックが落とす物を変える。落とす物のイベントは道具を教えず、耐久はもう減っているので、壊す前のイベントで道具を写しておく。 */
final class GearDrops {
    /** 最後に掘り始めたもの。サーバーのスレッドだけが使う。 */
    private static GearDrops last;

    /** 耐久が減る前の写し。 */
    private final ItemStack tool;
    private final EntityPlayer player;
    private final BlockPos pos;
    private final long time;

    private GearDrops(ItemStack tool, EntityPlayer player, BlockPos pos) {
        this.tool = tool;
        this.player = player;
        this.pos = pos;
        this.time = player.world.getGameTime();
    }

    /** 使う定義が無ければ、イベントを聞かない。 */
    static void listen(IEventBus modBus, PlatformGears gears) {
        modBus.addGenericListener(Item.class, (RegistryEvent.Register<Item> event) -> {
            if (gears.changesDrops()) {
                MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, GearDrops::onBreak);
                MinecraftForge.EVENT_BUS.addListener(GearDrops::onDrops);
            }
        });
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        last = new GearDrops(event.getPlayer().getHeldItemMainhand().copy(), event.getPlayer(), event.getPos().toImmutable());
    }

    /** 爆発と、水で流れたものでは、掘った人がいない。壊す前のイベントを起こさない採掘機なら、いま持っている道具を見る。 */
    private static void onDrops(BlockEvent.HarvestDropsEvent event) {
        EntityPlayer player = event.getHarvester();
        if (player == null) {
            return;
        }
        ItemStack tool = last != null && last.player == player && last.pos.equals(event.getPos()) && last.time == player.world.getGameTime()
                ? last.tool : player.getHeldItemMainhand();
        GearCore core = GearItem.core(tool);
        if (core == null || !core.changesDrops()) {
            return;
        }
        List<ItemStack> drops = event.getDrops();
        drops.removeIf(ItemStack::isEmpty);
        drops.replaceAll(drop -> ((PlatformStack) core.drop(new PlatformStack(tool), new PlatformWorld(player.world), NativeValues.position(event.getPos()),
                BlockStates.of(event.getState()), new PlatformStack(drop))).stack());
        drops.removeIf(ItemStack::isEmpty);
    }
}
