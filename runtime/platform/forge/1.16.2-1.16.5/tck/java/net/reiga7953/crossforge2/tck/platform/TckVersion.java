package net.reiga7953.crossforge2.tck.platform;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Direction;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.SimpleRegistry;
import net.minecraft.util.registry.WorldSettingsImport;
import net.minecraft.world.Dimension;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.FolderName;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** 適合性テストが使うもののうち、1.16 で変わったもの。 */
final class TckVersion {
    private TckVersion() {
    }

    /**
     * 鉱石のワールドは、データパックの data/crossforge2_tck/dimension/ores.json。1.16.3 までの Forge は、新しいワールドの
     * 初めの起動のときに読まないので、ワールドを作る前に同じファイルから足す。
     */
    static void listen(IEventBus modBus) {
        MinecraftForge.EVENT_BUS.addListener((FMLServerAboutToStartEvent event) -> addOres(event.getServer()));
    }

    private static void addOres(MinecraftServer server) {
        SimpleRegistry<Dimension> dimensions = server.getWorldData().worldGenSettings().dimensions();
        RegistryKey<Dimension> name = RegistryKey.create(Registry.LEVEL_STEM_REGISTRY, new ResourceLocation("crossforge2_tck", "ores"));
        if (dimensions.get(name) != null) {
            return;
        }
        try (Reader json = new InputStreamReader(TckVersion.class.getResourceAsStream("/data/crossforge2_tck/dimension/ores.json"), StandardCharsets.UTF_8)) {
            Dimension ores = Dimension.CODEC.parse(WorldSettingsImport.create(JsonOps.INSTANCE, server.getDataPackRegistries().getResourceManager(),
                    (DynamicRegistries.Impl) server.registryAccess()), new JsonParser().parse(json)).getOrThrow(false, error -> { });
            dimensions.register(name, ores, Lifecycle.experimental());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ServerWorld overworld(MinecraftServer server) {
        return server.overworld();
    }

    static String dimension(ServerWorld level) {
        return level.dimension().location().toString();
    }

    static Path dataPacks(MinecraftServer server) {
        return server.getWorldPath(FolderName.DATAPACK_DIR);
    }

    static void setOnGround(Entity entity) {
        entity.setOnGround(true);
    }

    static BlockRayTraceResult hit(BlockPos pos, Direction side) {
        return new BlockRayTraceResult(new Vector3d(pos.getX() + 0.5 + side.getStepX() * 0.5, pos.getY() + 0.5 + side.getStepY() * 0.5,
                pos.getZ() + 0.5 + side.getStepZ() * 0.5), side, pos, false);
    }
}
