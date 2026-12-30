package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.DebugChunkGenerator;
import net.minecraft.world.gen.FlatChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ChunkWriter;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * すべての MOD の鉱石を書く。バイオームに地物を足す BiomeLoadingEvent は 1.16.3 からで、この版のバイオームは変えられない。
 * そこで、でき上がったばかりのチャンクが初めて読み込まれるときに書く。
 */
final class OreFeature implements ChunkWriter {
    /** 保存されていた、でき上がったチャンク。作りかけのものは Chunk ではないので入らない。読み込みは別のスレッドのことがある。 */
    private static final Set<Chunk> SAVED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private final Chunk chunk;

    private OreFeature(Chunk chunk) {
        this.chunk = chunk;
    }

    static void listen(IEventBus modBus) {
        MinecraftForge.EVENT_BUS.addListener((ChunkDataEvent.Load event) -> {
            if (event.getChunk() instanceof Chunk) {
                SAVED.add((Chunk) event.getChunk());
            }
        });
        MinecraftForge.EVENT_BUS.addListener(OreFeature::onLoad);
    }

    private static void onLoad(ChunkEvent.Load event) {
        if (!(event.getChunk() instanceof Chunk)) {
            return;
        }
        Chunk chunk = (Chunk) event.getChunk();
        if (!(chunk.getLevel() instanceof ServerWorld) || SAVED.remove(chunk)
                || !decorates(((ServerWorld) chunk.getLevel()).getChunkSource().getGenerator())) {
            return;
        }
        ChunkPos pos = chunk.getPos();
        // 地物が置かれるかを決めるのと同じ、チャンクの真ん中のバイオーム
        Biome biome = chunk.getBiomes().getNoiseBiome((pos.x << 2) + 2, 2, (pos.z << 2) + 2);
        Biome.Category category = biome.getBiomeCategory();
        // 分類が NONE でも外さない。1.17.1 までの石の海岸と、分類を付けていない MOD のバイオームも NONE になる
        if (category != Biome.Category.NETHER && category != Biome.Category.THEEND
                && biome != chunk.getLevel().registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).get(Biomes.THE_VOID)) {
            CrossForgeRuntime.get().generateOres(new OreFeature(chunk), ((ServerWorld) chunk.getLevel()).getSeed(), pos.x, pos.z);
        }
    }

    /** 地物を置く作り方か。デバッグ用のワールドと、地物を置かない設定の超平坦には、ほかの版でも鉱石ができない。 */
    private static boolean decorates(ChunkGenerator generator) {
        if (generator instanceof FlatChunkGenerator) {
            // 設定の値は公開されていない。置かない設定なら、実際に使うバイオームから鉱石の段の地物が除かれている
            List<List<Supplier<ConfiguredFeature<?, ?>>>> features =
                    ((FlatChunkGenerator) generator).settings().getBiomeFromSettings().getGenerationSettings().features();
            int stage = GenerationStage.Decoration.UNDERGROUND_ORES.ordinal();
            return features.size() > stage && !features.get(stage).isEmpty();
        }
        return !(generator instanceof DebugChunkGenerator);
    }

    @Override
    public boolean isStone(int x, int y, int z) {
        return chunk.getBlockState(new BlockPos(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD);
    }

    /** ほかの版では花が草より先に置かれ、草がよける。ここでは草が先にあるので、1 段の草は空いているものとして花に置き換える。 */
    @Override
    public boolean isOpenGrass(int x, int y, int z) {
        BlockState there = chunk.getBlockState(new BlockPos(x, y, z));
        return (there.isAir() || there.is(Blocks.GRASS) || there.is(Blocks.FERN)) && chunk.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.GRASS_BLOCK);
    }

    /**
     * ワールドを通すと、読み込みの終わっていないこのチャンクを待って止まる。Chunk#setBlockState もワールドを通ることがあるので、
     * 区画に直接書き、高さの表も自分で直す。石も鉱石も光と動きをさえぎり、草花は動きをさえぎらないので、変わるのは空気でないものを数える表だけ。
     */
    @Override
    public void set(int x, int y, int z, CrossBlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState ore = BlockStates.toNative(state);
        ChunkSection section = chunk.getSections()[y >> 4];
        if (section == Chunk.EMPTY_SECTION) {
            section = new ChunkSection(y >> 4 << 4);
            chunk.getSections()[y >> 4] = section;
        }
        boolean empty = section.isEmpty();
        section.setBlockState(x & 15, y & 15, z & 15, ore);
        if (empty) {
            chunk.getLevel().getChunkSource().getLightEngine().updateSectionStatus(pos, false);
        }
        chunk.getOrCreateHeightmapUnprimed(Heightmap.Type.WORLD_SURFACE).update(x & 15, y, z & 15, ore);
        chunk.setUnsaved(true);
        if (ore.hasTileEntity()) {
            // 地物が置いたときと同じ印。チャンクが動き始めるときに、バニラがブロックエンティティを作る
            CompoundNBT dummy = new CompoundNBT();
            dummy.putString("id", "DUMMY");
            dummy.putInt("x", x);
            dummy.putInt("y", y);
            dummy.putInt("z", z);
            chunk.setBlockEntityNbt(dummy);
        }
        if (ore.getLightValue(chunk, pos) > 0) {
            chunk.getLevel().getLightEngine().checkBlock(pos);
        }
    }
}
