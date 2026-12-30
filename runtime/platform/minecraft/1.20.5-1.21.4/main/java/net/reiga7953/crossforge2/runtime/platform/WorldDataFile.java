package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.function.Function;

/** 保存の 1 つのファイル。中身の形は共通部が決める。 */
final class WorldDataFile extends SavedData {
    private static final String NAME = "crossforge2_owners";

    final WorldDataCore core;

    private WorldDataFile(Function<Runnable, WorldDataCore> create) {
        core = create.apply(this::setDirty);
    }

    /** 版を上げたときの変換は要らない。種類を null にできないローダーもありうるので、中身を変えないコマンドの保存と同じにする。 */
    static WorldDataFile open(ServerLevel overworld, Function<Runnable, WorldDataCore> create) {
        return overworld.getDataStorage().computeIfAbsent(new Factory<>(() -> new WorldDataFile(create), (tag, registries) -> {
            WorldDataFile file = new WorldDataFile(create);
            file.core.load(new SavedTag.Reader(tag, registries));
            return file;
        }, DataFixTypes.SAVED_DATA_COMMAND_STORAGE), NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        core.save(new SavedTag.Writer(tag, registries));
        return tag;
    }
}
