package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.List;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
class CrossForgeItem extends LivingUseItem {
    final ItemDef def;

    CrossForgeItem(Properties properties, ItemDef def) {
        super(def.durability() > 0 ? properties.maxDamage(def.durability()) : properties.maxStackSize(def.maxStackSize()));
        this.def = def;
    }

    /** 2 つを合わせる修理では、合わせた 2 つも残って増えるので、できないようにする。isRepairable もこれを見る（引数の形が 1.14.3 で変わったので、そちらは使わない）。耐久そのものは getMaxDamage で決まる。 */
    @Override
    public boolean isDamageable() {
        return !def.isDamagedByCrafting() && super.isDamageable();
    }

    @Override
    public boolean hasContainerItem(ItemStack stack) {
        return def.isDamagedByCrafting() || super.hasContainerItem(stack);
    }

    /** クラフトに使ったあとに残るもの。渡されたスタックは、まだ作業台にあるので変えない。 */
    @Override
    public ItemStack getContainerItem(ItemStack stack) {
        if (!def.isDamagedByCrafting()) {
            return super.getContainerItem(stack);
        }
        if (stack.getDamage() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copy();
        worn.setCount(1);
        worn.setDamage(stack.getDamage() + 1);
        return worn;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void addInformation(ItemStack stack, World level, List<ITextComponent> lines, ITooltipFlag flag) {
        super.addInformation(stack, level, lines, flag);
        CrossForgeRuntime.get().tooltip(def, new PlatformStack(stack))
                .forEach(line -> lines.add(new TranslationTextComponent(line.key(), line.args().toArray())));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World level, PlayerEntity player, Hand hand) {
        if (def.useHandler() == null) {
            return super.onItemRightClick(level, player, hand);
        }
        ItemStack stack = player.getHeldItem(hand);
        return new ActionResult<>(NativeValues.result(CrossForgeRuntime.get().useItem(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(stack), NativeValues.hand(hand), new PlatformWorld(level))), stack);
    }
}
