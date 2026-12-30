package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.entity.LivingKind;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 生き物と、落ちているアイテム。範囲の判定、並べ替え、減った体力の計算、アイテムの移し方は crossforge2-runtime-common が持つ。 */
public interface EntityBackend {
    /**
     * 中心のブロックから radius ブロック以内にいる、プレイヤーと自分で動く生き物。並べなくてよく、範囲の外のものが混じってもよい。
     * 防具立て、観戦モードのプレイヤー、死んだものは入れない。サーバー側のワールドだけで呼ばれる。読み込みは起こさない。
     */
    List<LivingHost> living(CrossWorld world, BlockPosition center, int radius);

    /** 同じ範囲の、いま拾えるアイテム。拾えるまでの待ち時間が残っているものは入れない。 */
    List<DroppedItemHost> droppedItems(CrossWorld world, BlockPosition center, int radius);

    LivingHost living(CrossPlayer player);

    interface LivingHost {
        UUID uuid();

        LivingKind kind();

        /** ゲームに登録された種類の名前。{@code cf:} に直すのは共通部。 */
        Id typeId();

        /** 足元の位置。 */
        Position position();

        /** 死んだか、ワールドから取り除かれていれば 0。 */
        float health();

        float maxHealth();

        /** 鎧で減らない、加害者の無いダメージ。クライアント側では何もしない。 */
        void damage(float amount);

        // ここから下は、entity.effect を提供する backend だけが呼ばれる。引数は検査済みで、生きているものにだけ呼ぶ。クライアント側では何もしない

        default void heal(float amount) {
            throw new UnsupportedOperationException();
        }

        /** @param amplifier 強さ。0 がバニラの I。粒子とアイコンはバニラと同じく出す */
        default void addEffect(Id effect, int ticks, int amplifier) {
            throw new UnsupportedOperationException();
        }

        /** 最後にこの生き物を傷つけた生き物。バニラが忘れるまで返し、死んでいてもよい。クライアント側では空 */
        Optional<LivingHost> attacker();

        /** 燃やす。クライアント側では何もしない */
        void ignite(int seconds);
    }

    /** 個数を変えても、{@link #remove} を呼ぶまで実体は消さない。 */
    interface DroppedItemHost {
        UUID uuid();

        Position position();

        /** ワールドに残っているか。拾われたあとも、実体の持つスタックは残る版がある。 */
        boolean exists();

        /** 中身。写しでなくてよい。 */
        CrossItemStack stack();

        /** 中身を差し替える。空のこともある。 */
        void setStack(CrossItemStack stack);

        void remove();

        /** 同じ場所に、別のアイテムとして落とす。 */
        void drop(CrossItemStack stack);
    }
}
