package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.registries.ForgeRegistries;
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
import java.util.stream.Collectors;

/** 生き物と、落ちているアイテム。範囲に入るかと並びは、共通部が決める。 */
final class PlatformEntities implements EntityBackend {
    /** ゲームは体の箱で探す。足元の位置が範囲の端にあるものも入るように、1 ブロック広く探す。 */
    private static <T extends Entity> List<T> find(CrossWorld world, Class<T> type, BlockPosition center, int radius) {
        return ((PlatformWorld) world).level().getEntitiesWithinAABB(type, new AxisAlignedBB(NativeValues.position(center)).grow(radius + 1));
    }

    private static Position positionOf(Entity entity) {
        return Position.of(entity.getPositionVec().x, entity.getPositionVec().y, entity.getPositionVec().z);
    }

    @Override
    public List<LivingHost> living(CrossWorld world, BlockPosition center, int radius) {
        return find(world, LivingEntity.class, center, radius).stream()
                .filter(entity -> (entity instanceof MobEntity || entity instanceof PlayerEntity) && entity.isAlive() && !entity.isSpectator())
                .map(Living::new).collect(Collectors.toList());
    }

    @Override
    public List<DroppedItemHost> droppedItems(CrossWorld world, BlockPosition center, int radius) {
        return find(world, ItemEntity.class, center, radius).stream()
                .filter(entity -> entity.isAlive() && !entity.cannotPickup() && !entity.getItem().isEmpty())
                .map(Dropped::new).collect(Collectors.toList());
    }

    @Override
    public LivingHost living(CrossPlayer player) {
        return new Living(((PlatformPlayer) player).player());
    }

    static LivingHost host(LivingEntity entity) {
        return new Living(entity);
    }

    static LivingEntity entity(LivingHost host) {
        return ((Living) host).entity;
    }

    static void drop(Entity at, CrossItemStack stack) {
        ItemEntity dropped = new ItemEntity(at.world, at.getPositionVec().x, at.getPositionVec().y, at.getPositionVec().z, ((PlatformStack) stack).stack());
        dropped.setDefaultPickupDelay();
        at.world.addEntity(dropped);
    }

    private static final class Living implements LivingHost {
        private final LivingEntity entity;

        Living(LivingEntity entity) {
            this.entity = entity;
        }

        @Override
        public UUID uuid() {
            return entity.getUniqueID();
        }

        @Override
        public Id typeId() {
            return Id.parse(EntityType.getKey(entity.getType()).toString());
        }

        @Override
        public LivingKind kind() {
            return entity instanceof PlayerEntity ? LivingKind.PLAYER : entity instanceof IMob ? LivingKind.HOSTILE : LivingKind.OTHER;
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
            if (!entity.world.isRemote()) {
                entity.attackEntityFrom(DamageSource.MAGIC, amount);
            }
        }

        @Override
        public void heal(float amount) {
            if (!entity.world.isRemote()) {
                entity.heal(amount);
            }
        }

        @Override
        public void addEffect(Id effect, int ticks, int amplifier) {
            if (!entity.world.isRemote()) {
                entity.addPotionEffect(new EffectInstance(ForgeRegistries.POTIONS.getValue(Locations.of(effect)), ticks, amplifier));
            }
        }

        @Override
        public Optional<LivingHost> attacker() {
            return Optional.ofNullable(entity.getRevengeTarget()).map(Living::new);
        }

        @Override
        public void ignite(int seconds) {
            if (!entity.world.isRemote()) {
                entity.setFire(seconds);
            }
        }
    }

    private static final class Dropped implements DroppedItemHost {
        private final ItemEntity entity;

        Dropped(ItemEntity entity) {
            this.entity = entity;
        }

        @Override
        public UUID uuid() {
            return entity.getUniqueID();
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
            entity.remove();
        }

        @Override
        public void drop(CrossItemStack stack) {
            PlatformEntities.drop(entity, stack);
        }
    }
}
