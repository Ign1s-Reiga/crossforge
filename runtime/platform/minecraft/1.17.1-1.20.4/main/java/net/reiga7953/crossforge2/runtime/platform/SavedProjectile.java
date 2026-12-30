package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

/** {@link CrossForgeProjectile} のうち、送る値の宣言と、保存する所。宣言は 1.20.5 で、保存は 1.21.6 で変わった。 */
abstract class SavedProjectile extends Entity {
    static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(SavedProjectile.class, EntityDataSerializers.STRING);

    SavedProjectile(EntityType<?> type, Level level) {
        super(type, level);
    }

    abstract ProjectileBackend.Core core();

    abstract void syncKind();

    @Override
    protected void defineSynchedData() {
        getEntityData().define(KIND, "");
    }

    /** 1.19.2 までは、必ず書く。バニラの通知でも、クライアントは種類から実体を作り、速さはすぐあとに別に届く。 */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        CompoundTag saved = new CompoundTag();
        core().save(new SavedTag.Writer(saved));
        tag.put(PlatformBlockEntity.ROOT, saved);
    }

    /** {@code /summon} のように、前提MODの分が無ければ、種類が決まらず、初めの tick で消える。 */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.get(PlatformBlockEntity.ROOT) instanceof CompoundTag saved) {
            core().load(new SavedTag.Reader(saved));
            syncKind();
        }
    }
}
