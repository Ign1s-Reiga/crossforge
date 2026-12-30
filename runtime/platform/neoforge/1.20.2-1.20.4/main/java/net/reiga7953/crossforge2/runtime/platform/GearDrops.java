package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

/** 道具で掘ったブロックが落とす物を変える、Global Loot Modifier。 */
final class GearDrops implements IGlobalLootModifier {
    static final Codec<GearDrops> CODEC = Codec.unit(GearDrops::new);

    @Override
    public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> loot, LootContext context) {
        GearTool.changeDrops(loot, context.getLevel(), context.getParamOrNull(LootContextParams.BLOCK_STATE), context.getParamOrNull(LootContextParams.TOOL),
                context.getParamOrNull(LootContextParams.ORIGIN));
        return loot;
    }

    @Override
    public Codec<GearDrops> codec() {
        return CODEC;
    }
}
