package net.reiga7953.crossforge.generator;

import java.io.IOException;

/**
 * 1 種類の生成物を作る規則。ターゲットは {@link TargetProfile} でこれを組み合わせる。
 * 似たターゲットどうしは同じ規則を使い回し、違う部分だけを差し替える。
 */
@FunctionalInterface
interface Generator {
    void generate(Generation gen) throws IOException;
}
