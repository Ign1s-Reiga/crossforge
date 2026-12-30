package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.AgeableEntity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.Pose;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.BreedGoal;
import net.minecraft.entity.ai.goal.FollowParentGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAtGoal;
import net.minecraft.entity.ai.goal.LookRandomlyGoal;
import net.minecraft.entity.ai.goal.PanicGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WaterAvoidingRandomWalkingGoal;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.mob.MobBehavior;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.MobCore;
import net.reiga7953.crossforge2.spi.MobFactory;
import net.reiga7953.crossforge2.spi.MobHost;
import net.reiga7953.crossforge2.spi.MobPose;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** MOD が定義した生き物の実体。全種類で 1 つのクラスを使い、違いは {@link MobKind} から読む。 */
final class CrossForgeMob extends VersionedMob {
    private static final DataParameter<String> SYNCED = EntityDataManager.createKey(CrossForgeMob.class, DataSerializers.STRING);

    final MobCore core;

    CrossForgeMob(EntityType<? extends CrossForgeMob> type, World level) {
        super(type, level);
        core = factory().create(new Host());
        dataManager.set(SYNCED, core.synced());
    }

    /** 登録の間に 1 回呼ぶ。 */
    static EntityType<CrossForgeMob> type(MobKind kind) {
        // 引数は、データ変換にある名前かの確認にだけ使われる。自分の名前を渡すと、無いという警告がログに出る
        EntityType<CrossForgeMob> type = EntityType.Builder.<CrossForgeMob>create(CrossForgeMob::new, EntityClassification.CREATURE)
                .size((float) kind.factory.width(), (float) kind.factory.height()).setTrackingRange(10).build("chicken");
        declareAttributes(type, kind);
        return type;
    }

    boolean enterWorld() {
        return world.addEntity(this);
    }

    /** 親のコンストラクタからも呼ばれる。 */
    MobFactory factory() {
        return MobKind.of(getType()).factory;
    }

    @Override
    protected void registerData() {
        super.registerData();
        dataManager.register(SYNCED, "");
    }

    @Override
    public void livingTick() {
        super.livingTick();
        if (!world.isRemote() && isAlive()) {
            core.serverTick();
        }
    }

    // ---- 段

    /** 段の倍率。親のコンストラクタから聞かれる間は、送る値がまだ無い。 */
    float stageScale() {
        return core == null ? 1 : (float) factory().body(synced()).scale();
    }

    @Override
    public EntitySize getSize(Pose pose) {
        return super.getSize(pose).scale(stageScale());
    }

    /**
     * 送る値が変わると、体の大きさも変わる。サーバーとクライアントの両方で呼ばれる。
     * この版は、大きくなる体を横へずらす。向こう側の壁に入ることがあるので、足元を元の場所に戻す。
     */
    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (SYNCED.equals(key) && core != null) {
            double x = getPositionVec().x;
            double y = getPositionVec().y;
            double z = getPositionVec().z;
            boolean through = noClip;
            noClip = true;
            recalculateSize();
            noClip = through;
            setPosition(x, y, z);
        }
    }

    // ---- 乗る

    /** 共通部が動きを決める間は、その速さで動かす。位置の計算は、いつもサーバーだけでする。 @return 動かしたら true */
    @Override
    boolean carried() {
        if (world.isRemote()) {
            return false;
        }
        Optional<MobCore.Move> found = core.move(new MobCore.Motion(Position.of(getPositionVec().x, getPositionVec().y, getPositionVec().z), getMotion().x, getMotion().y, getMotion().z, rotationYaw,
                onGround, isInWater(), collidedHorizontally),
                rider().map(player -> new MobCore.RideInput(player.moveForward > 0.1F, player.rotationYaw, player.rotationPitch)));
        if (!found.isPresent()) {
            return false;
        }
        MobCore.Move move = found.get();
        setMotion(move.vx(), move.vy(), move.vz());
        rotationYaw = move.yaw();
        move(MoverType.SELF, getMotion());
        fallDistance = 0;
        // 毎 tick 送る。送らないと、3 tick に 1 回になる
        isAirBorne = true;
        return true;
    }

    private Optional<PlayerEntity> rider() {
        return getPassengers().stream().filter(PlayerEntity.class::isInstance).map(PlayerEntity.class::cast).findFirst();
    }

    /** 乗っている間は、止まっていても、体を頭と同じ向きにする。バニラは、頭だけを先に回す。 */
    @Override
    public void tick() {
        super.tick();
        if (isBeingRidden()) {
            renderYawOffset = rotationYaw;
            rotationYawHead = rotationYaw;
        }
    }

    /** 人は、この高さから 0.35 下に足が来る。1.20.2 からは 0.6 なので、合わせる。 */
    @Override
    public double getMountedYOffset() {
        return factory().body(synced()).seat() - 0.25;
    }

    // ---- 動き

    /** 指示は、泳ぐことの次に優先する。 */
    @Override
    protected void registerGoals() {
        List<MobBehavior> behaviors = factory().behaviors();
        List<Goal> goals = new ArrayList<>();
        behaviors.forEach(behavior -> goals.add(goal(behavior)));
        goals.add(behaviors.indexOf(MobBehavior.SWIM) + 1, new OrderGoal(this));
        for (int i = 0; i < goals.size(); i++) {
            goalSelector.addGoal(i, goals.get(i));
        }
    }

    /** 速さと距離は、バニラのニワトリと同じ。 */
    private Goal goal(MobBehavior behavior) {
        switch (behavior) {
            case SWIM:
                return new SwimGoal(this);
            case PANIC:
                return new PanicGoal(this, 1.4);
            case BREED:
                return new BreedGoal(this, 1);
            case TEMPT:
                // 空の Ingredient は空の手に合うので、餌の無い生き物が寄って来ないように、判定を替える
                return new TemptGoal(this, 1, false, Ingredient.EMPTY) {
                    @Override
                    protected boolean isTempting(ItemStack stack) {
                        return isBreedingItem(stack);
                    }
                };
            case FOLLOW_PARENT:
                return new FollowParentGoal(this, 1.1);
            case WANDER:
                return new WaterAvoidingRandomWalkingGoal(this, 1);
            case WATCH_PLAYERS:
                return new LookAtGoal(this, PlayerEntity.class, 6);
            case LOOK_AROUND:
                return new LookRandomlyGoal(this);
            default:
                throw new IllegalArgumentException(behavior.toString());
        }
    }

    /** ひもは、バニラの MobRenderer が描く。どの版でも、つなげないことにそろえる。 */
    @Override
    public boolean canBeLeashedTo(PlayerEntity player) {
        return false;
    }

    /** 親は、歩きやすさ（草の上か明るさ）も見る。山の石と雪では合わないので、呼ばない。 */
    @Override
    public boolean canSpawn(IWorld level, SpawnReason reason) {
        BlockPos feet = new BlockPos(getPositionVec());
        return factory().maySpawn(BlockIds.of(level.getBlockState(feet.down()).getBlock()), WorldHooks.light(level, feet),
                bound -> getRNG().nextInt(bound));
    }

    // ---- 繁殖

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return factory().food().contains(new PlatformStack(stack).itemId());
    }

    /** バニラは、クラスが同じなら相手にする。全種類で同じクラスなので、種類も比べる。 */
    @Override
    public boolean canMateWith(AnimalEntity other) {
        return other.getType() == getType() && super.canMateWith(other);
    }

    /** 場所と、子の年齢は、このあとバニラが同じものに決める。MOD の処理が読めるように、先に入れておく。 */
    @Override
    public AgeableEntity createChild(AgeableEntity other) {
        CrossForgeMob child = MobKind.of(getType()).type.create(world);
        if (child != null && other instanceof CrossForgeMob) {
            child.setPosition(getPositionVec().x, getPositionVec().y, getPositionVec().z);
            child.setGrowingAge(-24000);
            child.core.born(core, ((CrossForgeMob) other).core);
        }
        return child;
    }

    // ---- 倒されたとき

    @Override
    protected void dropSpecialItems(DamageSource source, int looting, boolean byPlayer) {
        super.dropSpecialItems(source, looting, byPlayer);
        core.dropped();
    }

    // ---- 保存

    @Override
    public void writeAdditional(CompoundNBT tag) {
        super.writeAdditional(tag);
        CompoundNBT saved = new CompoundNBT();
        core.save(new SavedTag.Writer(saved));
        tag.put(CrossForgeBlockEntity.ROOT, saved);
    }

    /** {@code /summon} のように、前提MODの分が無ければ、初めの値のままにする。 */
    @Override
    public void readAdditional(CompoundNBT tag) {
        super.readAdditional(tag);
        if (tag.contains(CrossForgeBlockEntity.ROOT, Constants.NBT.TAG_COMPOUND)) {
            core.load(new SavedTag.Reader(tag.getCompound(CrossForgeBlockEntity.ROOT)));
        }
    }

    // ---- 音

    private SoundEvent sound(MobFactory.Sound kind, SoundEvent otherwise) {
        return factory().sound(kind).map(id -> ForgeRegistries.SOUND_EVENTS.getValue(Locations.of(id))).orElse(otherwise);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return sound(MobFactory.Sound.AMBIENT, super.getAmbientSound());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound(MobFactory.Sound.HURT, super.getHurtSound(source));
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sound(MobFactory.Sound.DEATH, super.getDeathSound());
    }

    // ---- 描画

    String synced() {
        return dataManager.get(SYNCED);
    }

    MobPose pose(float partialTicks) {
        float body = MathHelper.interpolateAngle(partialTicks, prevRenderYawOffset, renderYawOffset);
        float head = MathHelper.interpolateAngle(partialTicks, prevRotationYawHead, rotationYawHead);
        boolean walking = isAlive() && !isPassenger();
        return new MobPose(body, MathHelper.wrapDegrees(head - body), MathHelper.lerp(partialTicks, prevRotationPitch, rotationPitch),
                walking ? limbSwing - limbSwingAmount * (1 - partialTicks) : 0,
                walking ? Math.min(MathHelper.lerp(partialTicks, prevLimbSwingAmount, limbSwingAmount), 1) : 0,
                ticksExisted + partialTicks, deathTime > 0 ? Math.min((deathTime + partialTicks - 1) / 20, 1) : 0, isChild(), onGround, stageScale());
    }

    private final class Host implements MobHost {
        @Override
        public EntityBackend.LivingHost living() {
            return PlatformEntities.host(CrossForgeMob.this);
        }

        @Override
        public CrossWorld world() {
            return new PlatformWorld(world);
        }

        @Override
        public int age() {
            return getGrowingAge();
        }

        @Override
        public void setAge(int ticks) {
            setGrowingAge(ticks);
        }

        @Override
        public boolean hasCustomName() {
            return CrossForgeMob.this.hasCustomName();
        }

        @Override
        public void syncedChanged() {
            dataManager.set(SYNCED, core.synced());
        }

        @Override
        public void drop(CrossItemStack stack) {
            PlatformEntities.drop(CrossForgeMob.this, stack);
        }

        @Override
        public void remove() {
            CrossForgeMob.this.remove();
        }

        @Override
        public boolean canAttack(EntityBackend.LivingHost target) {
            LivingEntity entity = PlatformEntities.entity(target);
            if (entity instanceof PlayerEntity) {
                PlayerEntity player = (PlayerEntity) entity;
                if (player.isCreative() || player.isSpectator() || world.getDifficulty() == Difficulty.PEACEFUL) {
                    return false;
                }
            }
            return canEntityBeSeen(entity);
        }

        @Override
        public void strike(EntityBackend.LivingHost target, float amount) {
            PlatformEntities.entity(target).attackEntityFrom(DamageSource.causeMobDamage(CrossForgeMob.this), amount);
        }

        @Override
        public void setMaxHealth(double max) {
            setBaseHealth(max);
            setHealth(Math.min(getHealth(), getMaxHealth()));
        }

        @Override
        public boolean hasRoom(double dx, double dy, double dz, double width, double height) {
            double x = getPositionVec().x + dx;
            double y = getPositionVec().y + dy;
            double z = getPositionVec().z + dz;
            return PlayerActions.fits(world, CrossForgeMob.this, new AxisAlignedBB(x - width / 2, y, z - width / 2, x + width / 2, y + height, z + width / 2));
        }

        @Override
        public boolean mount(CrossPlayer rider) {
            PlayerEntity player = ((PlatformPlayer) rider).player();
            return player.world == world && onGround(player) && !player.isPassenger() && player.startRiding(CrossForgeMob.this);
        }

        @Override
        public Optional<CrossPlayer> rider() {
            return CrossForgeMob.this.rider().map(PlatformPlayer::new);
        }

        /** 0 にするだけだと、通信が遅れて何 tick 分もまとめて届いたときに、間に合わない。 */
        @Override
        public boolean softenFall(UUID rider) {
            PlayerEntity player = world.getPlayerByUuid(rider);
            if (player == null || onGround(player) || player.isInWater() || player.isPassenger()) {
                return false;
            }
            player.fallDistance = -30;
            return true;
        }
    }
}
