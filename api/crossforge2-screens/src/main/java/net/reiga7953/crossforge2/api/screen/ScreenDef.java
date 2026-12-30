package net.reiga7953.crossforge2.api.screen;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/**
 * 画面の定義。部品を並べてから {@link Screens#screen} に渡す。登録したあとで変えても、登録済みの画面には影響しない。
 * 座標は画面の左上からのドット数で、枠では、アイテムを描く 16 × 16 の左上を指す。枠の間隔は 18。
 */
public final class ScreenDef {
    private static final int MAX_WIDTH = 320;
    private static final int MAX_HEIGHT = 288;
    private static final int PITCH = 18;

    /**
     * 置いた枠。
     *
     * @param slots インベントリ。プレイヤーの持ち物なら null
     * @param index 枠の番号。プレイヤーの持ち物では、0 から 8 が手持ち、9 から 35 が上の 3 段
     */
    public record PlacedSlot(SlotsDef slots, int index, int x, int y) {
    }

    /**
     * 置いた矢印。
     *
     * @param value 進んだ量を読む関数
     * @param max   満ちる量を読む関数
     */
    public record PlacedArrow(int x, int y, ToLongFunction<CrossBlockEntity> value, ToLongFunction<CrossBlockEntity> max) {
    }

    /** 置いた、エネルギーの棒。 */
    public record PlacedEnergyBar(int x, int y, EnergyDef energy) {
    }

    /** 置いた、タンクの棒。 */
    public record PlacedTank(int x, int y, TankDef tank) {
    }

    /**
     * 置いた文字。
     *
     * @param keys  翻訳キー。index の番号のものを出す
     * @param index 出す番号を読む関数。keys が 1 つだけなら、いつも 0 を返す
     * @param args  翻訳の {@code %s} に順に入れる数を読む関数
     */
    public record PlacedText(int x, int y, List<String> keys, ToLongFunction<CrossBlockEntity> index, List<ToLongFunction<CrossBlockEntity>> args) {
    }

    /** 置いたボタン。keys と index は {@link PlacedText} と同じ。 */
    public record PlacedButton(int x, int y, int width, int height, List<String> keys, ToLongFunction<CrossBlockEntity> index, ButtonHandler handler) {
    }

    /** 置いた、見本の枠。 */
    public record PlacedSample(int x, int y, Function<CrossBlockEntity, Optional<Id>> shown, SampleHandler handler) {
    }

    /** 置いた、在庫の一覧。 */
    public record PlacedStock(int x, int y, int columns, int rows, Function<CrossBlockEntity, Map<Id, Long>> stock, StockHandler handler) {
    }

    /** マウスを重ねると説明を出す範囲。 */
    public record PlacedTooltip(int x, int y, int width, int height, String key, List<ToLongFunction<CrossBlockEntity>> args) {
    }

    private final int width;
    private final int height;
    private final List<PlacedSlot> placed = new ArrayList<>();
    private final List<PlacedArrow> arrows = new ArrayList<>();
    private final List<PlacedEnergyBar> energyBars = new ArrayList<>();
    private final List<PlacedTank> tanks = new ArrayList<>();
    private final List<PlacedText> texts = new ArrayList<>();
    private final List<PlacedButton> buttons = new ArrayList<>();
    private final List<PlacedSample> samples = new ArrayList<>();
    private final List<PlacedTooltip> tooltips = new ArrayList<>();
    private PlacedStock stock;

    private ScreenDef(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** 320 × 288 まで。高さが 240 を超えると、小さなウィンドウでは上下がはみ出す。 */
    public static ScreenDef create(int width, int height) {
        if (width < 1 || width > MAX_WIDTH || height < 1 || height > MAX_HEIGHT) {
            throw new IllegalArgumentException("画面の大きさは " + MAX_WIDTH + " × " + MAX_HEIGHT + " までです: " + width + " × " + height);
        }
        return new ScreenDef(width, height);
    }

    /** 枠を 1 つ置く。 */
    public ScreenDef slot(SlotsDef slots, int index, int x, int y) {
        placed.add(new PlacedSlot(Objects.requireNonNull(slots, "slots"), index, x, y));
        return this;
    }

    /** 枠を格子に並べる。番号は first から、左から右、上から下の順。 */
    public ScreenDef slots(SlotsDef slots, int first, int columns, int rows, int x, int y) {
        Objects.requireNonNull(slots, "slots");
        if (columns < 1 || rows < 1) {
            throw new IllegalArgumentException("列と段の数は 1 以上で指定します: " + columns + " × " + rows);
        }
        grid(slots, first, columns, rows, x, y);
        return this;
    }

    /** プレイヤーの持ち物の 36 枠。幅は 162、高さは 76。 */
    public ScreenDef playerInventory(int x, int y) {
        grid(null, 9, 9, 3, x, y);
        grid(null, 0, 9, 1, x, y + 58);
        return this;
    }

    /**
     * 加工の進み具合を表す、右向きの矢印。幅は 22、高さは 15 で、左から塗られる。max が 0 以下の間は空のまま。
     * 関数は、画面を開いている人がいる間だけ、毎 tick サーバー側で呼ばれる。読むだけにして、値を変えない。
     */
    public ScreenDef arrow(int x, int y, ToLongFunction<CrossBlockEntity> value, ToLongFunction<CrossBlockEntity> max) {
        arrows.add(new PlacedArrow(x, y, Objects.requireNonNull(value, "value"), Objects.requireNonNull(max, "max")));
        return this;
    }

    /**
     * 蓄えたエネルギーを表す、縦の棒。幅は 16、高さは 60 で、下から塗られる。枠と同じく、まわりに 1 ドットの縁が付く。
     * マウスを重ねると、{@code 2,500 / 10,000 FE} のように、蓄えた量と蓄えられる量を出す。
     *
     * @param energy {@code BlockEntityDef.energy} に渡したものと同じ実体
     */
    public ScreenDef energyBar(int x, int y, EnergyDef energy) {
        energyBars.add(new PlacedEnergyBar(x, y, Objects.requireNonNull(energy, "energy")));
        return this;
    }

    /**
     * タンクの中身を表す、縦の棒。大きさと縁は {@link #energyBar} と同じで、液体の色で下から塗られる。
     * マウスを重ねると、液体の名前と、入っている量と、入る量を出す。
     *
     * @param tank {@code BlockEntityDef.tank} に渡したものと同じ実体
     */
    @Requires("screen.controls")
    public ScreenDef tank(int x, int y, TankDef tank) {
        tanks.add(new PlacedTank(x, y, Objects.requireNonNull(tank, "tank")));
        return this;
    }

    /**
     * 文字。左上が x と y。サーバーが読むのは数だけで、文にするのはクライアントなので、見る人の言語で出る。
     * 関数の呼ばれ方は {@link #arrow} と同じ。
     *
     * @param key  翻訳キー
     * @param args 翻訳の {@code %s} に順に入れる数を読む関数。3 桁ごとにコンマで区切る
     */
    @Requires("screen.controls")
    public ScreenDef text(int x, int y, String key, List<ToLongFunction<CrossBlockEntity>> args) {
        texts.add(new PlacedText(x, y, List.of(key), be -> 0, List.copyOf(args)));
        return this;
    }

    /** 状態で替わる文字。止まっている理由などに使う。index が範囲の外なら、何も出さない。 */
    @Requires("screen.controls")
    public ScreenDef choice(int x, int y, List<String> keys, ToLongFunction<CrossBlockEntity> index) {
        texts.add(new PlacedText(x, y, List.copyOf(keys), Objects.requireNonNull(index, "index"), List.of()));
        return this;
    }

    /**
     * ボタン。文字は {@link #choice} と同じ決まりで選び、中央に出す。はみ出しても切らないので、長い翻訳でも収まる幅にする。
     *
     * @param handler 押したときの処理。サーバー側で呼ばれる
     */
    @Requires("screen.controls")
    public ScreenDef button(int x, int y, int width, int height, List<String> keys, ToLongFunction<CrossBlockEntity> index, ButtonHandler handler) {
        buttons.add(new PlacedButton(x, y, width, height, List.copyOf(keys), Objects.requireNonNull(index, "index"),
                Objects.requireNonNull(handler, "handler")));
        return this;
    }

    /**
     * 見本の枠。運ぶものを選ぶフィルターなどに使う。見た目は枠と同じだが、アイテムは入らず、種類だけを見せる。
     * 押しても、カーソルに持っているアイテムは減らない。シフトクリック、数字キー、ドラッグ、ダブルクリックの対象にもならない。
     *
     * @param shown   見せるアイテムの ID を読む関数。呼ばれ方は {@link #arrow} と同じ。ゲームに登録されていない ID は、空と同じに見える
     * @param handler 押したときの処理。サーバー側で呼ばれる。決めたものは自分で保存する
     */
    @Requires("screen.controls")
    public ScreenDef sample(int x, int y, Function<CrossBlockEntity, Optional<Id>> shown, SampleHandler handler) {
        samples.add(new PlacedSample(x, y, Objects.requireNonNull(shown, "shown"), Objects.requireNonNull(handler, "handler")));
        return this;
    }

    /** この範囲にマウスを重ねると出す説明。文字の決まりは {@link #text} と同じ。先に置いた部品のものが優先される。 */
    @Requires("screen.controls")
    public ScreenDef tooltip(int x, int y, int width, int height, String key, List<ToLongFunction<CrossBlockEntity>> args) {
        tooltips.add(new PlacedTooltip(x, y, width, height, Objects.requireNonNull(key, "key"), List.copyOf(args)));
        return this;
    }

    /**
     * 在庫の一覧。物を 1 つ選び、数を決めて、頼む。1 つの画面に 1 つだけ置ける。
     * 上から、在庫の格子、ページの送りと選んだ物、数を増減するボタンと頼むボタン。幅は 18 × columns、高さは 27 × rows + 36。
     * 見ているページ、選んだ物、頼む数は、画面を開いている人ごとに分かれ、閉じると消える。
     *
     * @param columns 9 から 16
     * @param rows    1 から 8
     * @param stock   一覧に出す物と数を読む関数。呼ばれ方は {@link #arrow} と同じで、開いている人ごとに呼ばれるので、数えた結果は覚えておく。
     *                並びは返した Map の順。人が押す前に並びが変わると、違う物を選んでしまうので、いつも同じ順にする。
     *                0 個の物も出る。ゲームに登録されていない ID は、空の枠に見える
     * @param handler 頼むボタンを押したときの処理。選んだ物が、そのときの一覧に無ければ呼ばれない
     * @throws IllegalStateException 2 つ目を置いた場合
     */
    @Requires("screen.stock")
    public ScreenDef stock(int x, int y, int columns, int rows, Function<CrossBlockEntity, Map<Id, Long>> stock, StockHandler handler) {
        if (columns < 9 || columns > 16 || rows < 1 || rows > 8) {
            throw new IllegalArgumentException("在庫の一覧は、9 から 16 列、1 から 8 段で指定します: " + columns + " × " + rows);
        }
        if (this.stock != null) {
            throw new IllegalStateException("在庫の一覧は、1 つの画面に 1 つだけ置けます");
        }
        this.stock = new PlacedStock(x, y, columns, rows, Objects.requireNonNull(stock, "stock"), Objects.requireNonNull(handler, "handler"));
        return this;
    }

    private void grid(SlotsDef slots, int first, int columns, int rows, int x, int y) {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                placed.add(new PlacedSlot(slots, first + row * columns + column, x + column * PITCH, y + row * PITCH));
            }
        }
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** 置いた枠。置いた順。 */
    public List<PlacedSlot> placedSlots() {
        return List.copyOf(placed);
    }

    /** 置いた矢印。置いた順。 */
    public List<PlacedArrow> placedArrows() {
        return List.copyOf(arrows);
    }

    /** 置いた、エネルギーの棒。置いた順。 */
    public List<PlacedEnergyBar> placedEnergyBars() {
        return List.copyOf(energyBars);
    }

    /** 置いた、タンクの棒。置いた順。 */
    public List<PlacedTank> placedTanks() {
        return List.copyOf(tanks);
    }

    /** 置いた文字。置いた順。 */
    public List<PlacedText> placedTexts() {
        return List.copyOf(texts);
    }

    /** 置いたボタン。置いた順。 */
    public List<PlacedButton> placedButtons() {
        return List.copyOf(buttons);
    }

    /** 置いた、見本の枠。置いた順。 */
    public List<PlacedSample> placedSamples() {
        return List.copyOf(samples);
    }

    /** 置いた、在庫の一覧。無ければ空。 */
    public Optional<PlacedStock> placedStock() {
        return Optional.ofNullable(stock);
    }

    /** 説明を出す範囲。置いた順。 */
    public List<PlacedTooltip> placedTooltips() {
        return List.copyOf(tooltips);
    }
}
