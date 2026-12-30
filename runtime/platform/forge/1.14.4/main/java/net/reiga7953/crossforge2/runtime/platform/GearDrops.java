package net.reiga7953.crossforge2.runtime.platform;

import com.google.gson.JsonObject;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootParameters;
import net.minecraft.world.storage.loot.conditions.ILootCondition;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.GearCore;

import java.util.List;

/** 道具で掘ったブロックが落とす物を変える、Global Loot Modifier。 */
final class GearDrops implements IGlobalLootModifier {
    /** 最後に掘り始めたときの道具の写し。この版だけ、戦利品の表に渡る道具が、耐久の減ったあとの写しなので、最後の 1 回のために覚えておく。サーバーのスレッドだけが使う。 */
    private static ItemStack lastTool = ItemStack.EMPTY;
    private static BlockPos lastPos;
    private static IWorld lastWorld;
    private static long lastTime;

    /** 使う定義が無ければ、何も登録しない。 */
    static void listen(IEventBus modBus, PlatformGears gears) {
        modBus.addGenericListener(GlobalLootModifierSerializer.class, (RegistryEvent.Register<GlobalLootModifierSerializer<?>> event) -> {
            if (gears.changesDrops()) {
                Registration.register(event.getRegistry(), PlatformGears.DROPS, new Serializer());
                MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, GearDrops::onBreak);
            }
        });
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        lastTool = event.getPlayer().getHeldItemMainhand().copy();
        lastPos = event.getPos().toImmutable();
        lastWorld = event.getWorld();
        lastTime = event.getPlayer().world.getGameTime();
    }

    /** 変えるのは、ブロックの戦利品だけ。 */
    @Override
    public List<ItemStack> apply(List<ItemStack> loot, LootContext context) {
        BlockState block = context.get(LootParameters.BLOCK_STATE);
        ItemStack given = context.get(LootParameters.TOOL);
        BlockPos origin = context.get(LootParameters.POSITION);
        GearCore core = given == null ? null : GearItem.core(given);
        if (block == null || origin == null || core == null || !core.changesDrops()) {
            return loot;
        }
        ItemStack tool = lastWorld == context.getWorld() && lastTime == context.getWorld().getGameTime() && origin.equals(lastPos)
                && lastTool.getItem() == given.getItem() ? lastTool : given;
        BlockPosition position = NativeValues.position(origin);
        CrossBlockState state = BlockStates.of(block);
        loot.removeIf(ItemStack::isEmpty);
        loot.replaceAll(drop -> ((PlatformStack) core.drop(new PlatformStack(tool), new PlatformWorld(context.getWorld()), position, state, new PlatformStack(drop))).stack());
        loot.removeIf(ItemStack::isEmpty);
        return loot;
    }

    static final class Serializer extends GlobalLootModifierSerializer<GearDrops> {
        @Override
        public GearDrops read(ResourceLocation location, JsonObject json, ILootCondition[] conditions) {
            return new GearDrops();
        }
    }
}
