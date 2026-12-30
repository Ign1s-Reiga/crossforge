package net.reiga7953.crossforge2.runtime.platform;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

import java.util.Collections;
import java.util.Set;
import java.util.function.Consumer;

/** 性能がデータで決まる道具と武器。最大耐久と能力値は、聞かれるたびに答える。 */
final class GearItem extends CrossForgeItem {
    final GearCore core;
    /** 木、石、鉄、ダイヤモンドの道具。剣なら、木の剣だけ。速く掘れるか、採れるかは、これに聞く。ほかの MOD のブロックも、その MOD の指定のとおりになる。 */
    private final Item[] vanilla;

    GearItem(Properties properties, ItemDef def, GearCore core) {
        super(properties, def);
        this.core = core;
        this.vanilla = vanilla(core.tool().orElse(null));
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
        return state.works(state.clamp(stack.getDamageValue()));
    }

    /** @return 同じ種類で、同じ等級の、バニラの道具。使えない道具なら空 */
    private ItemStack vanilla(ItemStack stack) {
        GearState state = state(stack);
        return works(state, stack) ? new ItemStack(vanilla[Math.min(state.harvestLevel(), vanilla.length - 1)]) : ItemStack.EMPTY;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState block) {
        ItemStack same = vanilla(stack);
        float speed = same.isEmpty() ? 1 : same.getDestroySpeed(block);
        return speed > 1 && core.tool().isPresent() ? state(stack).miningSpeed() : speed;
    }

    /** 道具の種類が決めてあるブロックは、先に {@link #getHarvestLevel} に聞かれる。 */
    @Override
    public boolean canHarvestBlock(ItemStack stack, BlockState block) {
        ItemStack same = vanilla(stack);
        return !same.isEmpty() && same.isCorrectToolForDrops(block);
    }

    @Override
    public int getHarvestLevel(ItemStack stack, net.minecraftforge.common.ToolType tool, PlayerEntity player, BlockState block) {
        ItemStack same = vanilla(stack);
        return same.isEmpty() ? -1 : same.getHarvestLevel(tool, player, block);
    }

    @Override
    public Set<net.minecraftforge.common.ToolType> getToolTypes(ItemStack stack) {
        ItemStack same = vanilla(stack);
        return same.isEmpty() ? Collections.emptySet() : same.getToolTypes();
    }

    /** バニラの武器と同じ名札を使う。説明に、素手の分を足した合計が出る。 */
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlotType slot, ItemStack stack) {
        GearState state = state(stack);
        if (slot != EquipmentSlotType.MAINHAND || !works(state, stack)) {
            return ImmutableMultimap.of();
        }
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", state.attackDamage(), AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", state.attackSpeed(), AttributeModifier.Operation.ADDITION));
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return state(stack).maxDamage(stack.getDamageValue());
    }

    /** 生き物が持って当てたときも、ゲームが呼ぶ。 */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayerEntity) {
            PlayerEntity player = (PlayerEntity) attacker;
            core.hit(new PlatformStack(stack), new PlatformPlayer(player), PlatformEntities.host(target), new PlatformWorld(player.level),
                    player.abilities.instabuild);
        }
        return true;
    }

    /** クリエイティブモードでは、ゲームが呼ばない。 */
    @Override
    public boolean mineBlock(ItemStack stack, World level, BlockState block, BlockPos pos, LivingEntity miner) {
        if (miner instanceof ServerPlayerEntity) {
            core.mined(new PlatformStack(stack), new PlatformPlayer((PlayerEntity) miner), new PlatformWorld(level), NativeValues.position(pos), BlockStates.of(block),
                    block.getDestroySpeed(level, pos) == 0);
        }
        return true;
    }

    /**
     * ほかの MOD が、ゲームの口で直接減らしたとき。ゲームに任せると、使い切ったものを消す。クリエイティブモードでは呼ばれない。
     *
     * @return ゲームに減らさせる分。いつも 0
     */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T user, Consumer<T> onBroken) {
        core.wear(new PlatformStack(stack), amount);
        return 0;
    }

    /** 作業台と砥石で、2 つを合わせて直せないようにする。 */
    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
