package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.material.PushReaction;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.IRendersAsItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.network.NetworkHooks;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.Optional;

/** すべての MOD の弾の実体。動きは共通部が決め、バニラの tick（水、炎、ポータル）は通さない。{@link IRendersAsItem} は、専用サーバーには無い。 */
@OnlyIn(value = Dist.CLIENT, _interface = IRendersAsItem.class)
final class CrossForgeProjectile extends Entity implements IRendersAsItem {
    private static final DataParameter<String> KIND = EntityDataManager.createKey(CrossForgeProjectile.class, DataSerializers.STRING);
    /** 雪玉と同じ。初めの実装だと、小さいので 16 ブロックで見えなくなる。 */
    private static final double VISIBLE = 64;

    private final Host host = new Host();
    final ProjectileBackend.Core core = CrossForgeRuntime.get().projectile(host);

    CrossForgeProjectile(EntityType<CrossForgeProjectile> type, World level) {
        super(type, level);
    }

    @Override
    protected void registerData() {
        dataManager.register(KIND, "");
    }

    /** 種類が決まったあとに呼ぶ。 */
    void syncKind() {
        dataManager.set(KIND, core.kind());
    }

    @Override
    public ItemStack getItem() {
        return CrossForgeRuntime.get().projectileItem(dataManager.get(KIND)).flatMap(item -> PlatformStack.create(item, 1))
                .map(stack -> ((PlatformStack) stack).stack()).orElse(ItemStack.EMPTY);
    }

    /** クライアントは同じ速さで動かし、ブロックの手前で止めるだけ。消すのはサーバー。 */
    @Override
    public void tick() {
        if (!world.isRemote) {
            core.serverTick();
        } else if (!host.clip().isPresent()) {
            host.advance();
        }
    }

    @Override
    public IPacket<?> createSpawnPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    // ---- 保存

    @Override
    protected void writeAdditional(CompoundNBT tag) {
        CompoundNBT saved = new CompoundNBT();
        core.save(new SavedTag.Writer(saved));
        tag.put(CrossForgeBlockEntity.ROOT, saved);
    }

    /** {@code /summon} のように、前提MODの分が無ければ、種類が決まらず、初めの tick で消える。 */
    @Override
    protected void readAdditional(CompoundNBT tag) {
        if (tag.contains(CrossForgeBlockEntity.ROOT, Constants.NBT.TAG_COMPOUND)) {
            core.load(new SavedTag.Reader(tag.getCompound(CrossForgeBlockEntity.ROOT)));
            syncKind();
        }
    }

    /** ゲームが実体を動かす条件と同じ。サーバーの側だけで呼ぶ。 */
    static boolean isTicking(World level, double x, double z) {
        return level.getChunkProvider().isChunkLoaded(new ChunkPos(MathHelper.floor(x) >> 4, MathHelper.floor(z) >> 4));
    }

    // ---- ほかのものから受ける影響

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isImmuneToExplosions() {
        return true;
    }

    @Override
    public PushReaction getPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean isInRangeToRenderDist(double distance) {
        return distance < VISIBLE * VISIBLE;
    }

    /** 共通部が使う窓口。実体のクラスで直接実装すると、名前の変換で、remove が {@link Entity} のメソッドの名前に変わり、呼べなくなる。 */
    private final class Host implements ProjectileBackend.Host {
        @Override
        public CrossWorld world() {
            return new PlatformWorld(world);
        }

        @Override
        public boolean canAdvance() {
            return isTicking(world, getPositionVec().x + getMotion().x, getPositionVec().z + getMotion().z);
        }

        @Override
        public Optional<BlockHit> clip() {
            BlockRayTraceResult hit = world.rayTraceBlocks(new RayTraceContext(getPositionVec(), getPositionVec().add(getMotion()), RayTraceContext.BlockMode.COLLIDER,
                    RayTraceContext.FluidMode.NONE, CrossForgeProjectile.this));
            return hit.getType() == RayTraceResult.Type.MISS ? Optional.empty()
                    : Optional.of(new BlockHit(NativeValues.position(hit.getPos()), NativeValues.direction(hit.getFace())));
        }

        @Override
        public void advance() {
            setPosition(getPositionVec().x + getMotion().x, getPositionVec().y + getMotion().y, getPositionVec().z + getMotion().z);
        }

        @Override
        public void remove() {
            CrossForgeProjectile.this.remove();
        }
    }
}
