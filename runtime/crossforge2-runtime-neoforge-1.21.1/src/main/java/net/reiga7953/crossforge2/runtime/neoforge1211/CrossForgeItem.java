package net.reiga7953.crossforge2.runtime.neoforge1211;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
final class CrossForgeItem extends Item {
    private final ItemDef def;

    CrossForgeItem(Properties properties, ItemDef def) {
        super(def.durability() > 0 ? properties.durability(def.durability()) : properties.stacksTo(def.maxStackSize()));
        this.def = def;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (def.useHandler() == null) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        return new InteractionResultHolder<>(NativeValues.result(CrossForgeRuntime.get().useItem(def.useHandler(),
                new NeoForgePlayer(player), new NeoForgeStack(stack), NativeValues.hand(hand), new NeoForgeWorld(level))), stack);
    }
}
