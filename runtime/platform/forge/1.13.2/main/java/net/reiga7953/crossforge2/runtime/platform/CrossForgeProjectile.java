package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceFluidMode;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.util.Constants;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.ProjectileBackend;

import java.util.Optional;

/** すべての MOD の弾の実体。動きは共通部が決め、バニラの tick（水、炎、ポータル）は通さない。 */
final class CrossForgeProjectile extends Entity {
    private static final DataParameter<String> KIND = EntityDataManager.createKey(CrossForgeProjectile.class, DataSerializers.STRING);
    /** 雪玉と同じ。初めの実装だと、小さいので 16 ブロックで見えなくなる。 */
    private static final double VISIBLE = 64;

    private final Host host = new Host();
    final ProjectileBackend.Core core = CrossForgeRuntime.get().projectile(host);

    CrossForgeProjectile(World level) {
        super(ProjectileSupport.PROJECTILES.type, level);
        setSize(0.25f, 0.25f);
        isImmuneToFire = true;
    }

    @Override
    protected void registerData() {
        dataManager.register(KIND, "");
    }

    /** 種類が決まったあとに呼ぶ。 */
    void syncKind() {
        dataManager.set(KIND, core.kind());
    }

    /** 飛ぶ姿。 */
    ItemStack item() {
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

    // ---- 保存

    @Override
    protected void writeAdditional(NBTTagCompound tag) {
        NBTTagCompound saved = new NBTTagCompound();
        core.save(new SavedTag.Writer(saved));
        tag.setTag(CrossForgeBlockEntity.ROOT, saved);
    }

    /** {@code /summon} のように、前提MODの分が無ければ、種類が決まらず、初めの tick で消える。 */
    @Override
    protected void readAdditional(NBTTagCompound tag) {
        if (tag.contains(CrossForgeBlockEntity.ROOT, Constants.NBT.TAG_COMPOUND)) {
            core.load(new SavedTag.Reader(tag.getCompound(CrossForgeBlockEntity.ROOT)));
            syncKind();
        }
    }

    /** ゲームが実体を動かす条件と同じ。周り 32 ブロックが読み込まれているか、常に読み込むチャンクの中。 */
    static boolean isTicking(World level, Vec3d at) {
        BlockPos pos = new BlockPos(MathHelper.floor(at.x), 0, MathHelper.floor(at.z));
        return level.isAreaLoaded(pos, level.func_212416_f(pos.getX() >> 4, pos.getZ() >> 4) ? 0 : 32);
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
    public EnumPushReaction getPushReaction() {
        return EnumPushReaction.IGNORE;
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

        private Vec3d next() {
            return new Vec3d(posX + motionX, posY + motionY, posZ + motionZ);
        }

        @Override
        public boolean canAdvance() {
            return isTicking(world, next());
        }

        @Override
        public Optional<BlockHit> clip() {
            // 当たり判定の無いブロックを飛ばす
            RayTraceResult hit = world.rayTraceBlocks(getPositionVector(), next(), RayTraceFluidMode.NEVER, true, false);
            return hit == null || hit.type != RayTraceResult.Type.BLOCK ? Optional.empty()
                    : Optional.of(new BlockHit(NativeValues.position(hit.getBlockPos()), NativeValues.direction(hit.sideHit)));
        }

        @Override
        public void advance() {
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        }

        @Override
        public void remove() {
            CrossForgeProjectile.this.remove();
        }
    }
}
