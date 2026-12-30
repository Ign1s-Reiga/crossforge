package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.Optional;

/** すべての MOD の弾の実体。動きは共通部が決め、バニラの tick（水、炎、ポータル）は通さない。 */
final class CrossForgeProjectile extends SavedProjectile implements ItemSupplier, ProjectileBackend.Host {
    /** 雪玉と同じ。初めの実装だと、小さいので 16 ブロックで見えなくなる。 */
    private static final double VISIBLE = 64;

    private final ProjectileBackend.Core core = CrossForgeRuntime.get().projectile(this);

    CrossForgeProjectile(EntityType<CrossForgeProjectile> type, Level level) {
        super(type, level);
    }

    /** Forge の 1.21.6 からは、親が Levels という入れ子のクラスを持つので、パッケージから書く。 */
    private Level here() {
        return net.reiga7953.crossforge2.runtime.platform.Levels.of(this);
    }

    @Override
    ProjectileBackend.Core core() {
        return core;
    }

    /** 種類が決まったあとに呼ぶ。 */
    @Override
    void syncKind() {
        getEntityData().set(KIND, core.kind());
    }

    @Override
    public ItemStack getItem() {
        return CrossForgeRuntime.get().projectileItem(getEntityData().get(KIND)).flatMap(item -> PlatformStack.create(item, 1))
                .map(CrossForgeProjectile::unwrap).orElse(ItemStack.EMPTY);
    }

    private static ItemStack unwrap(CrossItemStack stack) {
        return ((PlatformStack) stack).stack();
    }

    /** クライアントは同じ速さで動かし、ブロックの手前で止めるだけ。消すのはサーバー。 */
    @Override
    public void tick() {
        if (!here().isClientSide()) {
            core.serverTick();
        } else if (!clip().isPresent()) {
            advance();
        }
    }

    // ---- 共通部が使う窓口

    @Override
    public CrossWorld world() {
        return new PlatformWorld(here());
    }

    private Vec3 next() {
        return position().add(getDeltaMovement());
    }

    @Override
    public boolean canAdvance() {
        return isTicking((ServerLevel) here(), next());
    }

    static boolean isTicking(ServerLevel level, Vec3 at) {
        return level.isPositionEntityTicking(new BlockPos(Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z)));
    }

    @Override
    public Optional<BlockHit> clip() {
        BlockHitResult hit = here().clip(new ClipContext(position(), next(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? Optional.empty()
                : Optional.of(new BlockHit(NativeValues.position(hit.getBlockPos()), NativeValues.direction(hit.getDirection())));
    }

    @Override
    public void advance() {
        setPos(next());
    }

    @Override
    public void remove() {
        discard();
    }

    // ---- ほかのものから受ける影響

    /** 1.21.2 から、必ず書く。その前の版では使われず、初めの実装が傷つかない。 */
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    /** 1.20.2 までの、上と同じもの。片方の版にしか無いので、どちらにも @Override は付けない。 */
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReactions.UNMOVED;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < VISIBLE * VISIBLE;
    }
}
