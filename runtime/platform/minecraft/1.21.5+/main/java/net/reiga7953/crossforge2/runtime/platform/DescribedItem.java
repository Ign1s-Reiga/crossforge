package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.function.Consumer;

/** {@link ItemDef} の説明を出すアイテム。 */
class DescribedItem extends Item {
    final ItemDef def;

    DescribedItem(Properties properties, ItemDef def) {
        super(properties);
        this.def = def;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        CrossForgeRuntime.get().tooltip(def, new PlatformStack(stack)).forEach(line -> lines.accept(Texts.of(line)));
    }
}
