package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.block.Block;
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
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

import java.util.Collections;
import java.util.Set;

/** 性能がデータで決まる道具と武器。最大耐久と能力値は、聞かれるたびに答える。 */
final class GearItem extends CrossForgeItem {
    final GearCore core;
    /** 木、石、鉄、ダイヤモンドの道具。剣なら、木の剣だけ。速く掘れるか、採れるかは、これに聞く。 */
    private final Item[] vanilla;
    /** 最後に掘ったもの。落とす物のイベントは道具を教えず、耐久はもう減っている。サーバーのスレッドだけが使う。 */
    private static Mined last;

    GearItem(ItemDef def, GearCore core) {
        super(def);
        this.core = core;
        this.vanilla = vanilla(core.tool().orElse(null));
        // 作業台で、2 つを合わせて直せないようにする
        setNoRepair();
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

    /** @return 同じ種類で、同じ等級の、バニラの道具。使えない道具なら空 */
    private ItemStack vanilla(ItemStack stack) {
        GearState state = state(stack);
        return works(state, stack) ? new ItemStack(vanilla[Math.min(state.harvestLevel(), vanilla.length - 1)]) : ItemStack.EMPTY;
    }

    private static boolean works(GearState state, ItemStack stack) {
        return state.works(state.clamp(stack.getItemDamage()));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, IBlockState block) {
        ItemStack same = vanilla(stack);
        float speed = same.isEmpty() ? 1 : same.getItem().getDestroySpeed(same, block);
        if (!core.tool().isPresent()) {
            return speed;
        }
        return speed > 1 || !same.isEmpty() && isHoed(block.getBlock()) ? state(stack).miningSpeed() : 1;
    }

    /** この版のクワは、何も速く掘らない。{@link HoeSupport} と同じブロックだけを速くする。 */
    private boolean isHoed(Block block) {
        return core.tool().get() == ToolType.HOE && block instanceof CrossForgeBlock && ((CrossForgeBlock) block).def.tool() == ToolType.HOE;
    }

    /** 道具の種類が決めてあるブロックは、先に {@link #getHarvestLevel} に聞かれる。 */
    @Override
    public boolean canHarvestBlock(IBlockState block, ItemStack stack) {
        ItemStack same = vanilla(stack);
        return !same.isEmpty() && same.getItem().canHarvestBlock(block, same);
    }

    @Override
    public int getHarvestLevel(ItemStack stack, String tool, EntityPlayer player, IBlockState block) {
        ItemStack same = vanilla(stack);
        return same.isEmpty() ? -1 : same.getItem().getHarvestLevel(same, tool, player, block);
    }

    @Override
    public Set<String> getToolClasses(ItemStack stack) {
        ItemStack same = vanilla(stack);
        return same.isEmpty() ? Collections.emptySet() : same.getItem().getToolClasses(same);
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

    @Override
    public int getMaxDamage(ItemStack stack) {
        return state(stack).maxDamage(stack.getItemDamage());
    }

    /** ほかの MOD が直接減らしても、使い切った所で止める。ゲームは、入れたあとの値を読み直して、壊すかを決める。 */
    @Override
    public void setDamage(ItemStack stack, int damage) {
        super.setDamage(stack, state(stack).clamp(damage));
    }

    /** クライアント側でも、生き物が持って当てたときも呼ばれる。 */
    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (attacker instanceof EntityPlayerMP) {
            EntityPlayer player = (EntityPlayer) attacker;
            core.hit(new PlatformStack(stack), new PlatformPlayer(player), PlatformEntities.host(target), new PlatformWorld(player.world),
                    player.capabilities.isCreativeMode);
        }
        return true;
    }

    /** クリエイティブモードでは、ゲームが呼ばない。 */
    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, IBlockState block, BlockPos pos, EntityLivingBase user) {
        if (user instanceof EntityPlayerMP) {
            EntityPlayer player = (EntityPlayer) user;
            CrossBlockState state = BlockStates.of(block.getActualState(world, pos));
            last = core.changesDrops() ? new Mined(stack.copy(), state, stack, pos, world.getTotalWorldTime()) : null;
            core.mined(new PlatformStack(stack), new PlatformPlayer(player), new PlatformWorld(world), NativeValues.position(pos), state,
                    block.getBlockHardness(world, pos) == 0);
        }
        return true;
    }

    /** @return そのブロックを掘ったもの。{@link #onBlockDestroyed} を呼ばない採掘機なら、いま持っている道具 */
    static Mined mined(EntityPlayer player, World world, BlockPos pos, IBlockState block) {
        return last != null && last.held == player.getHeldItemMainhand() && last.pos.equals(pos) && last.time == world.getTotalWorldTime() ? last
                : new Mined(player.getHeldItemMainhand(), BlockStates.of(block), null, pos, 0);
    }

    static final class Mined {
        /** 耐久が減る前の写し。 */
        final ItemStack tool;
        /** ブロックエンティティが持つ分も含む。 */
        final CrossBlockState state;
        /** 掘った道具の実物。使い切っても、手に残っている。 */
        private final ItemStack held;
        private final BlockPos pos;
        private final long time;

        private Mined(ItemStack tool, CrossBlockState state, ItemStack held, BlockPos pos, long time) {
            this.tool = tool;
            this.state = state;
            this.held = held;
            this.pos = pos;
            this.time = time;
        }
    }
}
