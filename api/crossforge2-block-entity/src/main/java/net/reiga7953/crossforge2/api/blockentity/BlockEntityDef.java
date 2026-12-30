package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Requires;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * ブロックエンティティの定義。値を積んでから {@link BlockEntities#attach} に渡す。
 * 登録したあとで変えても、登録済みのものには影響しない。
 *
 * <p>処理はサーバー側でだけ呼ばれる。壊すと、インベントリの中身をすべて落とす。
 */
public final class BlockEntityDef {
    private final List<DataField<?>> dataFields = new ArrayList<>();
    private final List<SlotsDef> itemSlots = new ArrayList<>();
    private EnergyDef energy;
    private final List<TankDef> tanks = new ArrayList<>();
    private BlockEntityHandler serverTickHandler;
    private BlockEntityHandler loadHandler;
    private BlockEntityHandler unloadHandler;
    private BlockEntityHandler neighborHandler;
    private PlacedHandler placedHandler;
    private SideLevel redstoneOutput;
    private boolean beams;

    private BlockEntityDef() {
    }

    public static BlockEntityDef create() {
        return new BlockEntityDef();
    }

    /** 同じ内容の、別の定義。共通の設定から複数のブロックを作るときに使う。 */
    public BlockEntityDef copy() {
        BlockEntityDef copy = new BlockEntityDef();
        copy.dataFields.addAll(dataFields);
        copy.itemSlots.addAll(itemSlots);
        copy.energy = energy;
        copy.tanks.addAll(tanks);
        copy.serverTickHandler = serverTickHandler;
        copy.loadHandler = loadHandler;
        copy.unloadHandler = unloadHandler;
        copy.neighborHandler = neighborHandler;
        copy.placedHandler = placedHandler;
        copy.redstoneOutput = redstoneOutput;
        copy.beams = beams;
        return copy;
    }

    /** 保存する値を足す。 */
    public BlockEntityDef data(DataField<?>... fields) {
        dataFields.addAll(List.of(fields));
        return this;
    }

    /** インベントリを足す。名前が違えば、いくつでも足せる。 */
    @Requires("blockentity.items")
    public BlockEntityDef items(SlotsDef slots) {
        itemSlots.add(Objects.requireNonNull(slots, "slots"));
        return this;
    }

    /** エネルギーを蓄えられるようにする。1 回だけ。壊すと、{@link EnergyDef#keptOnItem} が無ければ、蓄えた分は消える。 */
    @Requires("transfer.energy")
    public BlockEntityDef energy(EnergyDef energy) {
        if (this.energy != null) {
            throw new IllegalArgumentException("エネルギーを蓄える所は 1 つだけです: " + this.energy + ", " + energy);
        }
        this.energy = Objects.requireNonNull(energy, "energy");
        return this;
    }

    /** 液体のタンクを足す。名前が違えば、いくつでも足せる。壊すと、{@link TankDef#keptOnItem} が無ければ、中身は消える。 */
    @Requires("transfer.fluid")
    public BlockEntityDef tank(TankDef tank) {
        tanks.add(Objects.requireNonNull(tank, "tank"));
        return this;
    }

    /** 毎 tick の処理。チャンクが動いている間だけ呼ばれる。 */
    @Requires("blockentity.tick")
    public BlockEntityDef onServerTick(BlockEntityHandler handler) {
        this.serverTickHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /** 置いたか、読み込まれたあとの、最初の tick の処理。{@link #onServerTick} より先に 1 回だけ呼ばれる。 */
    @Requires("blockentity.tick")
    public BlockEntityDef onLoad(BlockEntityHandler handler) {
        this.loadHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * 壊れたか、チャンクが外れたときの処理。{@link #onLoad} の時期を過ぎたものに 1 回だけ呼ばれ、このあとはどの処理も呼ばれない。
     * {@code be} で使えるのは {@code get}、{@code cache}、{@code position} だけ。
     */
    @Requires("blockentity.tick")
    public BlockEntityDef onUnload(BlockEntityHandler handler) {
        this.unloadHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * 隣のブロックが変わったあとの、次の tick の処理。同じ tick の変化は 1 回にまとめる。{@link #onServerTick} より先に呼ばれる。
     * 自分の状態を変えると、隣にだけ知らせが届き、自分には届かない。結果が前と同じなら何も変えないように書けば、知らせはそこで止まる。
     */
    @Requires("blockentity.tick")
    public BlockEntityDef onNeighborChanged(BlockEntityHandler handler) {
        this.neighborHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * プレイヤーが置いた直後の処理。{@link #onLoad} より先に呼ばれる。ほかの MOD の機械が、プレイヤーとして置いたときも呼ばれる。
     * ディスペンサー、コマンド、{@code setBlockState}、{@code replaceBlock} で置いたときは呼ばれない。
     */
    @Requires("blockentity.placed")
    public BlockEntityDef onPlaced(PlacedHandler handler) {
        this.placedHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    /**
     * 隣に出すレッドストーンの信号。状態か保存した値が変わったときに 6 面を計算して覚え、変わった面があれば隣に知らせる。
     * 出すのは弱い信号だけで、ブロックを通しては伝わらない。
     */
    @Requires("blockentity.redstone-output")
    public BlockEntityDef redstoneOutput(SideLevel rule) {
        this.redstoneOutput = Objects.requireNonNull(rule, "rule");
        return this;
    }

    /** 光線を出せるようにする。出すものは {@link CrossBlockEntity#setBeams} で決める。 */
    @Requires("render.beam")
    public BlockEntityDef beams() {
        this.beams = true;
        return this;
    }

    public List<DataField<?>> dataFields() {
        return List.copyOf(dataFields);
    }

    public List<SlotsDef> itemSlots() {
        return List.copyOf(itemSlots);
    }

    /** 未設定なら空。 */
    public Optional<EnergyDef> energyDef() {
        return Optional.ofNullable(energy);
    }

    public List<TankDef> tanks() {
        return List.copyOf(tanks);
    }

    /** 未設定なら null。 */
    public BlockEntityHandler serverTickHandler() {
        return serverTickHandler;
    }

    /** 未設定なら null。 */
    public BlockEntityHandler loadHandler() {
        return loadHandler;
    }

    /** 未設定なら null。 */
    public BlockEntityHandler unloadHandler() {
        return unloadHandler;
    }

    /** 未設定なら null。 */
    public BlockEntityHandler neighborHandler() {
        return neighborHandler;
    }

    /** 未設定なら null。 */
    public PlacedHandler placedHandler() {
        return placedHandler;
    }

    /** 未設定なら空。 */
    public Optional<SideLevel> redstoneOutput() {
        return Optional.ofNullable(redstoneOutput);
    }

    public boolean hasBeams() {
        return beams;
    }
}
