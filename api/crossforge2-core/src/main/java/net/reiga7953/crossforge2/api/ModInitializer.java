package net.reiga7953.crossforge2.api;

/**
 * MOD の入口。crossforge.toml の entrypoint に指定したクラスが実装する。
 */
@FunctionalInterface
public interface ModInitializer {
    /** レジストリ確定前に 1 回だけ呼ばれる。登録と購読はここで行う。 */
    @Requires("core.entrypoint")
    void onInitialize(ModContext ctx);
}
