package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.function.Function;

/** 保存の 1 つのファイル。中身の形は共通部が決める。 */
final class WorldDataFile extends SavedData {
    /** ゲームは、これを鍵にして開いたデータを覚える。 */
    private static SavedDataType<WorldDataFile> type;

    final WorldDataCore core;

    private WorldDataFile(Function<Runnable, WorldDataCore> create) {
        core = create.apply(this::setDirty);
    }

    /** 版を上げたときの変換は要らないので、種類は、中身を変えないコマンドの保存と同じにする。 */
    static WorldDataFile open(ServerLevel overworld, Function<Runnable, WorldDataCore> create) {
        if (type == null) {
            type = new SavedDataType<>(WorldDataName.OWNERS, () -> new WorldDataFile(create), CompoundTag.CODEC.xmap(tag -> {
                WorldDataFile file = new WorldDataFile(create);
                WorldDataTag.load(file.core, tag);
                return file;
            }, file -> WorldDataTag.save(file.core)), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        }
        return overworld.getDataStorage().computeIfAbsent(type);
    }
}
