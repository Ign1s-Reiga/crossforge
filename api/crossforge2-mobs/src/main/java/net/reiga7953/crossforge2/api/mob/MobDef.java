package net.reiga7953.crossforge2.api.mob;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.blockentity.DataField;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 生き物の定義。値を積んでから {@link Mobs#mob} に渡す。登録したあとで変えても、登録済みのものには影響しない。
 *
 * <p>処理はサーバー側でだけ呼ばれる。倒されたときは、{@link #onDrops} で決めた物だけを落とす。
 */
public final class MobDef {
    private double width = 0.9;
    private double height = 0.9;
    private double health = 10;
    private double speed = 0.25;
    private List<MobBehavior> behaviors = List.of();
    private List<String> food = List.of();
    private String ambientSound;
    private String hurtSound;
    private String deathSound;
    private final List<DataField<?>> dataFields = new ArrayList<>();
    private DataField<String> textureField;
    private MobHandler spawnHandler;
    private MobHandler serverTickHandler;
    private BreedHandler breedHandler;
    private DataField<Integer> stageField;
    private List<MobStage> stages = List.of();
    private MobHandler dropsHandler;
    private MobRide ride;

    private MobDef() {
    }

    public static MobDef create() {
        return new MobDef();
    }

    /** 同じ内容の、別の定義。共通の設定から複数の生き物を作るときに使う。 */
    public MobDef copy() {
        MobDef copy = new MobDef();
        copy.width = width;
        copy.height = height;
        copy.health = health;
        copy.speed = speed;
        copy.behaviors = behaviors;
        copy.food = food;
        copy.ambientSound = ambientSound;
        copy.hurtSound = hurtSound;
        copy.deathSound = deathSound;
        copy.dataFields.addAll(dataFields);
        copy.textureField = textureField;
        copy.spawnHandler = spawnHandler;
        copy.serverTickHandler = serverTickHandler;
        copy.breedHandler = breedHandler;
        copy.stageField = stageField;
        copy.stages = stages;
        copy.dropsHandler = dropsHandler;
        copy.ride = ride;
        return copy;
    }

    /** 体の幅と高さ（ブロック）。どちらも 0.1 から 8。初めの値は 0.9 と 0.9。子は半分になる。 */
    public MobDef size(double width, double height) {
        this.width = width;
        this.height = height;
        return this;
    }

    /** 体力の最大。1 から 1,024。初めの値は 10。 */
    public MobDef health(double max) {
        this.health = max;
        return this;
    }

    /**
     * 成長の段。大きさ、当たり判定、体力の最大、影、絵が、段で変わる。{@link #health} の代わりに、段の体力を使う。
     *
     * <p>値を変えると、その場で体が変わる。壁に埋まらないように、先に {@link CrossMob#hasRoom} で確かめる。
     * いまの体力は増えない。増やすのは {@code CrossLiving.heal}。新しい最大を超えていれば、最大まで下がる。
     *
     * @param field  段の番号（0 から）を持つ項目。{@code synced()} を付けて、{@link #data} にも渡す
     * @param stages 番号の順
     */
    @Requires("mob.stages")
    public MobDef stages(DataField<Integer> field, MobStage... stages) {
        this.stageField = Objects.requireNonNull(field, "field");
        this.stages = List.of(stages);
        return this;
    }

    /** 歩く速さの目安。0 から 2。初めの値は 0.25 で、バニラのニワトリと同じ。牛は 0.2。 */
    public MobDef speed(double blocksPerTick) {
        this.speed = blocksPerTick;
        return this;
    }

    /** 動き。先に書いたものを優先する。 */
    @Requires("mob.behavior")
    public MobDef behaviors(MobBehavior... order) {
        this.behaviors = List.of(order);
        return this;
    }

    /** 繁殖に使い、{@link MobBehavior#TEMPT} で寄ってくるアイテム。{@code cf:} の ID で書く。 */
    @Requires("mob.breed")
    public MobDef food(String... cfItemIds) {
        this.food = List.of(cfItemIds);
        return this;
    }

    /** 鳴き声、ダメージを受けた声、倒れた声。{@code cf:} の ID で書く。例: {@code cf:entity.chicken.ambient} */
    public MobDef sounds(String ambient, String hurt, String death) {
        this.ambientSound = Objects.requireNonNull(ambient, "ambient");
        this.hurtSound = Objects.requireNonNull(hurt, "hurt");
        this.deathSound = Objects.requireNonNull(death, "death");
        return this;
    }

    /** 保存する値を足す。{@code synced()} を付けた値は、見えているクライアントにも届く。{@code keptOnItem()} は使えない。 */
    public MobDef data(DataField<?>... fields) {
        dataFields.addAll(List.of(fields));
        return this;
    }

    /**
     * この値と同じ名前の画像を使う。モデルの JSON の {@code textures} に無い値なら、その最初のものを使う。
     *
     * @param field {@code synced()} を付けて、{@link #data} にも渡した文字列
     */
    @Requires("mob.model")
    public MobDef texturedBy(DataField<String> field) {
        this.textureField = Objects.requireNonNull(field, "field");
        return this;
    }

    /** 自然に湧いたときと、コマンドで出したときの、最初の tick の処理。1 体につき 1 回。{@link Mobs#spawn} と繁殖では呼ばれない。 */
    public MobDef onSpawn(MobHandler handler) {
        this.spawnHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** 毎 tick の処理。チャンクが動いている間だけ呼ばれる。 */
    public MobDef onServerTick(MobHandler handler) {
        this.serverTickHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * 倒されたときの処理。{@link CrossMob#drop} で、落とす物を出す。
     * バニラと同じく、ゲームの設定で落とさないとき、子が倒れたとき、{@link CrossMob#remove} で消したときは呼ばれない。
     */
    @Requires("mob.combat")
    public MobDef onDrops(MobHandler handler) {
        this.dropsHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * 人が乗れるようにする。乗せるのは {@link CrossMob#mount}。乗っている人は、前のキーで見ている向きへ進み、しゃがむキーで降りる。
     * 地上で 15 度より上を見て進むと飛び立ち、空中でキーを離すと、その場に浮く。
     *
     * <p>動きはサーバーが計算し、乗っている間は {@link #behaviors} と {@link CrossMob#walkTo} などの指示が止まる。
     */
    @Requires("mob.ride")
    public MobDef rideable(MobRide ride) {
        this.ride = Objects.requireNonNull(ride, "ride");
        return this;
    }

    /** 子が生まれるときの処理。子の {@code age} は、このあとバニラが決める。 */
    @Requires("mob.breed")
    public MobDef onBreed(BreedHandler handler) {
        this.breedHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    public double width() {
        return width;
    }

    public double height() {
        return height;
    }

    public double maxHealth() {
        return health;
    }

    public double blocksPerTick() {
        return speed;
    }

    public List<MobBehavior> behaviorOrder() {
        return behaviors;
    }

    public List<String> foodIds() {
        return food;
    }

    /** 未設定なら null。 */
    public String ambientSound() {
        return ambientSound;
    }

    /** 未設定なら null。 */
    public String hurtSound() {
        return hurtSound;
    }

    /** 未設定なら null。 */
    public String deathSound() {
        return deathSound;
    }

    public List<DataField<?>> dataFields() {
        return List.copyOf(dataFields);
    }

    /** 未設定なら null。 */
    public DataField<String> textureField() {
        return textureField;
    }

    /** 未設定なら null。 */
    public MobHandler spawnHandler() {
        return spawnHandler;
    }

    /** 未設定なら null。 */
    public MobHandler serverTickHandler() {
        return serverTickHandler;
    }

    /** 未設定なら null。 */
    public BreedHandler breedHandler() {
        return breedHandler;
    }

    /** 未設定なら null。 */
    public DataField<Integer> stageField() {
        return stageField;
    }

    public List<MobStage> stageList() {
        return stages;
    }

    /** 未設定なら null。 */
    public MobHandler dropsHandler() {
        return dropsHandler;
    }

    /** 未設定なら null。 */
    public MobRide ride() {
        return ride;
    }
}
