package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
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
        return ((PlatformWorld) world).world().getEntitiesWithinAABB(type, new AxisAlignedBB(NativeValues.position(center)).grow(radius + 1));
    }

    private static Position positionOf(Entity entity) {
        return Position.of(entity.posX, entity.posY, entity.posZ);
    }

    @Override
    public List<LivingHost> living(CrossWorld world, BlockPosition center, int radius) {
        return find(world, EntityLivingBase.class, center, radius).stream()
                .filter(entity -> (entity instanceof EntityLiving || entity instanceof EntityPlayer) && entity.isEntityAlive() && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator()))
                .map(Living::new).collect(Collectors.toList());
    }

    @Override
    public List<DroppedItemHost> droppedItems(CrossWorld world, BlockPosition center, int radius) {
        return find(world, EntityItem.class, center, radius).stream()
                .filter(entity -> entity.isEntityAlive() && !entity.cannotPickup() && !entity.getItem().isEmpty())
                .map(Dropped::new).collect(Collectors.toList());
    }

    @Override
    public LivingHost living(CrossPlayer player) {
        return new Living(((PlatformPlayer) player).player());
    }

    static LivingHost host(EntityLivingBase entity) {
        return new Living(entity);
    }

    static Entity entity(LivingHost living) {
        return ((Living) living).entity;
    }

    static void drop(Entity from, CrossItemStack stack) {
        EntityItem dropped = new EntityItem(from.world, from.posX, from.posY, from.posZ, ((PlatformStack) stack).stack());
        dropped.setDefaultPickupDelay();
        from.world.spawnEntity(dropped);
    }

    private static final class Living implements LivingHost {
        private final EntityLivingBase entity;

        Living(EntityLivingBase entity) {
            this.entity = entity;
        }

        @Override
        public UUID uuid() {
            return entity.getUniqueID();
        }

        @Override
        public Id typeId() {
            // プレイヤーと、登録していない MOD のクラスには名前が無い
            ResourceLocation key = EntityList.getKey(entity);
            return key != null ? NativeValues.id(key) : Id.of("minecraft", entity instanceof EntityPlayer ? "player" : "unknown");
        }

        @Override
        public LivingKind kind() {
            return entity instanceof EntityPlayer ? LivingKind.PLAYER : entity instanceof IMob ? LivingKind.HOSTILE : LivingKind.OTHER;
        }

        @Override
        public Position position() {
            return positionOf(entity);
        }

        @Override
        public float health() {
            return entity.isEntityAlive() ? entity.getHealth() : 0;
        }

        @Override
        public float maxHealth() {
            return entity.getMaxHealth();
        }

        @Override
        public void damage(float amount) {
            if (!entity.world.isRemote) {
                entity.attackEntityFrom(DamageSource.MAGIC, amount);
            }
        }

        @Override
        public void heal(float amount) {
            if (!entity.world.isRemote) {
                entity.heal(amount);
            }
        }

        @Override
        public void addEffect(Id effect, int ticks, int amplifier) {
            if (!entity.world.isRemote) {
                entity.addPotionEffect(new PotionEffect(Potion.REGISTRY.getObject(NativeValues.location(effect)), ticks, amplifier));
            }
        }

        @Override
        public Optional<LivingHost> attacker() {
            return Optional.ofNullable(entity.getRevengeTarget()).map(Living::new);
        }

        @Override
        public void ignite(int seconds) {
            if (!entity.world.isRemote) {
                entity.setFire(seconds);
            }
        }
    }

    private static final class Dropped implements DroppedItemHost {
        private final EntityItem entity;

        Dropped(EntityItem entity) {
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
            return entity.isEntityAlive();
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
            entity.setDead();
        }

        @Override
        public void drop(CrossItemStack stack) {
            PlatformEntities.drop(entity, stack);
        }
    }
}
