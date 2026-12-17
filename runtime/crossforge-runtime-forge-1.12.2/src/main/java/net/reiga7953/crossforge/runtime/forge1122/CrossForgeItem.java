package net.reiga7953.crossforge.runtime.forge1122;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.reiga7953.crossforge.api.event.UseResult;
import net.reiga7953.crossforge.api.registry.ItemDef;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
final class CrossForgeItem extends Item {
    private final ItemDef def;

    CrossForgeItem(ItemDef def) {
        this.def = def;
        setMaxStackSize(def.maxStackSize());
        setMaxDamage(def.durability());
        setCreativeTab(NativeValues.tab(def.creativeTab()));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (def.useHandler() == null) {
            return super.onItemRightClick(world, player, hand);
        }
        ItemStack stack = player.getHeldItem(hand);
        UseResult result = CrossForgeRuntime.get().useItem(def.useHandler(),
                new ForgePlayer(player), new ForgeStack(stack), NativeValues.hand(hand), new ForgeWorld(world));
        return new ActionResult<>(nativeResult(result), stack);
    }

    /** CONSUME に当たる値が無いため SUCCESS にする。腕を振るかどうかの差が残る（Capability Matrix の item.use.consume）。 */
    private static EnumActionResult nativeResult(UseResult result) {
        switch (result) {
            case SUCCESS:
            case CONSUME:
                return EnumActionResult.SUCCESS;
            case FAIL:
                return EnumActionResult.FAIL;
            default:
                return EnumActionResult.PASS;
        }
    }
}
