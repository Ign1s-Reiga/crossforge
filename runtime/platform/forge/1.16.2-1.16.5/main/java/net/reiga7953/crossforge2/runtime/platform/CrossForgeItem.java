package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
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
class CrossForgeItem extends Item {
    final ItemDef def;

    CrossForgeItem(Properties properties, ItemDef def) {
        super(def.durability() > 0 ? properties.durability(def.durability()) : properties.stacksTo(def.maxStackSize()));
        this.def = def;
    }

    /** 2 つを合わせる修理では、合わせた 2 つも残って増えるので、できないようにする。 */
    @Override
    public boolean isRepairable(ItemStack stack) {
        return !def.isDamagedByCrafting() && super.isRepairable(stack);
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
        if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copy();
        worn.setCount(1);
        worn.setDamageValue(stack.getDamageValue() + 1);
        return worn;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, World level, List<ITextComponent> lines, ITooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        CrossForgeRuntime.get().tooltip(def, new PlatformStack(stack))
                .forEach(line -> lines.add(new TranslationTextComponent(line.key(), line.args().toArray())));
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        if (def.useHandler() == null) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        return new ActionResult<>(NativeValues.result(CrossForgeRuntime.get().useItem(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(stack), NativeValues.hand(hand), new PlatformWorld(level))), stack);
    }

    /** クリエイティブモードでは、渡されるスタックは写しで、書いたデータが捨てられる。手に持っている実物を使う。 */
    @Override
    public ActionResultType interactLivingEntity(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        return NativeValues.result(CrossForgeRuntime.get().useItemOnLiving(new PlatformPlayer(player), PlatformEntities.host(target),
                new PlatformStack(player.getItemInHand(hand)), NativeValues.hand(hand), new PlatformWorld(player.level)));
    }
}
