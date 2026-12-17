package net.reiga7953.crossforge.api;

/**
 * ビルドと実行の対象。例: forge-1.12.2、neoforge-26.2。
 * 列挙にしないのは、API を変えずにターゲットを追加できるようにするため。
 */
public final class Target {
    public static final Target FORGE_1_12_2 = new Target("forge", "1.12.2");
    public static final Target NEOFORGE_26_2 = new Target("neoforge", "26.2");

    private final String loader;
    private final String minecraftVersion;

    private Target(String loader, String minecraftVersion) {
        this.loader = loader;
        this.minecraftVersion = minecraftVersion;
    }

    public static Target of(String loader, String minecraftVersion) {
        if (loader == null || loader.isEmpty() || minecraftVersion == null || minecraftVersion.isEmpty()) {
            throw new IllegalArgumentException("ローダー名と Minecraft のバージョンは必須です");
        }
        return new Target(loader, minecraftVersion);
    }

    public String loader() {
        return loader;
    }

    public String minecraftVersion() {
        return minecraftVersion;
    }

    /** "forge-1.12.2" の形式。crossforge.toml のターゲット名と一致する。 */
    public String id() {
        return loader + "-" + minecraftVersion;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Target && id().equals(((Target) other).id());
    }

    @Override
    public int hashCode() {
        return id().hashCode();
    }

    @Override
    public String toString() {
        return id();
    }
}
