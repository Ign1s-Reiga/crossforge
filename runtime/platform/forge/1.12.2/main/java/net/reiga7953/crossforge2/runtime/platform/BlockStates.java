package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.SimpleBlockState;

import java.util.HashMap;
import java.util.Map;

/** ワールドにあるブロックの、API での状態。ワールドを読むメソッドは、読み込まれている場所でだけ呼ぶ。 */
final class BlockStates {
    private BlockStates() {
    }

    static CrossBlockState get(World world, BlockPos pos) {
        return of(world.getBlockState(pos).getActualState(world, pos));
    }

    /** @param state {@code getActualState} で補ったもの */
    static CrossBlockState of(IBlockState state) {
        if (state.getBlock() instanceof CrossForgeBlock) {
            return ((CrossForgeBlock) state.getBlock()).toCross(state);
        }
        Map<String, String> values = new HashMap<>();
        for (IProperty<?> property : state.getPropertyKeys()) {
            values.put(property.getName(), name(state, property));
        }
        return SimpleBlockState.foreign(NativeValues.id(state.getBlock().getRegistryName()), values);
    }

    static boolean set(World world, BlockPos pos, CrossBlockState state) {
        Block block = Block.REGISTRY.getObject(NativeValues.location(state.block()));
        if (block instanceof CrossForgeBlock) {
            return set(world, pos, (CrossForgeBlock) block, state);
        }
        if (!Block.REGISTRY.containsKey(NativeValues.location(state.block()))) {
            throw new IllegalArgumentException("このゲームに無いブロックです: " + state.block());
        }
        IBlockState result = block.getDefaultState();
        for (IProperty<?> property : block.getBlockState().getProperties()) {
            // Registrar.vanillaBlock の状態は、書いていない項目がゲームの既定になる
            String value = state.value(property.getName()).orElse(null);
            result = value == null ? result : with(result, property, value);
        }
        // 周りから決まる状態（柵のつながりなど）は、ワールドには置かない
        return world.setBlockState(pos, block.getStateFromMeta(block.getMetaFromState(result)), 3);
    }

    /** CrossForge のブロックの状態。ブロックエンティティに入れる分も含む。 */
    static IBlockState toNative(CrossBlockState state) {
        return ((CrossForgeBlock) Block.REGISTRY.getObject(NativeValues.location(state.block()))).toNative(state);
    }

    private static boolean set(World world, BlockPos pos, CrossForgeBlock block, CrossBlockState state) {
        if (get(world, pos).equals(state)) {
            return false;
        }
        IBlockState result = block.toNative(state);
        IBlockState before = world.getBlockState(pos);
        CrossForgeBlockEntity entity = CrossForgeBlockEntity.find(world, pos);
        if (before.getBlock() != block || entity == null) {
            // メタデータに入らない状態は、ここで作られるブロックエンティティが受け取る
            return world.setBlockState(pos, result, 3);
        }
        entity.store(result);
        if (!world.setBlockState(pos, block.withoutStored(result), 3)) {
            // メタデータが同じなら、ゲームは変わったことに気付かない
            entity.updateContainingBlockInfo();
            entity.markDirty();
            world.markAndNotifyBlock(pos, world.getChunkFromBlockCoords(pos), before, before, 3);
        }
        return true;
    }

    private static <T extends Comparable<T>> String name(IBlockState state, IProperty<T> property) {
        return property.getName(state.getValue(property));
    }

    private static <T extends Comparable<T>> IBlockState with(IBlockState state, IProperty<T> property, String value) {
        return state.withProperty(property, property.parseValue(value).get());
    }
}
