package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraft.world.storage.WorldSavedDataStorage;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.WorldDataBackend;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.Optional;
import java.util.function.Function;

/** 持ち主ごとの値を、オーバーワールドのデータとして保存する。 */
final class PlatformWorldData implements WorldDataBackend {
    private static final String NAME = "crossforge2_owners";

    @Override
    public Optional<WorldDataCore> find(CrossWorld world, Function<Runnable, WorldDataCore> create) {
        MinecraftServer server = world.isClient() ? null : ((PlatformWorld) world).level().getServer();
        if (server == null || !server.isCallingFromMinecraftThread()) {
            return Optional.empty();
        }
        WorldSavedDataStorage storage = server.getWorld(DimensionType.OVERWORLD).getMapStorage();
        File file = storage.func_212426_a(DimensionType.OVERWORLD, name -> new File(create), NAME);
        if (file == null) {
            file = new File(create);
        }
        // 読み込みに失敗したものは、返るだけで記録されない
        storage.func_212424_a(DimensionType.OVERWORLD, NAME, file);
        return Optional.of(file.core);
    }

    @Override
    public String dimension(CrossWorld world) {
        return DimensionType.func_212678_a(((PlatformWorld) world).level().getDimension().getType()).toString();
    }

    /** 保存の 1 つのファイル。中身の形は共通部が決める。 */
    private static final class File extends WorldSavedData {
        private final WorldDataCore core;

        File(Function<Runnable, WorldDataCore> create) {
            super(NAME);
            core = create.apply(this::markDirty);
        }

        @Override
        public void read(NBTTagCompound tag) {
            core.load(new SavedTag.Reader(tag));
        }

        @Override
        public NBTTagCompound write(NBTTagCompound tag) {
            core.save(new SavedTag.Writer(tag));
            return tag;
        }
    }
}
