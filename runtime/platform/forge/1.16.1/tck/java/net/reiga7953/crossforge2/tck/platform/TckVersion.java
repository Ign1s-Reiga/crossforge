package net.reiga7953.crossforge2.tck.platform;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.item.Item;
import net.minecraft.server.IDynamicRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.ITag;
import net.minecraft.util.Direction;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.SimpleRegistry;
import net.minecraft.util.registry.WorldSettingsImport;
import net.minecraft.world.Dimension;
import net.minecraft.world.World;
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
    /** 画面に、オフハンドと入れ替えるキーがあるか。1.16 から。 */
    static final boolean HAS_OFFHAND_KEY = true;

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
        SimpleRegistry<Dimension> dimensions = server.func_240793_aU_().func_230418_z_().func_236224_e_();
        RegistryKey<Dimension> name = RegistryKey.func_240903_a_(Registry.field_239700_af_, new ResourceLocation("crossforge2_tck", "ores"));
        if (dimensions.func_230516_a_(name) != null) {
            return;
        }
        try (Reader json = new InputStreamReader(TckVersion.class.getResourceAsStream("/data/crossforge2_tck/dimension/ores.json"), StandardCharsets.UTF_8)) {
            Dimension ores = Dimension.field_236052_a_.codec().parse(WorldSettingsImport.func_240876_a_(JsonOps.INSTANCE,
                    server.getDataPackRegistries().func_240970_h_(), IDynamicRegistries.func_239770_b_()), new JsonParser().parse(json)).getOrThrow(false, error -> { });
            dimensions.register(name, ores);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ServerWorld nether(MinecraftServer server) {
        return server.getWorld(World.field_234919_h_);
    }

    static ServerWorld overworld(MinecraftServer server) {
        return server.func_241755_D_();
    }

    static boolean hasItems(ITag<Item> tag) {
        return !tag.func_230236_b_().isEmpty();
    }

    static String dimension(ServerWorld level) {
        return level.func_234923_W_().func_240901_a_().toString();
    }

    static Path dataPacks(MinecraftServer server) {
        return server.func_240776_a_(FolderName.field_237251_g_);
    }

    static double[] attack(LivingEntity player) {
        return new double[] {player.func_233637_b_(Attributes.field_233823_f_), player.func_233637_b_(Attributes.field_233825_h_)};
    }

    /** 順に、最大の体力、防御、動く速さ。 */
    static double[] body(LivingEntity player) {
        return new double[] {player.func_233637_b_(Attributes.field_233818_a_), player.func_233637_b_(Attributes.field_233826_i_),
                player.func_233637_b_(Attributes.field_233821_d_)};
    }

    static void setOnGround(Entity entity) {
        entity.func_230245_c_(true);
    }

    static BlockRayTraceResult hit(BlockPos pos, Direction side) {
        return new BlockRayTraceResult(new Vector3d(pos.getX() + 0.5 + side.getXOffset() * 0.5, pos.getY() + 0.5 + side.getYOffset() * 0.5,
                pos.getZ() + 0.5 + side.getZOffset() * 0.5), side, pos, false);
    }
}
