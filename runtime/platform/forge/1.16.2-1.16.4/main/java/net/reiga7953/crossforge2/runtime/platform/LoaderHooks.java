package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.GlobalEntityTypeAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.Collection;

/** 1.16.5 の Forge で変わったところ。 */
final class LoaderHooks {
    private LoaderHooks() {
    }

    /** かまどの燃料として燃える時間。 */
    static int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack);
    }

    /** この版のテーブルは、名前を持たない。 */
    static void name(LootTable table, ResourceLocation id) {
    }

    /** 生き物の能力値を、種類の登録のあとに登録する。 */
    static void attributes(IEventBus modBus, Collection<MobKind> kinds) {
        modBus.addGenericListener(EntityType.class, EventPriority.LOW, (RegistryEvent.Register<EntityType<?>> event) ->
                kinds.forEach(kind -> GlobalEntityTypeAttributes.put(kind.type, CrossForgeMob.attributes(kind.factory))));
    }
}
