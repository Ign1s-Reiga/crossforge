package net.reiga7953.crossforge2.api.mob;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;

/** 独自の生き物の API の入口。{@code ctx.module(Mobs.class)} で取得する。 */
public interface Mobs {
    /**
     * 生き物を登録する。{@code ModInitializer.onInitialize} の中で呼ぶ。動物として扱われ、餌、繁殖、子の成長はバニラと同じ。
     *
     * @param path モデルの JSON（{@code crossforge/entity_models/<path>.json}）と同じ名前
     */
    @Requires("mob.register")
    Handle<CrossMobType> mob(String path, MobDef def);

    /** CrossForge で作った生き物なら、中身を扱う窓口を返す。死んだもの、消えたもの、クライアント側では空。 */
    @Requires("mob.register")
    Optional<CrossMob> of(CrossLiving living);

    /**
     * ワールドに出す。サーバー側で呼ぶ。
     *
     * @param feet 足元の位置
     * @param init ワールドに入る前に 1 回呼ぶ処理。段はここで決める。{@link MobDef#onSpawn} は呼ばれない。体が入るかは、このあとで調べるので、false を返すときにも呼ばれることがある
     * @return 出したら true。読み込まれていない場所、ワールドの外、体が入らない場所、クライアント側では、何も出さず false
     */
    @Requires("mob.register")
    boolean spawn(CrossWorld world, CrossMobType type, Position feet, MobHandler init);
}
