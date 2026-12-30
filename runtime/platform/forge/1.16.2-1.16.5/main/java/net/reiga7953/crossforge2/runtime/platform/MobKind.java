package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** MOD が定義した 1 種類の生き物。 */
final class MobKind {
    /** 親のコンストラクタが動きや餌を聞く時点では、自分のフィールドはまだ空なので、種類から引く。チャンクを作るスレッドからも読む。 */
    private static final Map<EntityType<?>, MobKind> KINDS = new ConcurrentHashMap<>();

    final MobFactory factory;
    /** ゲームに登録するまでは null。 */
    EntityType<CrossForgeMob> type;

    MobKind(MobFactory factory) {
        this.factory = factory;
    }

    static MobKind of(EntityType<?> type) {
        return KINDS.get(type);
    }

    EntityType<CrossForgeMob> create() {
        // 引数は、データ変換にある名前かの確認にだけ使われる。自分の名前を渡すと、無いというエラーがログに出る
        type = EntityType.Builder.of(CrossForgeMob::new, EntityClassification.CREATURE)
                .sized((float) factory.width(), (float) factory.height()).clientTrackingRange(10).build("chicken");
        KINDS.put(type, this);
        return type;
    }
}
