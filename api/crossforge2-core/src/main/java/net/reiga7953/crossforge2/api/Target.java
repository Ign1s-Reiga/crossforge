package net.reiga7953.crossforge2.api;

/**
 * ビルドと実行の対象。例: forge-1.19.2、neoforge-26.2。
 * 列挙にしないのは、API を変えずにターゲットを追加できるようにするため。
 *
 * @param loader           ローダーの名前。例: {@code neoforge}
 * @param minecraftVersion Minecraft のバージョン。例: {@code 26.2}
 */
public record Target(String loader, String minecraftVersion) {
    public static final Target FORGE_1_19_2 = new Target("forge", "1.19.2");
    public static final Target FORGE_1_19_4 = new Target("forge", "1.19.4");
    public static final Target NEOFORGE_1_21_1 = new Target("neoforge", "1.21.1");
    public static final Target NEOFORGE_26_2 = new Target("neoforge", "26.2");

    /** @throws IllegalArgumentException どちらかが空の場合 */
    public Target {
        if (loader == null || loader.isEmpty() || minecraftVersion == null || minecraftVersion.isEmpty()) {
            throw new IllegalArgumentException("ローダー名と Minecraft のバージョンは必須です");
        }
    }

    public static Target of(String loader, String minecraftVersion) {
        return new Target(loader, minecraftVersion);
    }

    /** "neoforge-26.2" の形式。crossforge.toml のターゲット名と一致する。 */
    public String id() {
        return loader + "-" + minecraftVersion;
    }

    @Override
    public String toString() {
        return id();
    }
}
