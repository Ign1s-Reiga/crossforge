package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.common.loot.IGlobalLootModifier;

/** チェストの戦利品に足す、Global Loot Modifier。 */
final class ChestLoot implements IGlobalLootModifier {
    static final MapCodec<ChestLoot> CODEC = MapCodec.unit(ChestLoot::new);

    @Override
    public ObjectArrayList<ItemStack> apply(LootTable table, ObjectArrayList<ItemStack> loot, LootContext context) {
        LootSupport.LOOT.add(loot, context);
        return loot;
    }

    @Override
    public MapCodec<ChestLoot> codec() {
        return CODEC;
    }
}
