package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

/** チェストの戦利品に足す、Global Loot Modifier。 */
final class ChestLoot implements IGlobalLootModifier {
    static final Codec<ChestLoot> CODEC = Codec.unit(ChestLoot::new);

    @Override
    public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> loot, LootContext context) {
        LootSupport.LOOT.add(loot, context);
        return loot;
    }

    @Override
    public Codec<ChestLoot> codec() {
        return CODEC;
    }
}
