package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.MobBackend;
import net.reiga7953.crossforge2.spi.MobCore;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** 独自の生き物。ゲームへの登録は {@link MobSupport} がする。 */
final class PlatformMobs implements MobBackend {
    final Map<Id, MobKind> kinds = new LinkedHashMap<>();

    @Override
    public void register(Id id, MobFactory factory) {
        kinds.put(id, new MobKind(factory));
    }

    @Override
    public Optional<MobCore> core(EntityBackend.LivingHost living) {
        return PlatformEntities.entity(living) instanceof CrossForgeMob mob && !Levels.of(mob).isClientSide() ? Optional.of(mob.core) : Optional.empty();
    }

    @Override
    public boolean spawn(CrossWorld world, Id type, Position feet, Consumer<MobCore> init) {
        Level level = ((PlatformWorld) world).level();
        CrossForgeMob mob = VersionedMob.create(kinds.get(type).type, level);
        if (mob == null) {
            return false;
        }
        mob.setPos(feet.x(), feet.y(), feet.z());
        // 体の大きさは、段で変わる
        init.accept(mob.core);
        AABB body = mob.getBoundingBox();
        if (!PlayerActions.fits(level, mob, body)) {
            return false;
        }
        return level.addFreshEntity(mob);
    }
}
