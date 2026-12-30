package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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

    static WorldDataFile open(ServerLevel overworld, Function<Runnable, WorldDataCore> create) {
        return overworld.getDataStorage().computeIfAbsent(tag -> {
            WorldDataFile file = new WorldDataFile(create);
            file.core.load(new SavedTag.Reader(tag));
            return file;
        }, () -> new WorldDataFile(create), NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        core.save(new SavedTag.Writer(tag));
        return tag;
    }
}
