package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;

final class Dust {
    private Dust() {
    }

    static DustParticleOptions of(int rgb) {
        return new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), 1);
    }
}
