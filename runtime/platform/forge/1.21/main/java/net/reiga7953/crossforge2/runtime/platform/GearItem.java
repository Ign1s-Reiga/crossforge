package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.spi.GearCore;

/** 性能がデータで決まる道具と武器。この版の Forge には、耐久の減り方を決める口が無い。ほかの MOD が残りより多く減らして消したら、すぐに戻す。 */
final class GearItem extends ComponentGear {
    static {
        MinecraftForge.EVENT_BUS.addListener(GearItem::restore);
    }

    GearItem(Properties properties, ItemDef def, GearCore core) {
        super(properties, def, core);
    }

    /** 渡されるのは、いま個数を 0 にしたスタックそのもの。プレイヤーが装備しているものを減らしたときだけ呼ばれる。 */
    private static void restore(PlayerDestroyItemEvent event) {
        ItemStack stack = event.getOriginal();
        if (stack == ItemStack.EMPTY || !stack.isEmpty()) {
            return;
        }
        // 空のままだと、何のアイテムだったかを答えない
        stack.setCount(1);
        GearCore core = GearTool.core(stack);
        if (core == null) {
            stack.setCount(0);
            return;
        }
        PlatformStack restored = new PlatformStack(stack);
        restored.setRawDamage(core.state(restored).clamp(restored.rawDamage()));
    }
}
