# 向きやデータを持つブロック

置いた向きを覚えるブロックや、アイテムを保存する箱の作り方です。[最初の MOD](README.md) に足す形で書きます。

どの例も、すべてのターゲットで同じように動きます。

## 向きと、切り替わる状態

かまどのように、置いた人のほうを向くランプを作ります。右クリックで点いたり消えたりします。

`MyMod.java` に書き足します。

```java
// import に足す
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.Placement;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;

// クラスの中に置く
private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
private static final BlockProperty<Boolean> LIT = BlockProperty.bool("lit");

// onInitialize の中に置く
r.block("lamp", BlockDef.create(BlockMaterial.METAL)
        .facing(FACING, Placement.TOWARD_PLAYER)
        .property(LIT)
        .light(state -> state.get(LIT) ? 15 : 0)
        .onUse(use -> {
            if (use.isClientWorld()) return UseResult.SUCCESS;
            CrossBlockState state = use.world().blockState(use.position()).get();
            use.world().setBlockState(use.position(), state.with(LIT, !state.get(LIT)));
            return UseResult.SUCCESS;
        }));
```

- 状態の項目（`BlockProperty`）は、定数に置きます。読み書きするときも、定義に渡したものと同じ定数を使います。
- 初めの値は、真偽値が `false`、整数が最小値、向きが北です。
- `CrossBlockState` は変わらない値です。`with` は、1 項目だけを変えた別の状態を返します。ワールドに反映するのは `setBlockState` です。
- `light` は、状態ごとの明るさです。0 から 15 で、状態が変わると周りの明るさも変わります。
- `blockState` は、読み込まれていない場所では空を返します。右クリックされたブロックは必ず読み込まれているので、上の例では `get()` で取り出しています。
- 項目の名前と値はワールドに保存されます。MOD を公開したあとは、名前も、値の範囲も、足した順も変えないでください。

使える項目と、置いたときの向きの決め方は [reference.md](reference.md#ブロックの状態) にあります。

### 見た目

状態ごとのモデルは、`src/common/resources/crossforge/blockstates/<ブロックの名前>.json` に書きます。

**`blockstates/lamp.json`**

```json
{
  "rotate": { "horizontal": "facing" },
  "models": [
    { "when": { "lit": "false" }, "model": "mymod:lamp" },
    { "when": { "lit": "true" }, "model": "mymod:lamp_on" }
  ]
}
```

**`models/block/lamp.json`**

```json
{
  "type": "crossforge:cube",
  "texture": "mymod:lamp_side",
  "textures": { "north": "mymod:lamp_front" }
}
```

**`models/block/lamp_on.json`**

```json
{
  "type": "crossforge:cube",
  "texture": "mymod:lamp_side",
  "textures": { "north": "mymod:lamp_front_on" }
}
```

- モデルは北を向いた形で作ります。`rotate` を書くと、状態の向きに合わせて回ります。`BlockProperty.horizontal` の項目なら `horizontal`、`BlockProperty.direction` の項目なら `direction` と書きます。
- `when` の値は、引用符で囲みます。1 つの `when` に 2 つ以上書くと、すべてに合うときだけ出ます。`when` を省いたモデルは、いつも出ます。
- 手に持ったときの見た目は、ブロックと同じ名前のモデル（ここでは `lamp`）になります。
- 画像は `textures/block/` に置きます。ここでは `lamp_side.png`、`lamp_front.png`、`lamp_front_on.png` の 3 枚です。

`blockstates` に書いた項目の名前と値が、Java の定義と合っているかは、ビルドでは調べられません。違っていると、ゲームの中でブロック全体が紫と黒の模様になり、ログに `Unknown property` などと出ます。

立方体でない形と、レッドストーンの出力は、[隣とつながるブロック](#隣とつながるブロック) で説明します。

## データとインベントリ

値とアイテムを持つブロックを作ります。`crossforge.toml` の `modules` に `block-entity` を足します。

```toml
modules = ["core", "item-data", "events", "registry", "block-entity"]
```

### 木箱

置いた人のほうを向き、9 個の枠と、開けた回数を持つ木箱です。右クリックで持っているものを入れ、素手なら取り出します。

```java
// import に足す
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.ItemStorage;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.event.BlockUseContext;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.CrossBlock;

// クラスの中に置く
private static final DataField<Integer> USED = DataField.of("used", DataType.INT, 0);
private static final SlotsDef SLOTS = SlotsDef.create("slots", 9);
private static Handle<CrossBlockEntityType> crateType;

// onInitialize の中に置く
Handle<CrossBlock> crate = r.block("crate", BlockDef.create(BlockMaterial.WOOD)
        .facing(FACING, Placement.TOWARD_PLAYER)
        .onUse(MyMod::useCrate));
crateType = ctx.module(BlockEntities.class).attach(crate, BlockEntityDef.create().data(USED).items(SLOTS));

// クラスの中に置く
private static UseResult useCrate(BlockUseContext use) {
    if (use.isClientWorld()) return UseResult.SUCCESS;
    CrossBlockEntity be = crateType.get().at(use.world(), use.position()).get();
    be.set(USED, be.get(USED) + 1);
    ItemStorage items = be.items(SLOTS);
    boolean taking = use.stack().isEmpty();
    for (int slot = 0; slot < items.size(); slot++) {
        if (!taking) {
            use.stack().shrink(items.insert(slot, use.stack()));
        } else if (items.giveTo(use.player(), slot) > 0) {
            break;
        }
    }
    return UseResult.SUCCESS;
}
```

見た目は、ランプと同じように `blockstates/crate.json` と `models/block/crate.json` に書きます。これで、次のことが全部のターゲットで動きます。

- 中身と値がワールドに保存される。ブロックの状態を変えても残る。
- 壊すと、手でも爆発でも、中身がすべて落ちる。ピストンでは動かせない。
- ホッパーとほかの MOD が、どの面からも出し入れできる。

`DataField`、`SlotsDef`、`BlockProperty` は `static final` の定数に置き、定義に渡したものと同じものを読み書きにも使います。`DataField` と `SlotsDef` の名前、`DataField` の型、枠の番号は、ワールドに保存されるので、MOD を公開したあとは変えないでください。

`CrossBlockEntity` と `ItemStorage` は、その処理の中だけで使えます。フィールドに残さず、`at` で取り直してください。

### 木箱に画面を付ける

右クリックで、チェストのような画面を開くようにします。`crossforge.toml` の `modules` に `screens` を足します。

```toml
modules = ["core", "item-data", "events", "registry", "block-entity", "screens"]
```

```java
// import に足す
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;

// クラスの中に置く
private static Handle<CrossScreen> crateScreen;

// onInitialize の中の、crateType を登録した後に置く
crateScreen = ctx.module(Screens.class).screen(crateType, ScreenDef.create(176, 133)
        .slots(SLOTS, 0, 9, 1, 8, 18)
        .playerInventory(8, 51));

// useCrate を、これに置き換える
private static UseResult useCrate(BlockUseContext use) {
    if (use.isClientWorld()) return UseResult.SUCCESS;
    CrossBlockEntity be = crateType.get().at(use.world(), use.position()).get();
    be.set(USED, be.get(USED) + 1);
    crateScreen.get().open(use.player(), use.position());
    return UseResult.SUCCESS;
}
```

- `slots(SLOTS, 0, 9, 1, 8, 18)` は、`SLOTS` の 0 番からを、横 9 列、縦 1 段に並べます。最後の 2 つは、左上の枠の位置です。枠の間隔は 18 なので、上に題名、下に持ち物が入るように高さを決めます。
- 背景と枠は、CrossForge が描きます。画像は要りません。題名は、ブロックの名前になります。
- シフトクリック、ドラッグ、数字キーは、バニラのチェストと同じように使えます。`output`、`accept`、`limit` を付けた枠では、プレイヤーもその決まりに従います。
- Forge 26.1 から 26.4 では、枠の中のバンドルに 1 個のスタックしか入らず、素手の右クリックでも取り出せません。Forge の不具合で、バニラのチェストでも同じです。バンドルのほうを持てば、出し入れできます。
- ブロックが壊れるか、8 ブロックより離れると、画面は閉じます。持っていたアイテムは、持ち物に戻ります。

### 毎 tick 動くブロック

上の入れ物から丸石だけを取り、下の入れ物に渡すブロックです。横からは入れられません。

```java
// import に足す
import net.reiga7953.crossforge2.api.blockentity.PortMode;

// クラスの中に置く
private static final DataField<Integer> WAIT = DataField.of("wait", DataType.INT, 0).validIf(value -> value >= 0 && value <= 20);
private static final SlotsDef BUFFER = SlotsDef.create("buffer", 1)
        .accept(0, item -> item.toString().equals("minecraft:cobblestone"))
        .connect((be, side) -> side == Direction.UP ? PortMode.INSERT
                : side == Direction.DOWN ? PortMode.EXTRACT : PortMode.NONE);

// onInitialize の中に置く
Handle<CrossBlock> sorter = r.block("sorter", BlockDef.create(BlockMaterial.METAL));
ctx.module(BlockEntities.class).attach(sorter, BlockEntityDef.create().data(WAIT).items(BUFFER)
        .onServerTick(MyMod::tickSorter));

// クラスの中に置く
private static void tickSorter(CrossBlockEntity be) {
    if (be.get(WAIT) > 0) {
        be.set(WAIT, be.get(WAIT) - 1);
        return;
    }
    ItemStorage buffer = be.items(BUFFER);
    be.itemPort(Direction.UP).ifPresent(up -> up.moveTo(buffer, 1, item -> item.toString().equals("minecraft:cobblestone")));
    be.itemPort(Direction.DOWN).ifPresent(down -> buffer.moveTo(down, 1, item -> true));
    be.set(WAIT, 20);
}
```

- `itemPort` は、隣にある、ほかのブロックの口です。バニラのチェストも、ほかの MOD の機械も同じように使えます。
- 動かさずに中を見るには、`contents()` を使います。種類ごとの数が、`Map<Id, Long>` で返ります。その面から取り出せる分だけを知りたいときは、`extractable()` です。すべての枠を見るので、毎 tick は呼ばないようにします。
- 向きや値で面の扱いを変えるときは、`connect` の中で `be.state()` と `be.get(...)` を読みます。どちらかが変わると、計算し直されます。
- `onServerTick` の処理は、チャンクが動いている間だけ、サーバー側で呼ばれます。

### 進み具合を矢印で見せる

上のブロックに画面を付け、次に動くまでの待ち時間を矢印で見せます。

```java
// クラスの中に置く
private static Handle<CrossScreen> sorterScreen;

// onInitialize の中の、sorter を登録する部分を、これに置き換える
Handle<CrossBlock> sorter = r.block("sorter", BlockDef.create(BlockMaterial.METAL).onUse(use -> {
    if (!use.isClientWorld()) sorterScreen.get().open(use.player(), use.position());
    return UseResult.SUCCESS;
}));
Handle<CrossBlockEntityType> sorterType = ctx.module(BlockEntities.class).attach(sorter, BlockEntityDef.create()
        .data(WAIT).items(BUFFER).onServerTick(MyMod::tickSorter));
sorterScreen = ctx.module(Screens.class).screen(sorterType, ScreenDef.create(176, 133)
        .slot(BUFFER, 0, 62, 18)
        .arrow(86, 18, be -> 20 - be.get(WAIT), be -> 20)
        .playerInventory(8, 51));
```

- `arrow` に渡す 2 つの関数は、いまの量と、満ちる量を返します。最大値が 0 の間は、空のまま描かれます。
- 関数はサーバー側でだけ呼ばれます。開いている人がいる間、毎 tick 計算し、変わった値だけをその人に送ります。値は読むだけにしてください。

### エネルギー

ほかの MOD の線から電気を受け取り、下の機械に渡す蓄電池です。単位は Forge Energy（FE）と同じです。

```java
// import に足す
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;

// クラスの中に置く
private static final EnergyDef POWER = EnergyDef.create("power", 100_000)
        .maxInsert(1_000)
        .connect((be, side) -> side == Direction.DOWN ? PortMode.EXTRACT : PortMode.INSERT);

// onInitialize の中に置く
Handle<CrossBlock> battery = r.block("battery", BlockDef.create(BlockMaterial.METAL));
ctx.module(BlockEntities.class).attach(battery, BlockEntityDef.create().energy(POWER)
        .onServerTick(be -> be.energyPort(Direction.DOWN)
                .ifPresent(down -> be.energy(POWER).moveTo(down, 1_000))));
```

- 蓄えた量はワールドに保存されます。ブロックを壊すと消えます。残すには、`EnergyDef` に [`keptOnItem()`](#壊しても残す) を付けます。
- `energyPort` は、隣にある、ほかのブロックの口です。CrossForge の MOD でも、ほかの MOD でも同じように使えます。
- 機械が電気を使うときは、`be.energy(POWER).consume(20)` のように書きます。足りなければ、何も減らさずに `false` を返します。
- `EnergyDef` も定数に置きます。名前はワールドに保存されるので、MOD を公開したあとは変えないでください。

### 液体

水と溶岩を入れるタンクです。バケツで右クリックすると出し入れでき、下の機械やタンクに流します。

```java
// import に足す
import net.reiga7953.crossforge2.api.blockentity.TankDef;

// クラスの中に置く
private static final TankDef TANK = TankDef.create("tank", 16_000).keptOnItem();
private static Handle<CrossBlockEntityType> tankType;

// onInitialize の中に置く
Handle<CrossBlock> tank = r.block("tank", BlockDef.create(BlockMaterial.METAL).onUse(use -> {
    if (use.isClientWorld()) return UseResult.SUCCESS;
    boolean moved = tankType.get().at(use.world(), use.position()).get().tank(TANK).useContainer(use);
    return moved ? UseResult.SUCCESS : UseResult.PASS;
}));
tankType = ctx.module(BlockEntities.class).attach(tank, BlockEntityDef.create().tank(TANK)
        .onServerTick(be -> be.fluidPort(Direction.DOWN)
                .ifPresent(down -> be.tank(TANK).moveTo(down, 100, fluid -> true))));
```

- 量の単位は mB で、バケツ 1 杯が 1000 です。入るのは 1 度に 1 種類です。
- `fluidPort` は、隣にある、ほかのブロックの口です。CrossForge の MOD でも、ほかの MOD でも同じように使えます。
- `TankDef` も定数に置きます。名前はワールドに保存されるので、MOD を公開したあとは変えないでください。

#### 壊しても残す

上の `keptOnItem()` は、壊したときに、落ちるアイテムに中身を写す印です。置くと戻ります。`DataField` と `EnergyDef` にも付けられます。空のタンクは新品と重なり、中身の入ったものは、中身がまったく同じものどうしだけが重なります。クリエイティブモードで壊すと、何も落ちず、中身も消えます。

### レシピで動く機械

電気でアイテムを焼く炉です。自分の MOD のレシピを先に探し、無ければバニラのかまどのレシピを使います。右クリックで、素材と完成品の枠、進み具合の矢印、残りの電気の棒が並んだ画面を開きます。電気は、ほかの MOD の線か、上で作った蓄電池から受け取ります。

`crossforge.toml` の `modules` に `recipes` を足します。

```toml
modules = ["core", "item-data", "events", "registry", "block-entity", "screens", "recipes"]
```

```java
// import に足す
import net.reiga7953.crossforge2.api.recipe.MachineIo;
import net.reiga7953.crossforge2.api.recipe.MachineRecipe;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;

// クラスの中に置く
private static final BlockProperty<Boolean> ACTIVE = BlockProperty.bool("active");
private static final SlotsDef FURNACE_SLOTS = SlotsDef.create("slots", 2).output(1);
private static final EnergyDef FURNACE_POWER = EnergyDef.create("power", 10_000).maxInsert(200)
        .connect((be, side) -> PortMode.INSERT);
private static final DataField<Integer> PROGRESS = DataField.of("progress", DataType.INT, 0).validIf(value -> value >= 0);
private static final DataField<Integer> DURATION = DataField.of("duration", DataType.INT, 0).validIf(value -> value >= 0);
private static final DataField<String> RECIPE = DataField.of("recipe", DataType.STRING, "");
private static final MachineIo FURNACE_IO = MachineIo.of(FURNACE_SLOTS);
private static Handle<RecipeKind> furnaceKind;
private static RecipeKind smelting;
private static Handle<CrossScreen> furnaceScreen;

// onInitialize の中に置く
Recipes recipes = ctx.module(Recipes.class);
furnaceKind = recipes.kind("electric_smelting", RecipeKindDef.create().items(1, 1).integer("energy", 1, 1000, 20));
smelting = recipes.smelting();
Handle<CrossBlock> furnace = r.block("electric_furnace", BlockDef.create(BlockMaterial.METAL).property(ACTIVE).onUse(use -> {
    if (!use.isClientWorld()) furnaceScreen.get().open(use.player(), use.position());
    return UseResult.SUCCESS;
}));
Handle<CrossBlockEntityType> furnaceType = ctx.module(BlockEntities.class).attach(furnace, BlockEntityDef.create()
        .items(FURNACE_SLOTS).energy(FURNACE_POWER).data(PROGRESS, DURATION, RECIPE)
        .onServerTick(MyMod::tickFurnace));
furnaceScreen = ctx.module(Screens.class).screen(furnaceType, ScreenDef.create(176, 166)
        .energyBar(8, 17, FURNACE_POWER)
        .slot(FURNACE_SLOTS, 0, 56, 35)
        .arrow(79, 34, be -> be.get(PROGRESS), be -> be.get(DURATION))
        .slot(FURNACE_SLOTS, 1, 116, 35)
        .playerInventory(8, 84));

// クラスの中に置く
private static void tickFurnace(CrossBlockEntity be) {
    MachineRecipe own = furnaceKind.get().find(be, FURNACE_IO).orElse(null);
    MachineRecipe recipe = own != null ? own : smelting.find(be, FURNACE_IO).orElse(null);
    if (recipe == null || !recipe.fits()) {
        be.set(PROGRESS, 0);
        be.setState(ACTIVE, false);
        return;
    }
    if (!recipe.id().toString().equals(be.get(RECIPE))) {
        be.set(RECIPE, recipe.id().toString());
        be.set(PROGRESS, 0);
    }
    be.set(DURATION, recipe.duration());
    // 電気が足りない間は、進みを保ったまま止まる
    boolean powered = be.energy(FURNACE_POWER).consume(own != null ? own.integer("energy") : 20);
    be.setState(ACTIVE, powered);
    if (!powered) return;
    be.set(PROGRESS, be.get(PROGRESS) + 1);
    if (be.get(PROGRESS) >= recipe.duration() && recipe.finish()) {
        be.set(PROGRESS, 0);
    }
}
```

**`recipes/double_iron.json`**

```json
{
  "type": "mymod:electric_smelting",
  "ingredients": [{ "item": "cf:ores/iron" }],
  "results": [{ "item": "cf:iron_ingot", "count": 2 }],
  "duration": 100,
  "energy": 40
}
```

- `output(1)` の付いた枠 1 が完成品、残りの枠 0 が素材になります。
- `fits` は、完成品が全部入るかを答えます。入らない間は、電気を使わずに止まります。
- `finish` は、素材を減らして完成品を入れるまでを 1 度に行います。
- 焼く時間はレシピごとに違うので、`DURATION` に入れておき、矢印の最大値にします。
- `energyBar` は、蓄えた量を下から塗る棒です。マウスを重ねると、`2,500 / 10,000 FE` のように量が出ます。`BlockEntityDef.energy` に渡したものと同じ定数を渡します。
- シフトクリックで入るのは素材の枠だけで、`output` を付けた完成品の枠には入りません。素材の枠には、レシピの無いアイテムも入ります。決まったものだけにするなら、`accept` を付けます。
- 見つけたレシピは、その処理の中だけで使えます。途中まで進んだレシピが変わったかは、`id` を保存して比べます。
- 見た目は、ランプの `lit` と同じように、`active` で切り替えます。

JSON の書き方は [reference.md](reference.md#機械のレシピ) にあります。

### 液体のレシピとボタン

水と溶岩から石を作る機械です。水は減らず、溶岩だけが減ります。ボタンで止めたり動かしたりでき、作った数を画面に出します。左の枠に入れたバケツは、機械がタンクに空けます。

```java
// import に足す
import java.util.List;

// クラスの中に置く
private static final TankDef WATER = TankDef.create("water", 4_000).accept(fluid -> fluid.toString().equals("minecraft:water"));
private static final TankDef LAVA = TankDef.create("lava", 4_000).accept(fluid -> fluid.toString().equals("minecraft:lava"));
private static final SlotsDef MAKER_BUCKETS = SlotsDef.create("buckets", 2).output(1);
private static final SlotsDef MAKER_RESULT = SlotsDef.create("result", 1).output(0);
private static final DataField<Boolean> STOPPED = DataField.of("stopped", DataType.BOOL, false).keptOnItem();
private static final DataField<Integer> MADE = DataField.of("made", DataType.INT, 0).keptOnItem();
private static final MachineIo MAKER_IO = MachineIo.of(MAKER_RESULT).tanks(WATER, LAVA);
private static Handle<RecipeKind> stoneMaking;
private static Handle<CrossScreen> makerScreen;

// onInitialize の中の、recipes を作った後に置く
stoneMaking = recipes.kind("stone_making", RecipeKindDef.create().items(0, 1).fluids(2, 0));
Handle<CrossBlock> maker = r.block("stone_maker", BlockDef.create(BlockMaterial.METAL).onUse(use -> {
    if (!use.isClientWorld()) makerScreen.get().open(use.player(), use.position());
    return UseResult.SUCCESS;
}));
Handle<CrossBlockEntityType> makerType = ctx.module(BlockEntities.class).attach(maker, BlockEntityDef.create()
        .tank(WATER).tank(LAVA).items(MAKER_BUCKETS).items(MAKER_RESULT).data(STOPPED, MADE, PROGRESS)
        .onServerTick(MyMod::tickMaker));
makerScreen = ctx.module(Screens.class).screen(makerType, ScreenDef.create(176, 166)
        .slot(MAKER_BUCKETS, 0, 8, 17).slot(MAKER_BUCKETS, 1, 8, 61)
        .tank(32, 17, WATER).tank(54, 17, LAVA)
        .slot(MAKER_RESULT, 0, 134, 40)
        .button(80, 17, 70, 16, List.of("screen.mymod.running", "screen.mymod.stopped"), be -> be.get(STOPPED) ? 1 : 0,
                (be, player) -> be.set(STOPPED, !be.get(STOPPED)))
        .tooltip(80, 17, 70, 16, "screen.mymod.switch", List.of())
        .text(80, 68, "screen.mymod.made", List.of(be -> be.get(MADE)))
        .playerInventory(8, 84));

// クラスの中に置く
private static void tickMaker(CrossBlockEntity be) {
    if (!be.tank(WATER).emptyContainer(MAKER_BUCKETS, 0, MAKER_BUCKETS, 1)) {
        be.tank(LAVA).emptyContainer(MAKER_BUCKETS, 0, MAKER_BUCKETS, 1);
    }
    if (be.get(STOPPED)) return;
    MachineRecipe recipe = stoneMaking.get().find(be, MAKER_IO).filter(MachineRecipe::fits).orElse(null);
    be.set(PROGRESS, recipe == null ? 0 : be.get(PROGRESS) + 1);
    if (recipe != null && be.get(PROGRESS) >= recipe.duration() && recipe.finish()) {
        be.set(PROGRESS, 0);
        be.set(MADE, be.get(MADE) + 1);
    }
}
```

**`recipes/make_stone.json`**

```json
{
  "type": "mymod:stone_making",
  "fluid_ingredients": [
    { "fluid": "cf:water", "amount": 1000, "consume": false },
    { "fluid": "cf:lava", "amount": 100 }
  ],
  "results": [{ "item": "cf:stone" }],
  "duration": 40
}
```

**`lang/en_us.json`** に足す

```json
"screen.mymod.running": "Running",
"screen.mymod.stopped": "Stopped",
"screen.mymod.switch": "Click to start or stop",
"screen.mymod.made": "Made: %s"
```

- 文字は翻訳キーで渡します。`%s` には、サーバーで読んだ数が入ります。
- ボタンの処理は、サーバー側で呼ばれます。画面を開いているか、離れすぎていないかは、CrossForge が調べ終えています。
- `cf:water` と `cf:lava` は、レシピの `fluid` にだけ書ける名前です。Java では `minecraft:water` と `minecraft:lava` です。

使える設定の一覧は [reference.md](reference.md#ブロックエンティティ) にあります。

### アイテムを選ぶ枠

フィルターのように、アイテムの種類だけを選ばせる枠です。見た目はふつうの枠と同じですが、アイテムは入りません。アイテムを持って押すとそのアイテムになり、何も持たずに押すと空になります。

```java
// import に足す
import net.reiga7953.crossforge2.api.Id;
import java.util.Optional;

// クラスの中に置く
private static final DataField<String> WANTED = DataField.of("wanted", DataType.STRING, "");
private static Handle<CrossScreen> pickerScreen;

// onInitialize の中に置く
Handle<CrossBlock> picker = r.block("picker", BlockDef.create(BlockMaterial.WOOD).onUse(use -> {
    if (!use.isClientWorld()) pickerScreen.get().open(use.player(), use.position());
    return UseResult.SUCCESS;
}));
Handle<CrossBlockEntityType> pickerType = ctx.module(BlockEntities.class).attach(picker, BlockEntityDef.create().data(WANTED));
pickerScreen = ctx.module(Screens.class).screen(pickerType, ScreenDef.create(176, 122)
        .sample(80, 17, be -> be.get(WANTED).isEmpty() ? Optional.empty() : Optional.of(Id.parse(be.get(WANTED))),
                (be, player, item) -> be.set(WANTED, item.map(Id::toString).orElse("")))
        .playerInventory(8, 40));
```

- 1 つ目の関数が見せるアイテムを、2 つ目が押したときの処理を決めます。選んだアイテムは、自分で保存します。
- 持っているアイテムは減りません。渡されるのは、サーバーが知っているアイテムの ID だけで、個数とデータは渡されません。
- ほかの MOD を外すなどして無くなったアイテムは、空に見えます。

### 隣とつながるブロック

隣の管や入れ物に合わせて、形を変える管を作ります。西の隣から受けたレッドストーンの信号を、東の隣にだけ出します。

```java
// import に足す
import net.reiga7953.crossforge2.api.registry.BlockShape;
import java.util.EnumMap;
import java.util.Map;

// クラスの中に置く
private static final Map<Direction, BlockProperty<Boolean>> JOINED = new EnumMap<>(Direction.class);
static {
    JOINED.put(Direction.DOWN, BlockProperty.bool("down"));
    JOINED.put(Direction.UP, BlockProperty.bool("up"));
    JOINED.put(Direction.NORTH, BlockProperty.bool("north"));
    JOINED.put(Direction.SOUTH, BlockProperty.bool("south"));
    JOINED.put(Direction.WEST, BlockProperty.bool("west"));
    JOINED.put(Direction.EAST, BlockProperty.bool("east"));
}
private static final DataField<Integer> SIGNAL = DataField.of("signal", DataType.INT, 0).validIf(value -> value >= 0 && value <= 15);
private static final DataField<String> OWNER = DataField.of("owner", DataType.STRING, "").synced();
private static Handle<CrossBlockEntityType> pipeType;

// onInitialize の中に置く
BlockDef pipe = BlockDef.create(BlockMaterial.METAL).shape(BlockShape.box(6, 6, 6, 10, 10, 10)
        .and(JOINED.get(Direction.DOWN), 6, 0, 6, 10, 6, 10)
        .and(JOINED.get(Direction.UP), 6, 10, 6, 10, 16, 10)
        .and(JOINED.get(Direction.NORTH), 6, 6, 0, 10, 10, 6)
        .and(JOINED.get(Direction.SOUTH), 6, 6, 10, 10, 10, 16)
        .and(JOINED.get(Direction.WEST), 0, 6, 6, 6, 10, 10)
        .and(JOINED.get(Direction.EAST), 10, 6, 6, 16, 10, 10));
JOINED.values().forEach(pipe::property);
pipeType = ctx.module(BlockEntities.class).attach(r.block("pipe", pipe), BlockEntityDef.create().data(SIGNAL, OWNER)
        .onPlaced((be, player) -> be.set(OWNER, player.name()))
        .onLoad(MyMod::join)
        .onNeighborChanged(MyMod::join)
        .redstoneOutput((be, side) -> side == Direction.EAST ? be.get(SIGNAL) : 0));

// クラスの中に置く
private static void join(CrossBlockEntity be) {
    CrossBlockState state = be.state();
    for (Direction side : Direction.values()) {
        boolean joined = pipeType.get().at(be.world(), be.position().offset(side)).isPresent() || be.itemPort(side).isPresent();
        state = state.with(JOINED.get(side), joined);
    }
    be.world().setBlockState(be.position(), state);
    be.set(SIGNAL, be.world().redstonePower(be.position(), Direction.WEST));
}
```

- `BlockShape.box` の箱はいつもあり、`and` の箱は、その項目が `true` のときだけ足されます。座標は 0 から 16 です。当たり判定と、選んだときの枠の両方に使います。
- 6 面をまとめて求めてから、`setBlockState` で 1 回だけ変えます。`setState` を 6 回呼ぶより、クライアントへの送信と、隣への知らせが少なくなります。
- 自分の状態を変えても、自分の `onNeighborChanged` は呼ばれません。隣のものは呼ばれます。隣の結果が変わらなければ、そこで止まります。
- `onNeighborChanged` は、隣が変わったあとの次の tick に 1 回だけ呼ばれます。隣のレッドストーンの強さだけが変わったときも、ほかの MOD の機械を置いたか壊したときも来ます。隣のチャンクが読み込まれたことは、知らされません。
- `redstoneOutput` は、面ごとに 0 から 15 を返します。`be.state()` か `be.get(...)` で読んだ値が変わると、計算し直して隣に知らせます。中でワールドは読めません。
- `redstonePower(座標, 向き)` は、その向きの隣から受けている分だけです。向きを省くと、6 面の最大になります。信号を出す面から読むと、自分の出した信号を拾うことがあります。
- `onPlaced` は、プレイヤーが置いたときだけ呼ばれます。コマンドやディスペンサーで置いたときは呼ばれません。
- `synced()` を付けた値は、近くのクライアントにも届きます。クライアント側の `onUse` などで、`at(...)` を使って読めます。

**`blockstates/pipe.json`**

```json
{
  "models": [
    { "model": "mymod:pipe" },
    { "when": { "down": "true" }, "model": "mymod:pipe_down" },
    { "when": { "up": "true" }, "model": "mymod:pipe_up" },
    { "when": { "north": "true" }, "model": "mymod:pipe_north" },
    { "when": { "south": "true" }, "model": "mymod:pipe_south" },
    { "when": { "west": "true" }, "model": "mymod:pipe_west" },
    { "when": { "east": "true" }, "model": "mymod:pipe_east" }
  ]
}
```

モデルは、`crossforge:boxes` で、`BlockShape` と同じ箱を書きます。`models/block/pipe.json` は次のとおりです。残りの 6 つは、`from` と `to` を、足した箱の座標に替えます。

```json
{
  "type": "crossforge:boxes",
  "boxes": [{ "from": [6, 6, 6], "to": [10, 10, 10], "texture": "mymod:pipe" }]
}
```

### 複数のブロックで組む設備

決まった形に組んでから右クリックすると、明かりが点く窯を作ります。`FACING` と `LIT` は、[初めの例](#向きと切り替わる状態) と同じものです。`crossforge.toml` の `modules` に `structures` を足します。

```toml
modules = ["core", "item-data", "events", "registry", "block-entity", "structures"]
```

```java
// import に足す
import net.reiga7953.crossforge2.api.structure.BlockMatch;
import net.reiga7953.crossforge2.api.structure.StructurePattern;
import net.reiga7953.crossforge2.api.structure.StructureResult;

// クラスの中に置く
private static StructurePattern kiln;

// onInitialize の中に置く
kiln = StructurePattern.create()
        .layer("BBB", "BBB", "BBB")
        .layer("BCB", "BAB", "BBB")
        .layer("BBB", "BAB", "BBB").repeat(1, 3)
        .where('B', BlockMatch.block(r.vanillaBlock("cf:stone_bricks")))
        .where('A', BlockMatch.air())
        .controller('C');
r.block("kiln", BlockDef.create(BlockMaterial.STONE).facing(FACING, Placement.TOWARD_PLAYER).property(LIT)
        .light(state -> state.get(LIT) ? 15 : 0).onUse(use -> {
            if (use.isClientWorld()) return UseResult.SUCCESS;
            CrossBlockState state = use.world().blockState(use.position()).get();
            StructureResult result = kiln.check(use.world(), use.position(), state.get(FACING));
            if (result.status() != StructureResult.Status.UNKNOWN) {
                use.world().setBlockState(use.position(), state.with(LIT, result.status() == StructureResult.Status.FORMED));
            }
            return UseResult.SUCCESS;
        }));
```

- `layer` は、下の段から順に書きます。1 つの段は、正面を上にして、真上から見た図です。
- `controller` の記号が、調べるときの基準になるブロックです。
- `status()` は 3 つです。`FORMED` は組み上がっている、`BROKEN` は違うブロックがある、`UNKNOWN` は、読み込まれていないチャンクがあって分からない、です。`UNKNOWN` のときは、前の結果を保ってください。
- 違う場所は `mismatch()`、組み上がったときの記号ごとの座標は `positions()` で読めます。
- 離れた場所のブロックが変わったことは、知らされません。使う前と、20 tick ごとくらいに調べ直します。調べても、チャンクは読み込まれません。
- 1 つの形は 4,096 ブロックまでです。

### 中身が残らないとき

- `/setblock` と `/fill` で別のブロックに替えると、中身は落ちずに消えます。バニラのチェストと同じです。落とすには、最後に `destroy` を付けます。
- MOD から `world.setBlockState` で別のブロックに替えると、中身は落ちます。
- 保存された内容が読めないとき（`/data` で書き換えた、MOD の古い版に戻した、など）は、読めない値だけを既定値にし、ログに CF2402 の警告を出します。枠に入らないアイテムは、その場に落とします。
