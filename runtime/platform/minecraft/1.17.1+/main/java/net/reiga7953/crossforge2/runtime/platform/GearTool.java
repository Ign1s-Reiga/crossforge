package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.GearState;

import java.util.List;
import java.util.Map;

/** 性能がデータで決まる道具と武器のうち、どの版でも同じ所。残りは、版ごとの GearItem にある。 */
abstract class GearTool extends CrossForgeItem {
    /** 種類ごとの、木、石、鉄、ダイヤモンドの道具。速く掘れるか、採れるかは、これに聞く。ほかの MOD のブロックも、その MOD の指定のとおりになる。 */
    private static final Map<ToolType, List<Item>> VANILLA = Map.of(
            ToolType.PICKAXE, List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE),
            ToolType.AXE, List.of(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE),
            ToolType.SHOVEL, List.of(Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL),
            ToolType.HOE, List.of(Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, Items.DIAMOND_HOE));

    final GearCore core;
    /** 剣なら、木の剣だけ。 */
    private final List<Item> vanilla;

    GearTool(Properties properties, ItemDef def, GearCore core) {
        super(properties, def);
        this.core = core;
        this.vanilla = core.tool().map(VANILLA::get).orElse(List.of(Items.WOODEN_SWORD));
    }

    /** @return この道具でなければ null */
    static GearCore core(ItemStack stack) {
        return stack.getItem() instanceof GearTool gear ? gear.core : null;
    }

    static boolean works(GearState state, ItemStack stack) {
        return state.works(state.clamp(new PlatformStack(stack).rawDamage()));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState block) {
        float speed = new ItemStack(vanilla.get(0)).getDestroySpeed(block);
        GearState state = core.state(new PlatformStack(stack));
        if (speed <= 1 || !works(state, stack)) {
            return 1;
        }
        return core.tool().isPresent() ? state.miningSpeed() : speed;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState block) {
        GearState state = core.state(new PlatformStack(stack));
        return works(state, stack) && new ItemStack(vanilla.get(Math.min(state.harvestLevel(), vanilla.size() - 1))).isCorrectToolForDrops(block);
    }

    /** クリエイティブモードでは、ゲームが呼ばない。 */
    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState block, BlockPos pos, LivingEntity miner) {
        if (miner instanceof ServerPlayer player) {
            core.mined(new PlatformStack(stack), new PlatformPlayer(player), new PlatformWorld(level), NativeValues.position(pos), BlockStates.of(block),
                    block.getDestroySpeed(level, pos) == 0);
        }
        return true;
    }

    /** 生き物が持って当てたときも、ゲームが呼ぶ。 */
    final void struck(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) {
            core.hit(new PlatformStack(stack), new PlatformPlayer(player), PlatformEntities.host(target), new PlatformWorld(Levels.of(player)),
                    player.getAbilities().instabuild);
        }
    }

    /** ほかの MOD が、ゲームの口で直接減らしたとき。ゲームに任せると、使い切ったものを消す。 */
    final void wear(ItemStack stack, int amount, LivingEntity user) {
        if (!(user instanceof ServerPlayer player && player.getAbilities().instabuild)) {
            core.wear(new PlatformStack(stack), amount);
        }
    }

    /**
     * 戦利品の表が決めた、ブロックの落とす物を変える。
     *
     * @param loot  変えてよい一覧
     * @param block ブロックの戦利品でなければ null
     * @param tool  掘った道具の、耐久が減る前の写し。道具が無ければ null か、空のスタック
     */
    static void changeDrops(List<ItemStack> loot, Level level, BlockState block, Object tool, Vec3 origin) {
        if (block == null || origin == null || !(tool instanceof ItemStack stack) || !(stack.getItem() instanceof GearTool gear) || !gear.core.changesDrops()) {
            return;
        }
        BlockPosition position = BlockPosition.of((int) Math.floor(origin.x), (int) Math.floor(origin.y), (int) Math.floor(origin.z));
        CrossBlockState state = BlockStates.of(block);
        loot.removeIf(ItemStack::isEmpty);
        loot.replaceAll(drop -> ((PlatformStack) gear.core.drop(new PlatformStack(stack), new PlatformWorld(level), position, state, new PlatformStack(drop))).stack());
        loot.removeIf(ItemStack::isEmpty);
    }
}
