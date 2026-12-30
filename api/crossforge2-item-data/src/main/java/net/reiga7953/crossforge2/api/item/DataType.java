package net.reiga7953.crossforge2.api.item;

import net.reiga7953.crossforge2.api.Requires;

/**
 * ItemStack、プレイヤー、ブロックエンティティに保存できる値の型。すべてのターゲットで同じ意味を持つ型だけを載せる。
 */
public final class DataType<T> {
    @Requires("itemdata.int")
    public static final DataType<Integer> INT = new DataType<>("int", Integer.class);
    @Requires("itemdata.long")
    public static final DataType<Long> LONG = new DataType<>("long", Long.class);
    /** UTF-8 で 32767 バイトまで。それより長い値は、両ターゲットで安全に保存と同期ができない。 */
    @Requires("itemdata.string")
    public static final DataType<String> STRING = new DataType<>("string", String.class);
    @Requires("itemdata.bool")
    public static final DataType<Boolean> BOOL = new DataType<>("bool", Boolean.class);

    private final String name;
    private final Class<T> javaType;

    private DataType(String name, Class<T> javaType) {
        this.name = name;
        this.javaType = javaType;
    }

    public String name() {
        return name;
    }

    public Class<T> javaType() {
        return javaType;
    }

    @Override
    public String toString() {
        return name;
    }
}
