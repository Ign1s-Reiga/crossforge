package dev.crossforge.runtime.forge1122;

import dev.crossforge.api.event.Hand;
import dev.crossforge.api.event.UseResult;
import dev.crossforge.api.registry.CreativeTab;
import dev.crossforge.api.registry.ItemDef;
import dev.crossforge.runtime.SimpleItemUseContext;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
final class CrossForgeItem extends Item {
    private final ItemDef def;

    CrossForgeItem(ItemDef def) {
        this.def = def;
        setMaxStackSize(def.maxStackSize());
        setMaxDamage(def.durability());
        setCreativeTab(tab(def.creativeTab()));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (def.useHandler() == null) {
            return super.onItemRightClick(world, player, hand);
        }
        ItemStack stack = player.getHeldItem(hand);
        UseResult result = def.useHandler().use(new SimpleItemUseContext(
                new ForgePlayer(player), new ForgeStack(stack),
                hand == EnumHand.MAIN_HAND ? Hand.MAIN_HAND : Hand.OFF_HAND, new ForgeWorld(world)));
        return new ActionResult<>(nativeResult(result), stack);
    }

    /** CONSUME に当たる値が無いため SUCCESS にする。腕を振るかどうかの差が残る（Capability Matrix の item.use）。 */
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

    // shortcut: クリエイティブタブの対応表は仮のもの。設計書 22 章の未解決事項が決まったら見直す
    private static CreativeTabs tab(CreativeTab tab) {
        switch (tab) {
            case BUILDING_BLOCKS:
                return CreativeTabs.BUILDING_BLOCKS;
            case DECORATIONS:
                return CreativeTabs.DECORATIONS;
            case REDSTONE:
                return CreativeTabs.REDSTONE;
            case TOOLS:
                return CreativeTabs.TOOLS;
            case COMBAT:
                return CreativeTabs.COMBAT;
            case FOOD:
                return CreativeTabs.FOOD;
            case MATERIALS:
                return CreativeTabs.MATERIALS;
            default:
                return CreativeTabs.MISC;
        }
    }
}
