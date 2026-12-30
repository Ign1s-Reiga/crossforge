package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.monster.IMob;
import net.reiga7953.crossforge2.spi.EquipmentCore;

import java.util.ArrayList;
import java.util.List;

/** ワールドに入った敵。装備を付けるのが入れたあとになることもあるので、その tick の終わりまでためる。サーバーのスレッドだけが使う。 */
final class SpawnedMobs {
    /** 済んだ印。敵と一緒に保存される。 */
    private static final String MARK = "crossforge2:spawned";

    private List<MobEntity> joined = new ArrayList<>();

    void joined(Entity entity) {
        if (entity instanceof MobEntity && entity instanceof IMob && !entity.world.isRemote() && !LoaderHooks.persistentData(entity).contains(MARK)) {
            joined.add((MobEntity) entity);
        }
    }

    void tickEnd(EquipmentCore core) {
        if (joined.isEmpty()) {
            return;
        }
        List<MobEntity> now = joined;
        // 処理の中で湧いた敵は、次の tick に回す
        joined = new ArrayList<>();
        for (MobEntity mob : now) {
            if (mob.isAlive() && !LoaderHooks.persistentData(mob).contains(MARK)) {
                LoaderHooks.persistentData(mob).putBoolean(MARK, true);
                core.spawn(PlatformEntities.host(mob), new PlatformWorld(mob.world), new EquipmentActions.Spawn(mob));
            }
        }
    }
}
