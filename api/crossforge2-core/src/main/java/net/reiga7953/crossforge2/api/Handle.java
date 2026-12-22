package net.reiga7953.crossforge2.api;

/**
 * 登録した要素への遅延ハンドル。実体がいつ作られるかは backend が決める。
 */
public interface Handle<T> {
    Id id();

    /** 実体が確定済みかどうか。 */
    boolean isBound();

    /**
     * @throws IllegalStateException 実体がまだ確定していない場合
     */
    T get();
}
