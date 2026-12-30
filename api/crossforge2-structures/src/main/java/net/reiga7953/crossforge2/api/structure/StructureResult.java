package net.reiga7953.crossforge2.api.structure;

import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@link StructurePattern#check} の結果。
 *
 * @param mismatch  {@link Status#BROKEN} のとき、初めに見つかった違う場所。部品の数だけが合わないときは空
 * @param positions {@link Status#FORMED} のとき、記号ごとの座標。図に書いた順。{@link BlockMatch#any()} の記号は入らない。ほかのときは空
 */
public record StructureResult(Status status, Optional<BlockPosition> mismatch, Map<Character, List<BlockPosition>> positions) {
    public enum Status {
        /** 組み上がっている。 */
        FORMED,
        /** 違うブロックがあるか、部品の数が合わない。 */
        BROKEN,
        /** 違うブロックは見つからないが、読み込まれていない場所がある。前の結果を保って、あとで調べ直す。 */
        UNKNOWN
    }
}
