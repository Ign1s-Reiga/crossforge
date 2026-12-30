package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, "");
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        core().save(new SavedTag.Writer(output.child(PlatformBlockEntity.ROOT)));
    }

    /** {@code /summon} のように、前提MODの分が無ければ、種類が決まらず、初めの tick で消える。 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read(PlatformBlockEntity.ROOT, CompoundTag.CODEC).ifPresent(saved -> {
            core().load(new SavedTag.Reader(saved, input.lookup().createSerializationContext(NbtOps.INSTANCE)));
            syncKind();
        });
    }
}
