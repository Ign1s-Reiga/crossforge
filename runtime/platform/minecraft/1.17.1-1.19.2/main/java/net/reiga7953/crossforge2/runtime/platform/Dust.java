package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.math.Vector3f;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;

final class Dust {
    private Dust() {
    }

    static DustParticleOptions of(int rgb) {
        return new DustParticleOptions(new Vector3f(Vec3.fromRGB24(rgb)), 1);
    }
}
