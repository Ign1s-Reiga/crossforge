package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

import java.util.List;

/** {@link ItemDef} の挙動に委譲するアイテム。 */
class CrossForgeItem extends Item {
    final ItemDef def;

    CrossForgeItem(ItemDef def) {
        this.def = def;
        setMaxStackSize(def.maxStackSize());
        setMaxDamage(def.durability());
        setCreativeTab(NativeValues.tab(def.creativeTab()));
        if (def.isDamagedByCrafting()) {
            // 2 つを合わせる修理では、合わせた 2 つも残って増える
            setNoRepair();
        }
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
        if (stack.getItemDamage() + 1 >= stack.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        ItemStack worn = stack.copy();
        worn.setCount(1);
        worn.setItemDamage(stack.getItemDamage() + 1);
        return worn;
    }

    /** この版の説明は、翻訳した文字で渡す。クライアントだけで呼ばれる。 */
    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, World world, List<String> lines, ITooltipFlag flag) {
        super.addInformation(stack, world, lines, flag);
        CrossForgeRuntime.get().tooltip(def, new PlatformStack(stack)).forEach(line -> lines.add(I18n.format(line.key(), line.args().toArray())));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (def.useHandler() == null) {
            return super.onItemRightClick(world, player, hand);
        }
        ItemStack stack = player.getHeldItem(hand);
        UseResult result = CrossForgeRuntime.get().useItem(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(stack), NativeValues.hand(hand), new PlatformWorld(world));
        return new ActionResult<>(nativeResult(result), stack);
    }

    /** クリエイティブモードでは、渡されるスタックは写しで、書いたデータが捨てられる。手に持っている実物を使う。 */
    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target, EnumHand hand) {
        UseResult result = CrossForgeRuntime.get().useItemOnLiving(new PlatformPlayer(player), PlatformEntities.host(target),
                new PlatformStack(player.getHeldItem(hand)), NativeValues.hand(hand), new PlatformWorld(player.world));
        return result == UseResult.SUCCESS || result == UseResult.CONSUME;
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
