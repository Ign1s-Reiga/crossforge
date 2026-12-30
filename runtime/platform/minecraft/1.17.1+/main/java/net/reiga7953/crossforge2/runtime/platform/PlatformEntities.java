package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.entity.LivingKind;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.EntityBackend;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 生き物と、落ちているアイテム。範囲に入るかと並びは、共通部が決める。 */
final class PlatformEntities implements EntityBackend {
    /** ゲームは体の箱で探す。足元の位置が範囲の端にあるものも入るように、1 ブロック広く探す。 */
    private static <T extends Entity> List<T> find(CrossWorld world, Class<T> type, BlockPosition center, int radius) {
        return ((PlatformWorld) world).level().getEntitiesOfClass(type, new AABB(NativeValues.position(center)).inflate(radius + 1));
    }

    private static Position positionOf(Entity entity) {
        return Position.of(entity.getX(), entity.getY(), entity.getZ());
    }

    @Override
    public List<LivingHost> living(CrossWorld world, BlockPosition center, int radius) {
        return find(world, LivingEntity.class, center, radius).stream()
                .filter(entity -> (entity instanceof Mob || entity instanceof Player) && entity.isAlive() && !entity.isSpectator())
                .<LivingHost>map(Living::new).toList();
    }

    @Override
    public List<DroppedItemHost> droppedItems(CrossWorld world, BlockPosition center, int radius) {
        return find(world, ItemEntity.class, center, radius).stream()
                .filter(entity -> entity.isAlive() && !entity.hasPickUpDelay() && !entity.getItem().isEmpty())
                .<DroppedItemHost>map(Dropped::new).toList();
    }

    @Override
    public LivingHost living(CrossPlayer player) {
        return new Living(((PlatformPlayer) player).player());
    }

    static LivingHost host(LivingEntity entity) {
        return new Living(entity);
    }

    static LivingEntity entity(LivingHost host) {
        return ((Living) host).entity();
    }

    static void drop(Entity at, CrossItemStack stack) {
        ItemEntity dropped = new ItemEntity(Levels.of(at), at.getX(), at.getY(), at.getZ(), ((PlatformStack) stack).stack());
        dropped.setDefaultPickUpDelay();
        Levels.of(at).addFreshEntity(dropped);
    }

    private record Living(LivingEntity entity) implements LivingHost {
        @Override
        public UUID uuid() {
            return entity.getUUID();
        }

        @Override
        public Id typeId() {
            return Id.parse(EntityType.getKey(entity.getType()).toString());
        }

        @Override
        public LivingKind kind() {
            return entity instanceof Player ? LivingKind.PLAYER : entity instanceof Enemy ? LivingKind.HOSTILE : LivingKind.OTHER;
        }

        @Override
        public Position position() {
            return positionOf(entity);
        }

        @Override
        public float health() {
            return entity.isAlive() ? entity.getHealth() : 0;
        }

        @Override
        public float maxHealth() {
            return entity.getMaxHealth();
        }

        @Override
        public void damage(float amount) {
            if (!Levels.of(entity).isClientSide()) {
                MagicDamage.hurt(entity, amount);
            }
        }

        @Override
        public void heal(float amount) {
            if (!Levels.of(entity).isClientSide()) {
                entity.heal(amount);
            }
        }

        @Override
        public void addEffect(Id effect, int ticks, int amplifier) {
            if (!Levels.of(entity).isClientSide()) {
                entity.addEffect(Effects.of(effect, ticks, amplifier));
            }
        }

        @Override
        public Optional<LivingHost> attacker() {
            return Optional.ofNullable(entity.getLastHurtByMob()).map(Living::new);
        }

        @Override
        public void ignite(int seconds) {
            if (!Levels.of(entity).isClientSide()) {
                Fire.ignite(entity, seconds);
            }
        }
    }

    private record Dropped(ItemEntity entity) implements DroppedItemHost {
        @Override
        public UUID uuid() {
            return entity.getUUID();
        }

        @Override
        public Position position() {
            return positionOf(entity);
        }

        @Override
        public boolean exists() {
            return entity.isAlive();
        }

        @Override
        public CrossItemStack stack() {
            return new PlatformStack(entity.getItem());
        }

        @Override
        public void setStack(CrossItemStack stack) {
            entity.setItem(((PlatformStack) stack).stack());
        }

        @Override
        public void remove() {
            entity.discard();
        }

        @Override
        public void drop(CrossItemStack stack) {
            PlatformEntities.drop(entity, stack);
        }
    }
}
