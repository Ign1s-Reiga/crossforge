package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.Item;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.reiga7953.crossforge2.api.registry.ToolType;

/** 1.12.2 のクワは道具の種類を持たず、何も掘れない。ToolType.HOE のブロックを使う MOD があるときだけ補う。 */
public final class HoeSupport {
    HoeSupport() {
        for (Item item : Item.REGISTRY) {
            if (item instanceof ItemHoe && !item.getToolClasses(new ItemStack(item)).contains("hoe")) {
                item.setHarvestLevel("hoe", material(item).getHarvestLevel());
            }
        }
    }

    /** ほかの MOD のクワは、材料の名前を好きに返せる。知らない名前なら木と同じに扱う。 */
    private static Item.ToolMaterial material(Item hoe) {
        for (Item.ToolMaterial material : Item.ToolMaterial.values()) {
            if (material.toString().equals(((ItemHoe) hoe).getMaterialName())) {
                return material;
            }
        }
        return Item.ToolMaterial.WOOD;
    }

    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Item held = event.getEntityPlayer().getHeldItemMainhand().getItem();
        if (held instanceof ItemHoe && event.getState().getBlock() instanceof CrossForgeBlock
                && ((CrossForgeBlock) event.getState().getBlock()).def.tool() == ToolType.HOE) {
            event.setNewSpeed(event.getNewSpeed() * material(held).getEfficiency());
        }
    }
}
