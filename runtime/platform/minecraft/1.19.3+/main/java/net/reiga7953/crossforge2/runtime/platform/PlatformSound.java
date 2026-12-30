package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossSound;

import java.util.Optional;

record PlatformSound(Id id, SoundEvent event) implements CrossSound {
    static PlatformSound of(Id id) {
        return new PlatformSound(id, SoundEvent.createVariableRangeEvent(Locations.of(id)));
    }

    /** ゲームに登録されている音。 */
    static Optional<SoundEvent> find(Id id) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(Locations.of(id));
    }
}
