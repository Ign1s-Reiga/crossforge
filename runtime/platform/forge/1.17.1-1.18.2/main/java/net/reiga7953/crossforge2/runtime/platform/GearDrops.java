package net.reiga7953.crossforge2.runtime.platform;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.IGlobalLootModifier;

import java.util.List;

/** 道具で掘ったブロックが落とす物を変える、Global Loot Modifier。 */
final class GearDrops implements IGlobalLootModifier {
    @Override
    public List<ItemStack> apply(List<ItemStack> loot, LootContext context) {
        GearTool.changeDrops(loot, context.getLevel(), context.getParamOrNull(LootContextParams.BLOCK_STATE), context.getParamOrNull(LootContextParams.TOOL),
                context.getParamOrNull(LootContextParams.ORIGIN));
        return loot;
    }

    static final class Serializer extends GlobalLootModifierSerializer<GearDrops> {
        @Override
        public GearDrops read(ResourceLocation location, JsonObject json, LootItemCondition[] conditions) {
            return new GearDrops();
        }

        @Override
        public JsonObject write(GearDrops instance) {
            return new JsonObject();
        }
    }
}
