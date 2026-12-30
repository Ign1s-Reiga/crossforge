package net.reiga7953.crossforge2.runtime.platform;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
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
        public ChestLoot read(ResourceLocation location, JsonObject json, LootItemCondition[] conditions) {
            return new ChestLoot();
        }

        @Override
        public JsonObject write(ChestLoot instance) {
            return new JsonObject();
        }
    }
}
