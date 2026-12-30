package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.reiga7953.crossforge2.spi.WorldDataCore;

/** {@link WorldDataFile} の中身と NBT の行き来。数と文字だけなので、レジストリは要らない。1.21.6 で、書く相手の型が変わった。 */
final class WorldDataTag {
    private WorldDataTag() {
    }

    static void load(WorldDataCore core, CompoundTag tag) {
        core.load(new SavedTag.Reader(tag, RegistryAccess.EMPTY));
    }

    static CompoundTag save(WorldDataCore core) {
        CompoundTag tag = new CompoundTag();
        core.save(new SavedTag.Writer(tag, RegistryAccess.EMPTY));
        return tag;
    }
}
