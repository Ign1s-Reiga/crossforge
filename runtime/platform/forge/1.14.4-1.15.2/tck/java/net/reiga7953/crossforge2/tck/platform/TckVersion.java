package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.Tag;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.dimension.OverworldDimension;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.FlatChunkGenerator;
import net.minecraft.world.gen.FlatGenerationSettings;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraft.world.gen.GenerationSettings;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ModDimension;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.RegisterDimensionsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.tck.TckMod;

import java.nio.file.Path;
import java.util.HashMap;

/** 適合性テストが使うもののうち、1.16 で変わったもの。 */
final class TckVersion {
    /** 画面に、オフハンドと入れ替えるキーがあるか。1.16 から。 */
    static final boolean HAS_OFFHAND_KEY = false;

    private TckVersion() {
    }

    /** 1.15.2 までは、データパックでワールドを足せない。 */
    static void listen(IEventBus modBus) {
        ResourceLocation name = new ResourceLocation(TckMod.MOD_ID, "ores");
        ModDimension ores = ModDimension.withFactory(Ores::new);
        ores.setRegistryName(name);
        modBus.addGenericListener(ModDimension.class, (RegistryEvent.Register<ModDimension> event) -> event.getRegistry().register(ores));
        // 1.15.2 までの Forge は、誰もいないワールドを外すので、残すように頼む
        MinecraftForge.EVENT_BUS.addListener((RegisterDimensionsEvent event) ->
                DimensionManager.keepLoaded(DimensionManager.registerOrGetDimension(name, ores, null, true), true));
    }

    static ServerWorld nether(MinecraftServer server) {
        return server.getWorld(DimensionType.THE_NETHER);
    }

    static ServerWorld overworld(MinecraftServer server) {
        return server.getWorld(DimensionType.OVERWORLD);
    }

    static boolean hasItems(Tag<Item> tag) {
        return !tag.getAllElements().isEmpty();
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
