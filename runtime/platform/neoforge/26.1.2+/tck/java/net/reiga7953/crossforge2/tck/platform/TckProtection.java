package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** 土地を守る MOD の代わり。 */
final class TckProtection {
    /** 守っていなければ null。 */
    static BlockPos place;

    static {
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent event) -> {
            if (event.getPos().equals(place)) {
                event.setCanceled(true);
            }
        });
    }

    private TckProtection() {
    }
}
