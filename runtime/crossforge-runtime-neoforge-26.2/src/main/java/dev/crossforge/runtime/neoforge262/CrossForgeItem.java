package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.runtime.SimpleItemUseContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
final class CrossForgeItem extends Item {
    private final ItemDef def;

    CrossForgeItem(Properties properties, ItemDef def) {
        super(def.durability() > 0 ? properties.durability(def.durability()) : properties.stacksTo(def.maxStackSize()));
        this.def = def;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (def.useHandler() == null) {
            return super.use(level, player, hand);
        }
        return NativeValues.result(def.useHandler().use(new SimpleItemUseContext(
                new NeoForgePlayer(player), new NeoForgeStack(player.getItemInHand(hand)), NativeValues.hand(hand), new NeoForgeWorld(level))));
    }
}
