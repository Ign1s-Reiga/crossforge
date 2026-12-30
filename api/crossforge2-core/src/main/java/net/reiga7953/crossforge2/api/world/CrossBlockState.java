package net.reiga7953.crossforge2.api.world;

import net.reiga7953.crossforge2.api.Id;

import java.util.Optional;

/** ブロックと、その状態の値。ワールドへの窓口ではなく変わらない値なので、保持してよい。 */
public interface CrossBlockState {
    /** ブロックの ID。 */
    Id block();

    /** @throws IllegalArgumentException このブロックの定義に無い項目を渡した場合 */
    <T> T get(BlockProperty<T> property);

    /**
     * 1 項目だけを変えた、別の状態。元の状態は変わらない。
     *
     * @throws IllegalArgumentException このブロックの定義に無い項目か、項目の範囲に無い値を渡した場合
     */
    <T> CrossBlockState with(BlockProperty<T> property, T value);

    /** 名前で読んだ値。バニラとほかの MOD のブロックにも使える。例: {@code "north"}、{@code "true"}、{@code "3"}。無ければ空。 */
    Optional<String> value(String property);
}
