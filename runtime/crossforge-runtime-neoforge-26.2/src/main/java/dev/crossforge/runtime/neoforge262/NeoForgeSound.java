package dev.crossforge.runtime.neoforge262;

import dev.crossforge.api.Id;
import dev.crossforge.api.world.CrossSound;
import net.minecraft.sounds.SoundEvent;

record NeoForgeSound(Id id, SoundEvent event) implements CrossSound {
}
