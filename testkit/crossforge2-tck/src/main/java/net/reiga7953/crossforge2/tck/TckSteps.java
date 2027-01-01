package net.reiga7953.crossforge2.tck;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** tick をまたぐ手順。足した順に、1 つが終わってから次に進む。 */
public final class TckSteps {
    private static final int LIMIT = 600;
    /** 遅れているサーバーは、600 tick を数秒で進める。チャンクの生成は別のスレッドなので、時間でも待つ。 */
    private static final long LIMIT_NANOS = 60_000_000_000L;

    private final Deque<BooleanSupplier> steps = new ArrayDeque<>();
    private final Consumer<Runnable> ping;
    private int waited;
    private long since = System.nanoTime();

    public TckSteps() {
        this(null);
    }

    /** @param ping クライアントの手順で、サーバーに返事を求め、届いたら渡した処理を呼ぶもの */
    TckSteps(Consumer<Runnable> ping) {
        this.ping = ping;
    }

    public void then(Runnable action) {
        steps.add(() -> {
            action.run();
            return true;
        });
    }

    /** クライアントの手順では、遅れているサーバーが、それまでに送ったものを処理して結果を送り返すまでも待つ。 */
    public void ticks(int count) {
        int[] left = {count};
        // 止まっていたクライアントは、遅れた分の tick をまとめて進める。サーバーも同じ数だけ進むように、時間でも待つ
        steps.add(() -> left[0]-- <= 0 && (ping == null || System.nanoTime() - since >= count * 50_000_000L));
        // 1 往復には 1 tick 以上かかる。3 往復すれば、その間に、サーバーの tick が初めから終わりまで 1 回は入る
        for (int i = 0; ping != null && i < 3; i++) {
            boolean[] answered = {false};
            then(() -> ping.accept(() -> answered[0] = true));
            until("サーバーの返事", () -> answered[0]);
        }
    }

    public void until(String what, BooleanSupplier condition) {
        steps.add(() -> {
            if (waited > LIMIT && System.nanoTime() - since > LIMIT_NANOS) {
                throw new IllegalStateException(LIMIT + " tick 待っても進みません: " + what);
            }
            return condition.getAsBoolean();
        });
    }

    /** サーバーの手順ならサーバーの、クライアントの手順ならクライアントの tick の終わりに呼ぶ。 @return すべて終わったら true */
    public boolean tick() {
        waited++;
        while (!steps.isEmpty()) {
            if (!steps.peek().getAsBoolean()) {
                return false;
            }
            steps.remove();
            waited = 0;
            since = System.nanoTime();
        }
        return true;
    }
}
