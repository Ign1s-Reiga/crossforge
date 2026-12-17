package net.reiga7953.crossforge.api;

import java.util.Optional;

/**
 * 初期化時に MOD へ渡される文脈。
 */
public interface ModContext {
    String modId();

    Target target();

    /** 物理的な実行側。論理側（ワールドがクライアント側かどうか）は各イベントの文脈で判定する。 */
    @Requires("core.side")
    Side physicalSide();

    Capabilities capabilities();

    /**
     * 機能モジュールの入口を取得する。例: {@code ctx.module(Registrar.class)}。
     * core は個々の機能モジュールを知らないので、新しいモジュールを足しても core は変わらない。
     *
     * @throws IllegalStateException このターゲットのランタイムがそのモジュールを提供していない場合
     */
    <M> M module(Class<M> moduleApi);

    /** ターゲット固有実装の取得（設計書 14 章）。実装が無いターゲットでは空になる。 */
    <S> Optional<S> service(Class<S> type);
}
