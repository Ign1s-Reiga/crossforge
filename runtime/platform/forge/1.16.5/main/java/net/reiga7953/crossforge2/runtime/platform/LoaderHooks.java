package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.loot.LootTable;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.Collection;

/** 1.16.5 の Forge で変わったところ。 */
final class LoaderHooks {
    private LoaderHooks() {
    }

    /** かまどの燃料として燃える時間。 */
    static int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, IRecipeType.SMELTING);
    }

    /** 戦利品を変える MOD に渡る、テーブルの名前。 */
    static void name(LootTable table, ResourceLocation id) {
        table.setLootTableId(id);
    }

    /** 生き物の能力値を、種類の登録のあとに登録する。 */
    static void attributes(IEventBus modBus, Collection<MobKind> kinds) {
        modBus.addListener((EntityAttributeCreationEvent event) -> kinds.forEach(kind -> event.put(kind.type, CrossForgeMob.attributes(kind.factory))));
    }
}
