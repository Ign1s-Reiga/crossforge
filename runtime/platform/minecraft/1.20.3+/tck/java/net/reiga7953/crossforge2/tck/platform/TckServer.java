package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.nio.file.Path;
import java.util.stream.Stream;

/** {@link PlatformTckHost} と {@link PlatformTckWorld} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckServer {
    private TckServer() {
    }

    /** 1.21.2 からは、ID が ResourceKey になる。 */
    static Stream<String> recipes(MinecraftServer server) {
        return server.getRecipeManager().getRecipes().stream().map(recipe -> recipe.id().toString().replaceAll("^ResourceKey\\[.* / |]$", ""));
    }

    static void fastForward(MinecraftServer server, int ticks) {
        server.tickRateManager().requestGameToSprint(ticks);
    }

    static void write(CompoundTag tag, String file) throws IOException {
        NbtIo.writeCompressed(tag, Path.of(file));
    }

    static CompoundTag read(String file) throws IOException {
        return NbtIo.readCompressed(Path.of(file), NbtAccounter.unlimitedHeap());
    }
}
