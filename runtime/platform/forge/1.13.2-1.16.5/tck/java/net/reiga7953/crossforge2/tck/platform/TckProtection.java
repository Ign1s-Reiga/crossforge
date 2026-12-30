package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

/** 土地を守る MOD の代わり。 */
final class TckProtection {
    /** 守っていなければ null。 */
    static BlockPos place;

    static {
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (event.getPos().equals(place)) {
                event.setCanceled(true);
            }
        });
    }

    private TckProtection() {
    }
}
