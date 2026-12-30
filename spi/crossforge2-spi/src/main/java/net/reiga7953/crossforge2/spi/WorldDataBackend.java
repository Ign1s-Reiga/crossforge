package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;
import java.util.function.Function;

/** ワールドの保存に 1 つだけ置く、持ち主ごとの値とチャンクごとの値の置き場所。 */
public interface WorldDataBackend {
    /**
     * このワールドのある保存の中身。まだ読んでいなければ create で作り、保存があれば {@link WorldDataCore#load} に渡す。
     *
     * @param create 変わったときに呼ぶ処理を受け取る。backend は、呼ばれたら次の保存の対象にする
     * @return サーバー側のワールドでないか、サーバーのメインスレッドの外なら空
     */
    Optional<WorldDataCore> find(CrossWorld world, Function<Runnable, WorldDataCore> create);

    /** ワールドの次元の名前。保存に使うので、版が変わっても同じ文字列を返す。例: {@code minecraft:overworld} */
    String dimension(CrossWorld world);
}
