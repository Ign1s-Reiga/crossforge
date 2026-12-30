package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;

import java.util.List;

/** 落ちるアイテムに中身を写すブロック。戦利品テーブルが決めたものに足すので、落ちないとき（クリエイティブなど）は何もしない。 */
abstract class KeepingBlock extends CrossForgeBlock {
    KeepingBlock(Id id, BlockBehaviour.Properties properties, BlockDef def) {
        super(id, properties, def);
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootContext.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PlatformBlockEntity be ? be.keepOn(drops) : drops;
    }
}
