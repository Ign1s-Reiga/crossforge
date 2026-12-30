package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.server.MinecraftServer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.WorldDataBackend;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.Optional;
import java.util.function.Function;

/** 持ち主ごとの値を、オーバーワールドのデータとして保存する。 */
final class PlatformWorldData implements WorldDataBackend {
    @Override
    public Optional<WorldDataCore> find(CrossWorld world, Function<Runnable, WorldDataCore> create) {
        MinecraftServer server = world.isClient() ? null : ((PlatformWorld) world).level().getServer();
        return server == null || !server.isSameThread() ? Optional.empty() : Optional.of(WorldDataFile.open(server.overworld(), create).core);
    }

    @Override
    public String dimension(CrossWorld world) {
        return Locations.id(((PlatformWorld) world).level().dimension()).toString();
    }
}
