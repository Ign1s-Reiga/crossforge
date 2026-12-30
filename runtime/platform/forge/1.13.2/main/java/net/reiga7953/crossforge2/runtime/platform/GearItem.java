package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;

/** 性能がデータで決まる道具と武器。最大耐久と能力値は、聞かれるたびに答える。 */
final class GearItem extends CrossForgeItem {
    final GearCore core;
    /** 木、石、鉄、ダイヤモンドの道具。剣なら、木の剣だけ。速く掘れるか、採れるかは、これに聞く。ほかの MOD のブロックも、その MOD の指定のとおりになる。 */
    private final Item[] vanilla;
    /** 剣なら null。 */
    private final net.minecraftforge.common.ToolType type;

    GearItem(Properties properties, ItemDef def, GearCore core) {
        super(properties, def);
        this.core = core;
        this.vanilla = vanilla(core.tool().orElse(null));
        this.type = core.tool().map(tool -> net.minecraftforge.common.ToolType.get(tool.name().toLowerCase(Locale.ROOT))).orElse(null);
    }

    private static Item[] vanilla(ToolType tool) {
        if (tool == null) {
            return new Item[] {Items.WOODEN_SWORD};
        }
        switch (tool) {
            case PICKAXE:
                return new Item[] {Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE};
            case AXE:
                return new Item[] {Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE};
            case SHOVEL:
                return new Item[] {Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL};
            case HOE:
                return new Item[] {Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, Items.DIAMOND_HOE};
            default:
                throw new AssertionError(tool);
        }
    }

    /** @return この道具でなければ null */
    static GearCore core(ItemStack stack) {
        return stack.getItem() instanceof GearItem ? ((GearItem) stack.getItem()).core : null;
    }

    private GearState state(ItemStack stack) {
        return core.state(new PlatformStack(stack));
    }

    private static boolean works(GearState state, ItemStack stack) {
        return state.works(state.clamp(stack.getDamage()));
    }

    /** @return 同じ種類で、同じ等級の、バニラの道具。使えない道具なら空 */
    private ItemStack vanilla(ItemStack stack) {
        GearState state = state(stack);
        return works(state, stack) ? new ItemStack(vanilla[Math.min(state.harvestLevel(), vanilla.length - 1)]) : ItemStack.EMPTY;
    }

    private boolean works(ItemStack stack) {
        return works(state(stack), stack);
    }

    /** この版のクワは、何も速く掘らない。クワを指定したブロックだけは、ブロックに聞いて速くする。 */
    @Override
    public float getDestroySpeed(ItemStack stack, IBlockState block) {
        ItemStack same = vanilla(stack);
        float speed = same.isEmpty() ? 1 : same.getDestroySpeed(block);
        return type != null && !same.isEmpty() && (speed > 1 || block.isToolEffective(type)) ? state(stack).miningSpeed() : speed;
    }

    /** 道具の種類が決めてあるブロックは、先に {@link #getHarvestLevel} に聞かれる。 */
    @Override
    public boolean canHarvestBlock(ItemStack stack, IBlockState block) {
        ItemStack same = vanilla(stack);
        return !same.isEmpty() && same.canHarvestBlock(block);
    }

    @Override
    public int getHarvestLevel(ItemStack stack, net.minecraftforge.common.ToolType tool, EntityPlayer player, IBlockState block) {
        return type != null && tool == type && works(stack) ? state(stack).harvestLevel() : -1;
    }

    @Override
    public Set<net.minecraftforge.common.ToolType> getToolTypes(ItemStack stack) {
        return type != null && works(stack) ? Collections.singleton(type) : Collections.emptySet();
    }

    /** バニラの武器と同じ名札を使う。説明に、素手の分を足した合計が出る。 */
    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot, ItemStack stack) {
        GearState state = state(stack);
        if (slot != EntityEquipmentSlot.MAINHAND || !works(state, stack)) {
            return ImmutableMultimap.of();
        }
        return ImmutableMultimap.of(
                SharedMonsterAttributes.ATTACK_DAMAGE.getName(), new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", state.attackDamage(), 0),
                SharedMonsterAttributes.ATTACK_SPEED.getName(), new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", state.attackSpeed(), 0));
    }

    /** ほかの MOD が直接減らしても、使い切った所で止める。ゲームは、減らしたあとの値をここの答えと比べて、壊すかを決めるので、切った分より大きく答える。 */
    @Override
    public int getMaxDamage(ItemStack stack) {
        GearState state = state(stack);
        int damage = stack.getDamage();
        int clamped = state.clamp(damage);
        if (clamped == damage) {
            return state.maxDamage(damage);
        }
        stack.setDamage(clamped);
        return Math.max(state.maxDamage(clamped), damage + 1);
    }

    /** 作業台で、2 つを合わせて直せないようにする。 */
    @Override
    public boolean isDamageable() {
        return false;
    }

    /** クライアント側でも、生き物が持って当てたときも呼ばれる。 */
    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (attacker instanceof EntityPlayerMP) {
            EntityPlayer player = (EntityPlayer) attacker;
            core.hit(new PlatformStack(stack), new PlatformPlayer(player), PlatformEntities.host(target), new PlatformWorld(player.world),
                    player.abilities.isCreativeMode);
        }
        return true;
    }

    /** クリエイティブモードでは、ゲームが呼ばない。 */
    @Override
    public boolean onBlockDestroyed(ItemStack stack, World level, IBlockState block, BlockPos pos, EntityLivingBase miner) {
        if (miner instanceof EntityPlayerMP) {
            core.mined(new PlatformStack(stack), new PlatformPlayer((EntityPlayer) miner), new PlatformWorld(level), NativeValues.position(pos), BlockStates.of(block),
                    block.getBlockHardness(level, pos) == 0);
        }
        return true;
    }
}
