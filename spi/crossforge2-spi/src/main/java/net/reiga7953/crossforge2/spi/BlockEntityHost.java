package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.Optional;

/** backend のブロックエンティティが実装する。 */
public interface BlockEntityHost {
    CrossWorld world();

    BlockPosition position();

    CrossBlockState state();

    /** 中身が変わった。保存の対象にする。 */
    void markChanged();

    /** 面ごとの扱いが変わった。ほかの MOD が持つ、口の覚え書きを捨てさせる。 */
    void portsChanged();

    /**
     * 隣に出す信号が変わった。隣のブロックに知らせる。{@code blockentity.redstone-output} を提供する backend だけが実装する。
     */
    default void redstoneChanged() {
    }

    /**
     * {@link BlockEntityCore#saveSynced} の内容を、このチャンクを見ているクライアントに送る。何度呼んでも、送るのは tick の終わりに 1 回だけにする。
     * {@code blockentity.sync} を提供する backend だけが実装する。
     */
    default void sendToClients() {
    }

    /**
     * side の方向の隣にある、ほかのブロックの口。無ければ空。返す口では、insert と extract がその場で確定する。
     * committed は何もしなくてよい。
     */
    Optional<SlotPort> itemPort(Direction side);

    /**
     * side の方向の隣にある、ほかのブロックのエネルギーの口。無ければ空。確定のしかたは {@link #itemPort} と同じ。
     * {@code transfer.energy} を提供する backend だけが実装する。
     */
    default Optional<AmountPort> energyPort(Direction side) {
        return Optional.empty();
    }

    /** side の方向の隣にある、ほかのブロックの液体の口。{@code transfer.fluid} を提供する backend だけが実装する。ほかは {@link #energyPort} と同じ。 */
    default Optional<TankPort> fluidPort(Direction side) {
        return Optional.empty();
    }

    /**
     * 手に持っているバケツを 1 個使い、result に替える。バニラの大釜と同じ決まりで、持ちきれなければ落とし、クリエイティブモードでは減らさない。
     * {@code transfer.fluid} を提供する backend だけが呼ばれる。提供するなら必ず実装する。
     */
    default void exchange(CrossPlayer player, Hand hand, CrossItemStack result) {
        throw new UnsupportedOperationException();
    }

    /** ブロックの場所にアイテムを落とす。1 つの枠に収まる数で渡す。 */
    void drop(CrossItemStack stack);

    /** プレイヤーの持ち物に入れる。渡したスタックは変えない。落とすことはしない。 */
    int give(CrossPlayer player, CrossItemStack stack);
}
