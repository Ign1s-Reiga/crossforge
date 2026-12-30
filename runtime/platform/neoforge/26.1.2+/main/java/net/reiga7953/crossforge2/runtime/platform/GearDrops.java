package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

/** 道具で掘ったブロックが落とす物を変える、Global Loot Modifier。 */
final class GearDrops implements IGlobalLootModifier {
    /** 26.1.2 から、Global Loot Modifier の一覧のファイルは無い。書くと、壊れた定義として読まれる。 */
    static final String LIST = null;
    static final MapCodec<GearDrops> CODEC = MapCodec.unit(GearDrops::new);

    @Override
    public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> loot, LootContext context) {
        DropContext.changeDrops(loot, context);
        return loot;
    }

    @Override
    public MapCodec<GearDrops> codec() {
        return CODEC;
    }

    @Override
    public int priority() {
        return DEFAULT_PRIORITY;
    }
}
