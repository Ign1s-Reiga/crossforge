package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.event.Hand;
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
        super(properties);
        this.def = def;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (def.useHandler() == null) {
            return super.use(level, player, hand);
        }
        return switch (def.useHandler().use(new SimpleItemUseContext(
                new NeoForgePlayer(player), new NeoForgeStack(player.getItemInHand(hand)),
                hand == InteractionHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND, new NeoForgeWorld(level)))) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case PASS -> InteractionResult.PASS;
            case FAIL -> InteractionResult.FAIL;
        };
    }
}
