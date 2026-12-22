package net.reiga7953.crossforge.runtime.neoforge1211;

import net.minecraft.sounds.SoundEvent;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.world.CrossSound;

record NeoForgeSound(Id id, SoundEvent event) implements CrossSound {
}
