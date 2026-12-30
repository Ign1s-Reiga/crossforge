package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.reiga7953.crossforge2.spi.MobCore;

/** {@link CrossForgeMob} のうち、保存する所。1.21.6 で、NBT を直接書かなくなった。 */
abstract class SavedMob extends SyncedMob {
    SavedMob(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    abstract MobCore core();

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        core().save(new SavedTag.Writer(output.child(PlatformBlockEntity.ROOT)));
    }

    /** {@code /summon} のように、前提MODの分が無ければ、初めの値のままにする。 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read(PlatformBlockEntity.ROOT, CompoundTag.CODEC)
                .ifPresent(saved -> core().load(new SavedTag.Reader(saved, input.lookup().createSerializationContext(NbtOps.INSTANCE))));
    }
}
