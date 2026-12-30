package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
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
        LivingEntity entity = PlatformEntities.entity(living);
        return entity instanceof CrossForgeMob && !entity.level.isClientSide() ? Optional.of(((CrossForgeMob) entity).core) : Optional.empty();
    }

    @Override
    public boolean spawn(CrossWorld world, Id type, Position feet, Consumer<MobCore> init) {
        World level = ((PlatformWorld) world).level();
        CrossForgeMob mob = kinds.get(type).type.create(level);
        if (mob == null) {
            return false;
        }
        mob.setPos(feet.x(), feet.y(), feet.z());
        // 体の大きさは、段で変わる
        init.accept(mob.core);
        AxisAlignedBB body = mob.getBoundingBox();
        if (!PlayerActions.fits(level, mob, body)) {
            return false;
        }
        return level.addFreshEntity(mob);
    }
}
