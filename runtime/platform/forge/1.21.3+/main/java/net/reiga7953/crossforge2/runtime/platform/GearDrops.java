package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.common.loot.IGlobalLootModifier;

/** 道具で掘ったブロックが落とす物を変える、Global Loot Modifier。 */
final class GearDrops implements IGlobalLootModifier {
    /** Global Loot Modifier の一覧のファイルを置く名前空間。 */
    static final String LIST = "forge";
    static final MapCodec<GearDrops> CODEC = MapCodec.unit(GearDrops::new);

    @Override
    public ObjectArrayList<ItemStack> apply(LootTable table, ObjectArrayList<ItemStack> loot, LootContext context) {
        DropContext.changeDrops(loot, context);
        return loot;
    }

    @Override
    public MapCodec<GearDrops> codec() {
        return CODEC;
    }
}
