package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;

import java.util.Set;

/** NBT の値の読み方。1.21.5 で名前が変わった。 */
final class TagValues {
    private TagValues() {
    }

    static Set<String> names(CompoundTag tag) {
        return tag.getAllKeys();
    }

    static long number(NumericTag tag) {
        return tag.getAsLong();
    }

    static String text(StringTag tag) {
        return tag.getAsString();
    }
}
