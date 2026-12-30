package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.AgeableEntity;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.Pose;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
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
import net.minecraft.util.ActionResultType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.mob.MobBehavior;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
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
final class CrossForgeMob extends AnimalEntity {
    private static final DataParameter<String> SYNCED = EntityDataManager.defineId(CrossForgeMob.class, DataSerializers.STRING);

    final MobCore core;

    CrossForgeMob(EntityType<? extends CrossForgeMob> type, World level) {
        super(type, level);
        core = factory().create(new Host());
        entityData.set(SYNCED, core.synced());
    }

    static AttributeModifierMap attributes(MobFactory factory) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, factory.health()).add(Attributes.MOVEMENT_SPEED, factory.speed()).build();
    }

    /** 親のコンストラクタからも呼ばれる。 */
    MobFactory factory() {
        return MobKind.of(getType()).factory;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SYNCED, "");
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level.isClientSide() && isAlive()) {
            core.serverTick();
        }
    }

    // ---- 段

    /** 段の倍率。親のコンストラクタから聞かれる間は、送る値がまだ無い。 */
    float stageScale() {
        return core == null ? 1 : (float) factory().body(synced()).scale();
    }

    @Override
    public EntitySize getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(stageScale());
    }

    /**
     * 送る値が変わると、体の大きさも変わる。サーバーとクライアントの両方で呼ばれる。
     * この版は、大きくなる体を横へずらす。向こう側の壁に入ることがあるので、足元を元の場所に戻す。
     */
    @Override
    public void onSyncedDataUpdated(DataParameter<?> key) {
        super.onSyncedDataUpdated(key);
        if (SYNCED.equals(key) && core != null) {
            double x = getX();
            double y = getY();
            double z = getZ();
            boolean through = noPhysics;
            noPhysics = true;
            refreshDimensions();
            noPhysics = through;
            setPos(x, y, z);
        }
    }

    // ---- 乗る

    /** 鞍などのバニラのアイテム。MOD のアイテムは、アイテムの側が受ける。 */
    @Override
    public ActionResultType mobInteract(PlayerEntity player, Hand hand) {
        UseResult result = CrossForgeRuntime.get().useVanillaItemOnMob(new PlatformPlayer(player), PlatformEntities.host(this),
                new PlatformStack(player.getItemInHand(hand)), NativeValues.hand(hand), new PlatformWorld(level));
        return result == UseResult.PASS ? super.mobInteract(player, hand) : NativeValues.result(result);
    }

    @Override
    public void travel(Vector3d input) {
        if (!carried()) {
            super.travel(input);
        }
    }

    /** 共通部が動きを決める間は、その速さで動かす。位置の計算は、いつもサーバーだけでする。 @return 動かしたら true */
    private boolean carried() {
        if (level.isClientSide()) {
            return false;
        }
        Optional<MobCore.Move> found = core.move(new MobCore.Motion(Position.of(getX(), getY(), getZ()), getDeltaMovement().x, getDeltaMovement().y, getDeltaMovement().z, yRot,
                onGround, isInWater(), horizontalCollision),
                rider().map(player -> new MobCore.RideInput(player.zza > 0.1F, player.yRot, player.xRot)));
        if (!found.isPresent()) {
            return false;
        }
        MobCore.Move move = found.get();
        setDeltaMovement(move.vx(), move.vy(), move.vz());
        yRot = move.yaw();
        move(MoverType.SELF, getDeltaMovement());
        fallDistance = 0;
        // 毎 tick 送る。送らないと、3 tick に 1 回になる
        hasImpulse = true;
        return true;
    }

    private Optional<PlayerEntity> rider() {
        return getPassengers().stream().filter(PlayerEntity.class::isInstance).map(PlayerEntity.class::cast).findFirst();
    }

    /** 乗っている間は、止まっていても、体を頭と同じ向きにする。バニラは、頭だけを先に回す。 */
    @Override
    public void tick() {
        super.tick();
        if (isVehicle()) {
            yBodyRot = yRot;
            yHeadRot = yRot;
        }
    }

    /** 人は、この高さから 0.35 下に足が来る。1.20.2 からは 0.6 なので、合わせる。 */
    @Override
    public double getPassengersRidingOffset() {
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
                return new TemptGoal(this, 1, false, Ingredient.of(factory().food().stream().map(id -> PlatformStack.create(id, 1))
                        .filter(Optional::isPresent).map(stack -> ((PlatformStack) stack.get()).stack())));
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
    public boolean canBeLeashed(PlayerEntity player) {
        return false;
    }

    /** 親は、歩きやすさ（草の上か明るさ）だけを見る。山の石と雪では合わないので、呼ばない。 */
    @Override
    public boolean checkSpawnRules(IWorld level, SpawnReason reason) {
        return factory().maySpawn(BlockIds.of(level.getBlockState(blockPosition().below()).getBlock()), level.getRawBrightness(blockPosition(), 0),
                bound -> getRandom().nextInt(bound));
    }

    // ---- 繁殖

    @Override
    public boolean isFood(ItemStack stack) {
        return factory().food().contains(new PlatformStack(stack).itemId());
    }

    /** バニラは、クラスが同じなら相手にする。全種類で同じクラスなので、種類も比べる。 */
    @Override
    public boolean canMate(AnimalEntity other) {
        return other.getType() == getType() && super.canMate(other);
    }

    @SuppressWarnings("unchecked")
    private static EntityType<CrossForgeMob> typeOf(CrossForgeMob mob) {
        return (EntityType<CrossForgeMob>) mob.getType();
    }

    /** 場所と、子の年齢は、このあとバニラが同じものに決める。MOD の処理が読めるように、先に入れておく。 */
    @Override
    public AgeableEntity getBreedOffspring(ServerWorld level, AgeableEntity other) {
        CrossForgeMob child = typeOf(this).create(level);
        if (child != null && other instanceof CrossForgeMob) {
            child.setPos(getX(), getY(), getZ());
            child.setBaby(true);
            child.core.born(core, ((CrossForgeMob) other).core);
        }
        return child;
    }

    // ---- 倒されたとき

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        core.dropped();
    }

    // ---- 保存

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        CompoundNBT saved = new CompoundNBT();
        core.save(new SavedTag.Writer(saved));
        tag.put(CrossForgeBlockEntity.ROOT, saved);
    }

    /** {@code /summon} のように、前提MODの分が無ければ、初めの値のままにする。 */
    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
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
        return getEntityData().get(SYNCED);
    }

    MobPose pose(float partialTick) {
        float body = MathHelper.rotLerp(partialTick, yBodyRotO, yBodyRot);
        float head = MathHelper.rotLerp(partialTick, yHeadRotO, yHeadRot);
        boolean walking = isAlive() && !isPassenger();
        return new MobPose(body, MathHelper.wrapDegrees(head - body), MathHelper.lerp(partialTick, xRotO, xRot),
                walking ? animationPosition - animationSpeed * (1 - partialTick) : 0, walking ? Math.min(MathHelper.lerp(partialTick, animationSpeedOld, animationSpeed), 1) : 0,
                tickCount + partialTick, deathTime > 0 ? Math.min((deathTime + partialTick - 1) / 20, 1) : 0, isBaby(), onGround, stageScale());
    }

    private final class Host implements MobHost {
        @Override
        public EntityBackend.LivingHost living() {
            return PlatformEntities.host(CrossForgeMob.this);
        }

        @Override
        public CrossWorld world() {
            return new PlatformWorld(level);
        }

        @Override
        public int age() {
            return getAge();
        }

        @Override
        public void setAge(int ticks) {
            CrossForgeMob.this.setAge(ticks);
        }

        @Override
        public boolean hasCustomName() {
            return CrossForgeMob.this.hasCustomName();
        }

        @Override
        public void syncedChanged() {
            entityData.set(SYNCED, core.synced());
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
                if (player.isCreative() || player.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL) {
                    return false;
                }
            }
            return canSee(entity);
        }

        @Override
        public void strike(EntityBackend.LivingHost target, float amount) {
            PlatformEntities.entity(target).hurt(DamageSource.mobAttack(CrossForgeMob.this), amount);
        }

        @Override
        public void setMaxHealth(double max) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(max);
            setHealth(Math.min(getHealth(), getMaxHealth()));
        }

        @Override
        public boolean hasRoom(double dx, double dy, double dz, double width, double height) {
            double x = getX() + dx;
            double y = getY() + dy;
            double z = getZ() + dz;
            return PlayerActions.fits(level, CrossForgeMob.this, new AxisAlignedBB(x - width / 2, y, z - width / 2, x + width / 2, y + height, z + width / 2));
        }

        @Override
        public boolean mount(CrossPlayer rider) {
            PlayerEntity player = ((PlatformPlayer) rider).player();
            return player.level == level && player.isOnGround() && !player.isPassenger() && player.startRiding(CrossForgeMob.this);
        }

        @Override
        public Optional<CrossPlayer> rider() {
            return CrossForgeMob.this.rider().map(PlatformPlayer::new);
        }

        /** 0 にするだけだと、通信が遅れて何 tick 分もまとめて届いたときに、間に合わない。 */
        @Override
        public boolean softenFall(UUID rider) {
            PlayerEntity player = level.getPlayerByUUID(rider);
            if (player == null || player.isOnGround() || player.isInWater() || player.isPassenger()) {
                return false;
            }
            player.fallDistance = -30;
            return true;
        }
    }
}
