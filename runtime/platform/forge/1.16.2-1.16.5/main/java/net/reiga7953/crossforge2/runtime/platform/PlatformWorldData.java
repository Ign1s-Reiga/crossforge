package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.WorldSavedData;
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
        return server == null || !server.isSameThread() ? Optional.empty()
                : Optional.of(server.overworld().getDataStorage().computeIfAbsent(() -> new File(create), NAME).core);
    }

    @Override
    public String dimension(CrossWorld world) {
        return ((PlatformWorld) world).level().dimension().location().toString();
    }

    /** 保存の 1 つのファイル。中身の形は共通部が決める。 */
    private static final class File extends WorldSavedData {
        private final WorldDataCore core;

        File(Function<Runnable, WorldDataCore> create) {
            super(NAME);
            core = create.apply(this::setDirty);
        }

        @Override
        public void load(CompoundNBT tag) {
            core.load(new SavedTag.Reader(tag));
        }

        @Override
        public CompoundNBT save(CompoundNBT tag) {
            core.save(new SavedTag.Writer(tag));
            return tag;
        }
    }
}
