package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
class CrossForgeItem extends WornItem {
    CrossForgeItem(Properties properties, ItemDef def) {
        super(def.durability() > 0 ? properties.durability(def.durability()) : properties.stacksTo(def.maxStackSize()), def);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (def.useHandler() == null) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        return new InteractionResultHolder<>(NativeValues.result(CrossForgeRuntime.get().useItem(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(stack), NativeValues.hand(hand), new PlatformWorld(level))), stack);
    }

    /** クリエイティブモードでは、渡されるスタックは写しで、書いたデータが捨てられる。手に持っている実物を使う。 */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return NativeValues.result(CrossForgeRuntime.get().useItemOnLiving(new PlatformPlayer(player), PlatformEntities.host(target),
                new PlatformStack(player.getItemInHand(hand)), NativeValues.hand(hand), new PlatformWorld(Levels.of(player))));
    }
}
