package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.loot.ConstantRange;
import net.minecraft.loot.ItemLootEntry;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameterSets;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.conditions.SurvivesExplosion;

import java.util.List;
import java.util.function.ToIntFunction;

/** 落とすものと明るさ。戦利品テーブルのパッケージと、明るさの渡し方は、1.16 で変わる。 */
abstract class LootBlock extends Block {
    /** 自分のアイテムを 1 つ落とすテーブル。アイテムの登録はブロックよりあとなので、初めて使うときに作る。 */
    private LootTable dropSelf;

    LootBlock(Properties properties, ToIntFunction<BlockState> light) {
        super(properties.func_235838_a_(light));
    }

    /** 落とすものを、最後に変える。 */
    List<ItemStack> dropped(List<ItemStack> drops, TileEntity be) {
        return drops;
    }

    /**
     * ルートテーブルの無いブロックは、自分のアイテムを落とす。1.16.5 までは MOD がデータパックを足すイベントが無いので、テーブルをここで補う。
     * MOD やデータパックにテーブルがあれば、そちらを使う。アイテムの無いブロックは、何も落とさない。
     */
    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootContext.Builder builder) {
        return dropped(table(state, builder), builder.get(LootParameters.BLOCK_ENTITY));
    }

    private List<ItemStack> table(BlockState state, LootContext.Builder builder) {
        if (asItem() == Items.AIR || builder.getWorld().getServer().getLootTableManager().getLootTableFromLocation(getLootTable()) != LootTable.EMPTY_LOOT_TABLE) {
            return super.getDrops(state, builder);
        }
        if (dropSelf == null) {
            dropSelf = LootTable.builder().addLootPool(LootPool.builder().rolls(ConstantRange.of(1))
                    .addEntry(ItemLootEntry.builder(this)).acceptCondition(SurvivesExplosion.builder())).build();
            LoaderHooks.name(dropSelf, getLootTable());
        }
        return dropSelf.generate(builder.withParameter(LootParameters.BLOCK_STATE, state).build(LootParameterSets.BLOCK));
    }
}
