package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.level.BlockEvent;

/** 土地を守る MOD の代わり。 */
final class TckProtection {
    /** 守っていなければ null。 */
    static BlockPos place;

    static {
        // 取り消し（true を返す）では、ブロックは守られない
        BlockEvent.BreakEvent.BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (event.getPos().equals(place)) {
                event.setResult(Result.DENY);
            }
        });
    }

    private TckProtection() {
    }
}
