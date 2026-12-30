package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/** 戦利品の表の文脈を読み、{@link GearTool#changeDrops} に渡す。読むメソッドの名前が、1.21.2 と 26.3 で変わった。 */
final class DropContext {
    private DropContext() {
    }

    static void changeDrops(List<ItemStack> loot, LootContext context) {
        GearTool.changeDrops(loot, context.getLevel(), context.getOptionalParameter(LootContextParams.BLOCK_STATE), context.getOptionalParameter(LootContextParams.TOOL),
                context.getOptionalParameter(LootContextParams.ORIGIN));
    }
}
