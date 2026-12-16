package dev.crossforge.api.item;

/**
 * ItemStack に保存できる値の型。両ターゲットで同じ意味を持つ型だけを載せる。
 */
public final class DataType<T> {
    public static final DataType<Integer> INT = new DataType<>("int", Integer.class);
    public static final DataType<String> STRING = new DataType<>("string", String.class);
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
