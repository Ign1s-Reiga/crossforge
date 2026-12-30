package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.GearCore;

/**
 * 道具で掘ったブロックが落とす物を変える。この版の Forge には、落とす物のイベントも Global Loot Modifier も無いので、
 * 掘った場所に、同じ tick に出たアイテムの中身を差し替える。
 */
final class GearDrops {
    /** 最後に掘り始めたもの。サーバーのスレッドだけが使う。 */
    private static GearDrops last;

    /** 耐久が減る前の写し。 */
    private final ItemStack tool;
    private final World level;
    private final BlockPos pos;
    private final BlockState state;
    private final long time;

    private GearDrops(ItemStack tool, World level, BlockPos pos, BlockState state) {
        this.tool = tool;
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.time = level.getGameTime();
    }

    /** 使う定義が無ければ、イベントを聞かない。 */
    static void listen(IEventBus modBus, PlatformGears gears) {
        modBus.addGenericListener(Item.class, (RegistryEvent.Register<Item> event) -> {
            if (gears.changesDrops()) {
                MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, GearDrops::onBreak);
                MinecraftForge.EVENT_BUS.addListener(GearDrops::onSpawn);
            }
        });
    }

    /** ブロックが消える前に来る。中身がこぼれるブロックは、落とす物と見分けられないので、対象にしない。 */
    private static void onBreak(BlockEvent.BreakEvent event) {
        ItemStack tool = event.getPlayer().getHeldItemMainhand();
        GearCore core = GearItem.core(tool);
        last = core == null || !core.changesDrops() || event.getPlayer().isCreative() || event.getState().hasTileEntity() ? null
                : new GearDrops(tool.copy(), event.getPlayer().world, event.getPos().toImmutable(), event.getState());
    }

    private static void onSpawn(EntityJoinWorldEvent event) {
        if (last == null || last.level != event.getWorld() || !(event.getEntity() instanceof ItemEntity)
                || !last.pos.equals(event.getEntity().getPosition()) || last.time != last.level.getGameTime()) {
            return;
        }
        ItemEntity entity = (ItemEntity) event.getEntity();
        CrossItemStack changed = GearItem.core(last.tool).drop(new PlatformStack(last.tool), new PlatformWorld(last.level), NativeValues.position(last.pos),
                BlockStates.of(last.state), new PlatformStack(entity.getItem()));
        if (changed.isEmpty()) {
            event.setCanceled(true);
        } else {
            entity.setItem(((PlatformStack) changed).stack());
        }
    }
}
