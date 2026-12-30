package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.IParticleData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.DimensionSavedDataManager;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootParameters;
import net.minecraftforge.common.ForgeHooks;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** 1.14.2 から 1.16.1 の間で形の違う呼び出し。 */
final class LoaderHooks {
    private LoaderHooks() {
    }

    /** かまどの燃料として燃える時間。 */
    static int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack);
    }

    static CompoundNBT persistentData(Entity entity) {
        return entity.getPersistentData();
    }

    /** 読み込みを起こさずに、チャンクがあるかを調べる。 */
    static boolean hasChunk(World level, int chunkX, int chunkZ) {
        return level.getChunkProvider().getChunkWithoutLoading(chunkX, chunkZ) != null;
    }

    static Collection<Item> items(ResourceLocation tag) {
        return ItemTags.getCollection().getOrCreate(tag).getAllElements();
    }

    /** 水を置くと蒸発するワールドか。 */
    static boolean isUltraWarm(World level) {
        return level.dimension.doesWaterVaporize();
    }

    /** オーバーワールドと一緒に保存するデータ。 */
    static DimensionSavedDataManager savedData(MinecraftServer server) {
        return server.getWorld(DimensionType.OVERWORLD).getSavedData();
    }

    /** 次元の名前。 */
    static String dimension(World level) {
        return DimensionType.getKey(level.getDimension().getType()).toString();
    }

    /** 近くのプレイヤーに粒子を見せる。サーバーの側だけで呼ぶ。 */
    static void show(World level, IParticleData particle, Position center, int count, double spread) {
        ((ServerWorld) level).spawnParticle(particle, center.x(), center.y(), center.z(), count, spread, spread, spread, 0);
    }

    /** 昼と夜があり、空が見えるワールドか。 */
    static boolean hasDays(World level) {
        return level.dimension.isSurfaceWorld();
    }

    /** この道具で壊したときに落とすもの。道具が足りるかは、戦利品テーブルではなく、壊す側が調べる。サーバーの側だけで呼ぶ。 */
    static List<ItemStack> drops(World level, BlockPos pos, BlockState state, ItemStack tool) {
        if (!state.getMaterial().isToolNotRequired() && !tool.canHarvestBlock(state)) {
            return Collections.emptyList();
        }
        // Block.getDrops は、1.14.4 まで、壊した人に null を受け付けない
        return state.getDrops(new LootContext.Builder((ServerWorld) level).withRandom(level.rand).withParameter(LootParameters.POSITION, pos)
                .withParameter(LootParameters.TOOL, tool).withNullableParameter(LootParameters.BLOCK_ENTITY, level.getTileEntity(pos)));
    }

    /** サーバーの側だけで呼ぶ。 */
    static long seed(World level) {
        return level.getSeed();
    }
}
