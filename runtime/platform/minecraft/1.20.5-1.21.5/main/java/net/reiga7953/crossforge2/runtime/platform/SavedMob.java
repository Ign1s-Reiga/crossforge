package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.spi.MobCore;

/** {@link CrossForgeMob} のうち、保存する所。1.21.6 で、NBT を直接書かなくなった。 */
abstract class SavedMob extends SyncedMob {
    SavedMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    abstract MobCore core();

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag saved = new CompoundTag();
        core().save(new SavedTag.Writer(saved, registryAccess()));
        tag.put(PlatformBlockEntity.ROOT, saved);
    }

    /** {@code /summon} のように、前提MODの分が無ければ、初めの値のままにする。 */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.get(PlatformBlockEntity.ROOT) instanceof CompoundTag saved) {
            core().load(new SavedTag.Reader(saved, registryAccess()));
        }
    }
}
