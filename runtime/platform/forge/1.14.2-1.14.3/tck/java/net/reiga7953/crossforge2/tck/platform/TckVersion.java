package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.dimension.OverworldDimension;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.FlatChunkGenerator;
import net.minecraft.world.gen.FlatGenerationSettings;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraft.world.gen.GenerationSettings;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ModDimension;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;
import net.reiga7953.crossforge2.tck.TckMod;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.function.BiFunction;

/** 適合性テストが使うもののうち、1.16 で変わったもの。 */
final class TckVersion {
    private static final ResourceLocation ORES_NAME = new ResourceLocation(TckMod.MOD_ID, "ores");
    private static final ModDimension ORES = new ModDimension() {
        @Override
        public BiFunction<World, DimensionType, ? extends Dimension> getFactory() {
            return Ores::new;
        }
    };

    private TckVersion() {
    }

    /** 1.15.2 までは、データパックでワールドを足せない。 */
    static void listen(IEventBus modBus) {
        ORES.setRegistryName(ORES_NAME);
        modBus.addGenericListener(ModDimension.class, (RegistryEvent.Register<ModDimension> event) -> event.getRegistry().register(ORES));
        MinecraftForge.EVENT_BUS.addListener((FMLServerAboutToStartEvent event) -> ores());
    }

    /**
     * RegisterDimensionsEvent は、1.14.3 までは新しいワールドの初めの起動のときに出ないので、ワールドを読み込む前に登録する。
     * 保存したワールドを読むと、Forge が登録し直す。
     */
    static DimensionType ores() {
        DimensionType type = DimensionManager.getRegistry().getValue(ORES_NAME)
                .orElseGet(() -> DimensionManager.registerDimension(ORES_NAME, ORES, null, true));
        // 1.15.2 までの Forge は、誰もいないワールドを外す
        DimensionManager.keepLoaded(type, true);
        return type;
    }

    static ServerWorld nether(MinecraftServer server) {
        return server.getWorld(DimensionType.getById(-1));
    }

    static ServerWorld overworld(MinecraftServer server) {
        return server.getWorld(DimensionType.OVERWORLD);
    }

    static String dimension(ServerWorld level) {
        return DimensionType.getKey(level.getDimension().getType()).toString();
    }

    static Path dataPacks(MinecraftServer server) {
        return overworld(server).getSaveHandler().getWorldDirectory().toPath().resolve("datapacks");
    }

    static double[] attack(LivingEntity player) {
        return new double[] {player.getAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getValue(), player.getAttribute(SharedMonsterAttributes.ATTACK_SPEED).getValue()};
    }

    /** 順に、最大の体力、防御、動く速さ。 */
    static double[] body(LivingEntity player) {
        return new double[] {player.getAttribute(SharedMonsterAttributes.MAX_HEALTH).getValue(), player.getAttribute(SharedMonsterAttributes.ARMOR).getValue(),
                player.getAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getValue()};
    }

    static void setOnGround(Entity entity) {
        entity.onGround = true;
    }

    static BlockRayTraceResult hit(BlockPos pos, Direction side) {
        return new BlockRayTraceResult(new Vec3d(pos.getX() + 0.5 + side.getXOffset() * 0.5, pos.getY() + 0.5 + side.getYOffset() * 0.5,
                pos.getZ() + 0.5 + side.getZOffset() * 0.5), side, pos, false);
    }

    /** 1.16 からの data/crossforge2_tck/dimension/ores.json と同じワールド。バイオームは、平らな元のワールドと同じ平原。 */
    private static final class Ores extends OverworldDimension {
        Ores(World level, DimensionType type) {
            super(level, type);
        }

        @Override
        public ChunkGenerator<? extends GenerationSettings> createChunkGenerator() {
            return new FlatChunkGenerator(world, super.createChunkGenerator().getBiomeProvider(), layers());
        }

        /** 文字から作るメソッドは、クライアントにしか無い。 */
        private static FlatGenerationSettings layers() {
            FlatGenerationSettings settings = FlatGenerationSettings.getDefaultFlatGenerator();
            settings.getFlatLayers().clear();
            settings.getFlatLayers().add(new FlatLayerInfo(1, Blocks.BEDROCK));
            settings.getFlatLayers().add(new FlatLayerInfo(125, Blocks.STONE));
            settings.getFlatLayers().add(new FlatLayerInfo(1, Blocks.GRASS_BLOCK));
            settings.updateLayers();
            settings.getWorldFeatures().clear();
            settings.getWorldFeatures().put("decoration", new HashMap<>());
            return settings;
        }
    }
}
