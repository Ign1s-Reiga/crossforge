package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.List;

/** {@link ItemDef} の説明を出すアイテム。 */
class DescribedItem extends Item {
    final ItemDef def;

    DescribedItem(Properties properties, ItemDef def) {
        super(properties);
        this.def = def;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        CrossForgeRuntime.get().tooltip(def, new PlatformStack(stack)).forEach(line -> lines.add(Texts.of(line)));
    }
}
