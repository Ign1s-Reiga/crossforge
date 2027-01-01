package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.item.CrossItemStack;

/** 名前の付いた値を書く先。NBT の複合タグなど。 */
public interface SaveWriter {
    void putLong(String name, long value);

    void putString(String name, String value);

    /** その版の ItemStack の形で書く。 */
    void putStack(String name, CrossItemStack stack);

    SaveWriter child(String name);

    /** source の内容をすべて、読めない値も含めてそのまま書く。 */
    void copy(SaveReader source);
}
