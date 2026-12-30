package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.WorldDataBackend;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.Optional;
import java.util.function.Function;

/** 持ち主ごとの値を、全部の次元で共有するデータとして保存する。 */
final class PlatformWorldData implements WorldDataBackend {
    @Override
    public Optional<WorldDataCore> find(CrossWorld world, Function<Runnable, WorldDataCore> create) {
        if (world.isClient() || !FMLCommonHandler.instance().getMinecraftServerInstance().isCallingFromMinecraftThread()) {
            return Optional.empty();
        }
        World level = ((PlatformWorld) world).world();
        WorldDataFile file = (WorldDataFile) level.loadData(WorldDataFile.class, WorldDataFile.NAME);
        if (file == null) {
            file = new WorldDataFile(WorldDataFile.NAME);
            level.setData(WorldDataFile.NAME, file);
        }
        return Optional.of(file.core(create));
    }

    @Override
    public String dimension(CrossWorld world) {
        int number = ((PlatformWorld) world).world().provider.getDimension();
        switch (number) {
            case 0:
                return "minecraft:overworld";
            case -1:
                return "minecraft:the_nether";
            case 1:
                return "minecraft:the_end";
            default:
                return "dim/" + number;
        }
    }
}
