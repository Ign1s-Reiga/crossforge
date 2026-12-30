package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.reiga7953.crossforge2.api.Id;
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
final class CrossForgeMob extends SeatedMob {
    private static final Id GRASS = Id.of("minecraft", "grass_block");

    final MobCore core;

    CrossForgeMob(EntityType<? extends CrossForgeMob> type, Level level) {
        super(type, level);
        core = factory().create(new Host(this));
        getEntityData().set(SYNCED, core.synced());
    }

    @SuppressWarnings("unchecked")
    static EntityType<CrossForgeMob> typeOf(Animal mob) {
        return (EntityType<CrossForgeMob>) mob.getType();
    }

    @Override
    MobFactory factory() {
        return MobKind.of(getType()).factory;
    }

    @Override
    MobCore core() {
        return core;
    }

    /** Forge の 1.21.6 からは、親が Levels という入れ子のクラスを持つので、パッケージから書く。 */
    private static Level level(Entity entity) {
        return net.reiga7953.crossforge2.runtime.platform.Levels.of(entity);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level(this).isClientSide() && isAlive()) {
            core.serverTick();
        }
    }

    /** 送る値が変わると、体の大きさも変わる。サーバーとクライアントの両方で呼ばれる。 */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SYNCED.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    boolean maySpawn(LevelAccessor level, boolean asAnimal) {
        return factory().maySpawn(asAnimal ? GRASS : BlockIds.of(level.getBlockState(blockPosition().below()).getBlock()),
                asAnimal ? 15 : level.getRawBrightness(blockPosition(), 0), bound -> getRandom().nextInt(bound));
    }

    // ---- 乗る

    /** 鞍などのバニラのアイテム。MOD のアイテムは、アイテムの側が受ける。 */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        UseResult result = CrossForgeRuntime.get().useVanillaItemOnMob(new PlatformPlayer(player), PlatformEntities.host(this),
                new PlatformStack(player.getItemInHand(hand)), NativeValues.hand(hand), new PlatformWorld(level(this)));
        return result == UseResult.PASS ? super.mobInteract(player, hand) : NativeValues.result(result);
    }

    @Override
    public void travel(Vec3 input) {
        if (!carried()) {
            super.travel(input);
        }
    }

    /** 共通部が動きを決める間は、その速さで動かす。位置の計算は、いつもサーバーだけでする。 @return 動かしたら true */
    private boolean carried() {
        if (level(this).isClientSide()) {
            return false;
        }
        Vec3 speed = getDeltaMovement();
        Optional<MobCore.Move> found = core.move(new MobCore.Motion(Position.of(getX(), getY(), getZ()), speed.x, speed.y, speed.z, getYRot(), net.reiga7953.crossforge2.runtime.platform.Levels.onGround(this), isInWater(), horizontalCollision),
                rider().map(player -> new MobCore.RideInput(forward(player), player.getYRot(), player.getXRot())));
        if (!found.isPresent()) {
            return false;
        }
        MobCore.Move move = found.get();
        setDeltaMovement(move.vx(), move.vy(), move.vz());
        setYRot(move.yaw());
        move(MoverType.SELF, getDeltaMovement());
        fallDistance = 0;
        // 毎 tick 送る。送らないと、3 tick に 1 回になる
        SentEveryTick.mark(this);
        return true;
    }

    private Optional<ServerPlayer> rider() {
        return getPassengers().stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).findFirst();
    }

    /** 乗っている間は、止まっていても、体を頭と同じ向きにする。バニラは、頭だけを先に回す。 */
    @Override
    public void tick() {
        super.tick();
        if (isVehicle()) {
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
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
        return switch (behavior) {
            case SWIM -> new FloatGoal(this);
            case PANIC -> new PanicGoal(this, 1.4);
            case BREED -> new BreedGoal(this, 1);
            case TEMPT -> tempt(1);
            case FOLLOW_PARENT -> new FollowParentGoal(this, 1.1);
            case WANDER -> new WaterAvoidingRandomStrollGoal(this, 1);
            case WATCH_PLAYERS -> new LookAtPlayerGoal(this, Player.class, 6);
            case LOOK_AROUND -> new RandomLookAroundGoal(this);
        };
    }

    /** ひもは、バニラの MobRenderer が描く版がある。どの版でも、つなげないことにそろえる。 */
    public boolean canBeLeashed() {
        return false;
    }

    /** 1.20.6 までの、上と同じもの。片方の版にしか無いので、どちらにも @Override は付けない。 */
    public boolean canBeLeashed(Player player) {
        return false;
    }

    // ---- 繁殖

    @Override
    public boolean isFood(ItemStack stack) {
        return factory().food().contains(new PlatformStack(stack).itemId());
    }

    /** バニラは、クラスが同じなら相手にする。全種類で同じクラスなので、種類も比べる。 */
    @Override
    public boolean canMate(Animal other) {
        return other.getType() == getType() && super.canMate(other);
    }

    /** 場所と、子の年齢は、このあとバニラが同じものに決める。MOD の処理が読めるように、先に入れておく。 */
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        CrossForgeMob child = create(typeOf(this), level);
        if (child != null && other instanceof CrossForgeMob partner) {
            child.setPos(position());
            child.setBaby(true);
            child.core.born(core, partner.core);
        }
        return child;
    }

    // ---- 音

    private SoundEvent sound(MobFactory.Sound kind, SoundEvent otherwise) {
        return factory().sound(kind).flatMap(PlatformSound::find).orElse(otherwise);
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
        float body = Mth.rotLerp(partialTick, yBodyRotO, yBodyRot);
        float head = Mth.rotLerp(partialTick, yHeadRotO, yHeadRot);
        boolean walking = isAlive() && !isPassenger();
        return new MobPose(body, Mth.wrapDegrees(head - body), Mth.lerp(partialTick, xRotO, getXRot()),
                walking ? WalkedDistance.position(this, partialTick) : 0, walking ? Math.min(WalkedDistance.speed(this, partialTick), 1) : 0,
                tickCount + partialTick, deathTime > 0 ? Math.min((deathTime + partialTick - 1) / 20, 1) : 0, isBaby(), net.reiga7953.crossforge2.runtime.platform.Levels.onGround(this), stageScale());
    }

    private record Host(CrossForgeMob mob) implements MobHost {
        @Override
        public EntityBackend.LivingHost living() {
            return PlatformEntities.host(mob);
        }

        @Override
        public CrossWorld world() {
            return new PlatformWorld(level(mob));
        }

        @Override
        public int age() {
            return mob.getAge();
        }

        @Override
        public void setAge(int ticks) {
            mob.setAge(ticks);
        }

        @Override
        public boolean hasCustomName() {
            return mob.hasCustomName();
        }

        @Override
        public void syncedChanged() {
            mob.getEntityData().set(SYNCED, mob.core.synced());
        }

        @Override
        public void drop(CrossItemStack stack) {
            PlatformEntities.drop(mob, stack);
        }

        @Override
        public void remove() {
            mob.discard();
        }

        @Override
        public boolean canAttack(EntityBackend.LivingHost target) {
            LivingEntity entity = PlatformEntities.entity(target);
            return !(entity instanceof Player player && (player.isCreative() || player.isSpectator() || level(mob).getDifficulty() == Difficulty.PEACEFUL))
                    && mob.hasLineOfSight(entity);
        }

        @Override
        public void strike(EntityBackend.LivingHost target, float amount) {
            MagicDamage.strike(mob, PlatformEntities.entity(target), amount);
        }

        @Override
        public void setMaxHealth(double max) {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(max);
            mob.setHealth(Math.min(mob.getHealth(), mob.getMaxHealth()));
        }

        @Override
        public boolean hasRoom(double dx, double dy, double dz, double width, double height) {
            double x = mob.getX() + dx;
            double y = mob.getY() + dy;
            double z = mob.getZ() + dz;
            return PlayerActions.fits(level(mob), mob, new AABB(x - width / 2, y, z - width / 2, x + width / 2, y + height, z + width / 2));
        }

        @Override
        public boolean mount(CrossPlayer rider) {
            Player player = ((PlatformPlayer) rider).player();
            return level(player) == level(mob) && net.reiga7953.crossforge2.runtime.platform.Levels.onGround(player) && !player.isPassenger() && player.startRiding(mob);
        }

        @Override
        public Optional<CrossPlayer> rider() {
            return mob.rider().map(PlatformPlayer::new);
        }

        /** 0 にするだけだと、通信が遅れて何 tick 分もまとめて届いたときに、間に合わない。 */
        @Override
        public boolean softenFall(UUID rider) {
            Player player = level(mob).getPlayerByUUID(rider);
            if (player == null || net.reiga7953.crossforge2.runtime.platform.Levels.onGround(player) || player.isInWater() || player.isPassenger()) {
                return false;
            }
            player.fallDistance = -30;
            return true;
        }
    }
}
