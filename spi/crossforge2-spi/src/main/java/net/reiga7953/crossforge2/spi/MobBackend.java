package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;

import java.util.Optional;
import java.util.function.Consumer;

/** 独自の生き物。バニラの動物を継承した 1 つのクラスで作り、種類の違いは {@link MobFactory} から読む。中身は crossforge2-runtime-common が持つ。 */
public interface MobBackend {
    /** 登録が締め切られる前に呼ばれる。 */
    void register(Id id, MobFactory factory);

    /** {@link #register} で作った種類の、サーバー側の実体なら、その中身。 */
    Optional<MobCore> core(EntityBackend.LivingHost living);

    /**
     * ワールドに出す。サーバー側のワールドだけで呼ばれる。
     *
     * @param type {@link #register} に渡した ID
     * @param init ワールドに入れる直前に 1 回呼ぶ
     * @return 読み込まれていない場所、ワールドの外、体が入らない場所なら、init を呼ばずに false
     */
    boolean spawn(CrossWorld world, Id type, Position feet, Consumer<MobCore> init);
}
