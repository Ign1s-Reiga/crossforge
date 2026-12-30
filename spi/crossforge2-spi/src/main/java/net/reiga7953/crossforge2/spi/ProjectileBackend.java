package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * まっすぐ飛ぶ弾。ゲームに登録する実体は {@code crossforge2:projectile} の 1 種類だけで、どの弾かは {@link Core} が保存する。
 * 実体を作ったら、{@code CrossForgeRuntime.projectile} で中身を作る。
 */
public interface ProjectileBackend {
    /**
     * ワールドに出す。サーバー側のワールドだけで呼ばれる。
     *
     * @param ticks この tick だけ飛んだ先までのチャンクが、全部動いていなければ、init を呼ばずに false を返す
     * @param init  ワールドに入れる直前に 1 回呼ぶ。{@link Core#kind} は、このあとで決まる
     */
    boolean launch(CrossWorld world, Position from, double x, double y, double z, int ticks, Consumer<Core> init);

    /** 弾 1 つの実体。backend が作る。 */
    interface Host {
        CrossWorld world();

        /** 次の tick の場所のチャンクが動いているか。 */
        boolean canAdvance();

        /** 次の tick の場所までの間で、体がぶつかる形に初めに当たるブロック。液体は見ない。 */
        Optional<BlockHit> clip();

        void advance();

        void remove();
    }

    /** 弾 1 つの中身。共通部が作る。 */
    interface Core {
        /** 弾の種類。クライアントに送り、姿を選ぶのに使う。決まっていなければ空の文字列。 */
        String kind();

        void load(SaveReader in);

        void save(SaveWriter out);

        void serverTick();
    }
}
