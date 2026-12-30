package net.reiga7953.crossforge2.runtime.platform;

import com.google.gson.JsonObject;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.IGlobalLootModifier;

import java.util.List;

/** チェストの戦利品に足す、Global Loot Modifier。 */
final class ChestLoot implements IGlobalLootModifier {
    @Override
    public List<ItemStack> apply(List<ItemStack> loot, LootContext context) {
        LootSupport.LOOT.add(loot, context);
        return loot;
    }

    static final class Serializer extends GlobalLootModifierSerializer<ChestLoot> {
        @Override
        public ChestLoot read(ResourceLocation location, JsonObject json, ILootCondition[] conditions) {
            return new ChestLoot();
        }

        @Override
        public JsonObject write(ChestLoot instance) {
            return new JsonObject();
        }
    }
}
