package net.reiga7953.crossforge2.spi;

/** crossforge2-runtime-common が実装する、1 種類のブロックエンティティの作り方。 */
public interface BlockEntityFactory {
    /** ブロックエンティティの実体ごとに 1 回だけ呼ぶ。中で host のメソッドは呼ばない。 */
    BlockEntityCore create(BlockEntityHost host);

    /**
     * 毎 tick の {@link BlockEntityCore#serverTick()} が要るか。
     * false でも、置いたか {@link BlockEntityCore#load} したあとの最初のサーバーの tick には 1 回呼ぶ。
     */
    boolean ticks();

    /** レッドストーンの信号を出すことがあるか。false なら、{@link BlockEntityCore#redstoneOutput} を呼ばなくてよい。 */
    boolean emitsRedstone();

    /** 光線を出すことがあるか。true の種類にだけ、{@link BlockEntityCore#beams} の描画を登録する。{@code render.beam} を提供する backend だけが使う。 */
    boolean hasBeams();
}
