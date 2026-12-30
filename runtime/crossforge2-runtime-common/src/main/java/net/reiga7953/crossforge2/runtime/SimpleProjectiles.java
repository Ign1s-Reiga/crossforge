package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.projectile.CrossProjectileType;
import net.reiga7953.crossforge2.api.projectile.ProjectileDef;
import net.reiga7953.crossforge2.api.projectile.ProjectileHandler;
import net.reiga7953.crossforge2.api.projectile.Projectiles;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/** 1 つの MOD から見た、飛んでいく弾の入口。 */
final class SimpleProjectiles implements Projectiles {
    /** 1 tick に進む距離の上限。動いているかは次の場所だけを見るので、チャンクを飛び越さない長さにする。 */
    private static final double MAX_SPEED = 2;

    private final CrossForgeRuntime runtime;
    private final ProjectileBackend backend;
    private final Function<String, Id> claim;
    private final Consumer<ProjectileType> register;

    /** @param claim 登録名を確かめて、使ったことにする */
    SimpleProjectiles(CrossForgeRuntime runtime, ProjectileBackend backend, Function<String, Id> claim, Consumer<ProjectileType> register) {
        this.runtime = runtime;
        this.backend = backend;
        this.claim = claim;
        this.register = register;
    }

    @Override
    public Handle<CrossProjectileType> projectile(String path, ProjectileDef def) {
        Objects.requireNonNull(def, "def");
        synchronized (runtime) {
            ProjectileType type = new ProjectileType(claim.apply(path), def.copy());
            register.accept(type);
            DeferredHandle<CrossProjectileType> handle = new DeferredHandle<>(type.id);
            handle.bind(type);
            return handle;
        }
    }

    @Override
    public boolean launch(CrossWorld world, CrossProjectileType type, Position from, double x, double y, double z, ProjectileHandler init) {
        Objects.requireNonNull(init, "init");
        Arguments.position(from);
        // 数でない値も、ここで断る
        if (!(Math.sqrt(x * x + y * y + z * z) <= MAX_SPEED)) {
            throw new IllegalArgumentException("弾が 1 tick に進む距離は " + MAX_SPEED + " までです: " + x + ", " + y + ", " + z);
        }
        if (!(type instanceof ProjectileType found)) {
            throw new IllegalArgumentException("Projectiles.projectile の結果を渡します: " + type);
        }
        return !world.isClient() && backend.launch((CrossWorld) EventScope.unwrap(world), from, x, y, z, found.def.lifetimeTicks(),
                core -> ((ProjectileInstance) core).launched(found, init));
    }
}
