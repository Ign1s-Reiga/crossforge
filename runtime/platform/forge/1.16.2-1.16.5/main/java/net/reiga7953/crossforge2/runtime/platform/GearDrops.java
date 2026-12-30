package net.reiga7953.crossforge2.runtime.platform;

import com.google.gson.JsonObject;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.List;

/** 道具で掘ったブロックが落とす物を変える、Global Loot Modifier。 */
final class GearDrops implements IGlobalLootModifier {
    /** 使う定義が無ければ、何も登録しない。 */
    static void listen(IEventBus modBus, PlatformGears gears) {
        modBus.addGenericListener(GlobalLootModifierSerializer.class, (RegistryEvent.Register<GlobalLootModifierSerializer<?>> event) -> {
            if (gears.changesDrops()) {
                Registration.register(event.getRegistry(), PlatformGears.DROPS, new Serializer());
            }
        });
    }

    /** 変えるのは、ブロックの戦利品だけ。道具は、耐久が減る前の写し。 */
    @Override
    public List<ItemStack> apply(List<ItemStack> loot, LootContext context) {
        BlockState block = context.getParamOrNull(LootParameters.BLOCK_STATE);
        ItemStack tool = context.getParamOrNull(LootParameters.TOOL);
        Vector3d origin = context.getParamOrNull(LootParameters.ORIGIN);
        GearCore core = tool == null ? null : GearItem.core(tool);
        if (block == null || origin == null || core == null || !core.changesDrops()) {
            return loot;
        }
        BlockPosition position = NativeValues.position(new BlockPos(origin));
        CrossBlockState state = BlockStates.of(block);
        loot.removeIf(ItemStack::isEmpty);
        loot.replaceAll(drop -> ((PlatformStack) core.drop(new PlatformStack(tool), new PlatformWorld(context.getLevel()), position, state, new PlatformStack(drop))).stack());
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    static final class Serializer extends GlobalLootModifierSerializer<GearDrops> {
        @Override
        public GearDrops read(ResourceLocation location, JsonObject json, ILootCondition[] conditions) {
            return new GearDrops();
        }

        @Override
        public JsonObject write(GearDrops instance) {
            return new JsonObject();
        }
    }
}
