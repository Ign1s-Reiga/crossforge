# 36. 独自の生き物（mobs）

> **実装の状況**
>
> - 「作る順番と分担」の段 0 から 3 を作った（2026-12-27）。`forge-1.15` のほかの 70 ターゲットで使えるようにし、`forge-1.15` は 2027-01-02 に足した。種類の ID と、アイテムでの右クリックは、はじめから 71 ターゲット全部に入れた。確かめたターゲットは「検査」にある。
> - Forge 29.0.4（1.15 用の最後の版）は、MOD の描画を受け取る前に、全種類の描画があるかを調べるので、そのまま生き物を登録するとクライアントが起動しない。2.0.0 までは `unsupported` にしていた。[41 章](41-plants-and-projectiles.md) の弾と同じように、調べる間だけ、種類が「雪玉と等しい」と答えて通る（`forge/1.15` の `EntityTypes`）。
> - 「確かめた」は、71 ターゲットすべての、手元の Minecraft とローダーのソースを読んだという意味。動作の確認ではない。推測には「推測」と書く。
> - 作ったときに、設計から変えた点は「作って変えたこと」にある。
> - 成長の段（`stages`）、指示（`walkTo`、`stay`、`roam`）、戦い（`canAttack`、`strike`、`onDrops`）、山と雪原の湧き（`habitat`、`rarity`）、翼の動き（`wing`）を足した（2026-12-27）。API と版ごとの違い、確かめたターゲットは [44 章](44-mob-growth-and-riding.md) にある。

## 作って変えたこと

| 点 | 変えたこと | 理由 |
| --- | --- | --- |
| 子が生まれるとき | `onBreed` は、バニラが子を作るメソッド（`getBreedOffspring`、1.12.2 は `createChild`）の中で呼ぶ。子の場所と年齢は、その前に入れておく。`onBreed` で決めた年齢は、すぐあとにバニラが -24,000 に直す | 全部の版にある、ただ 1 つの場所 |
| 種類を作る時期 | `register` のときではなく、ローダーの登録のイベントの中で作る。1.12.2 だけは `register` のとき | 種類を作ると、ゲームのレジストリに印が残る。レジストリが開いている間でないと作れない |
| 登録のソース | `Registration` 9 ファイルには足さず、`MobSupport` という 1 クラスにまとめた。対応したターゲットのフォルダにだけ中身があり、ほかは同じ名前の空のもの。1.21 からは、NeoForge が `1.21+` の 1 つ、Forge がイベントの受け取り方の違う 2 つ。描画の登録だけは、光線（`ClientBeams`）と同じ境目の `ClientMobs` に分けた | 対応していないターゲットを、同じ `PlatformBackend` でコンパイルするため。段 3 の担当どうしもぶつからない |
| 湧きの配置の登録 | NeoForge 1.21 からは、`RegisterSpawnPlacementsEvent` で「地面の上」を登録する。条件は見ず、個体の判定に任せる。1.12.2 では登録しない | 1.21.1 の NeoForge は、登録が無いと、起動のたびに ERROR を書く。1.12.2 は、登録が無ければ「地面の上」になる |
| 湧きの配置の登録（1.20.6 まで） | NeoForge 1.20.1 から 1.20.6 では登録しない。ERROR を書くのは 1.21 から（配布元のソースで確かめた） | 登録が無ければ「どこでもよい」になり、Forge と同じように個体の判定だけで決まる |
| 1.20.5 で変わった所 | 送る値の宣言と、餌で寄ってくる動きを、`SyncedMob` に分けた。`SavedMob` が継承する | 境目が同じ（1.20.4 までと 1.20.5 から）なので、1 つにまとめた |
| 餌の無い生き物の `TEMPT` | 共通部の `MobType.behaviors()` が、餌が空なら `TEMPT` を渡さない | 1.16.2 から 1.20.4 では、空の餌が空の手に合い、いつでもプレイヤーについて行く |
| 湧きの JSON | 書くターゲットを、`gradle/targets.toml` の `rules.biome-modifier` で決める。1.18.2 までは `none` | 登録していない生き物を指す JSON があると、サーバーが起動しない |
| `mob.model` | `native` ではなく `adapted` | モデルの書き方は CrossForge の形で、ターゲットごとに描き方が違う |
| ダメージの赤（1.12.2 から 1.14.4） | 頂点の色ではなく、同じ形をもう 1 度、3 割の赤で重ねて描く | 頂点の色は掛け算なので、青や黒の体がほとんど赤くならなかった（画像で確かめた）。1.13.2 から 1.14.4 も同じ描き方にした |
| 1.13.2 から 1.14.4 の描画の登録 | 種類が違っても、描画のオブジェクトは 1 つ。影の大きさは、描くたびに入れる | 登録がクラスごとで、1.13.2 からは全種類が同じクラス |
| `TEMPT` の餌（1.13.2 から 1.16.1） | `Ingredient` には渡さず、持っている物の判定（`isTempting`）を上書きする | 空の `Ingredient` は、空の手に合う（ソースで確かめた）。餌の無い生き物が、いつも寄って来てしまう |
| 1.15 | 種類を作る所だけが違う（`EntityTypes`）。調べる間だけ、種類が「雪玉と等しい」と答える | Forge 29.0.4 は、MOD の描画を受け取る前に、全種類の描画があるかを `HashMap.containsKey` で調べる。そのまま登録すると、クライアントが「No renderer registered」で起動しない（動かして確かめた）。調べる直前に `ColorHandlerEvent.Item` が来て、調べたあとに `FMLClientSetupEvent` が来る。1.15.1 からは、受け取ったあとに調べる |
| 観客から見た、透明な生き物 | 描かない。バニラは薄く描く | 使う MOD が無い |
| 描画の写し（1.21.2 から） | 写しを取る所を `StatedMobRenderer` 1 つにまとめ、`CrossForgeMobRenderer` 4 つには描くメソッドだけを置いた | 4 つの範囲で違うのは、描くメソッドの引数と、クラスのパッケージだけ |
| 描いた回数 | `TckClient.drawnMobs` は作らず、クライアントに届いた値を読む `TckClient.mob` にした | 回数を数えるには、前提MODの描画に検査用の処理が要る。描けたかは画像で見る |

## 決めたこと

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| モジュール | 新しい `mobs`（`block-entity` と `entities` の上）。生き物の種類の ID と、アイテムでの右クリックだけは `entities` に足す | 新しい概念。この 2 つは、独自の生き物が無くても使う |
| 基底のクラス | 全ターゲットで、バニラの動物（`Animal`）を継承した 1 クラス。種類の違いは定義で表す | 繁殖、成長、保存、湧きの数え方がそろう。シロクマ、オウム、馬も `Animal` なので、戦い、飛行、乗ることも同じ基底でできる |
| 1.12.2 | 前提MODに、中身の無い入れ子のクラスを 32 個置き、登録した順に割り当てる | 1.12.2 の Forge は、クラスから種類を引く（確かめた）。1 クラスで 2 種類を登録できない |
| 中身 | 共通部が持つ（`MobCore`）。backend は受け渡しだけ | ブロックエンティティ（`BlockEntityCore`）と同じ作り |
| 送る値 | 文字列 1 本に全部を入れる | 文字列だけが全ターゲットで同じ形で送れる。`COMPOUND_TAG` は 1.21.9 で消えた |
| 描画 | 共通部が頂点を計算し、backend は渡された頂点を書くだけ。バニラのモデルのクラスは使わない | モデルのクラスは 1.15、1.17.1、1.21.2 で作りが変わる。光線（`BeamQuads`）と同じ分け方 |
| 湧きの JSON | 1.19 からは、MOD の生成物に各ローダーの JSON を出す。前は前提MODがイベントで足す | 鉱石と違い、JSON に MOD の生き物の ID が要る |
| 湧きの条件 | 個体の判定（`checkSpawnRules` など）を上書きする。配置の登録（`SpawnPlacements`）は、1.13.2、1.14.2 と NeoForge 1.21 からだけで呼ぶ | 専用のイベントは版とローダーで 4 通りに分かれる。登録しなくても、1.12.2 は「地面の上」、1.14.3 からは「どこでもよい」になる。NeoForge は、1.21 から、登録が無いと ERROR を書く |
| 出現の通知 | 何もしない | `LivingEntity` が自分で送る。要るのは D の弾だけ |
| 戦利品の表、落とす物 | 作らない | 使う MOD が無い。表が無くても、どの版も空の表になり、警告は出ない（1.12.2、1.13.2、1.14.2、1.16.5、1.21.1、26.4.1 で確かめた） |

## 公開 API

`net.reiga7953.crossforge2.api.mob`。入口は `ctx.module(Mobs.class)`。

```java
public interface Mobs {
    /** 生き物を登録する。動物として扱われ、餌、繁殖、子の成長はバニラと同じ。 */
    Handle<CrossMobType> mob(String path, MobDef def);
    /** この前提MODで作った生き物なら、中身を扱う窓口を返す。死んだもの、消えたもの、クライアント側では空。 */
    Optional<CrossMob> of(CrossLiving living);
    /** ワールドに出す。init は、ワールドに入る前に 1 回呼ぶ。読み込まれていない場所、ワールドの外、体が入らない場所には出さず、false を返す。 */
    boolean spawn(CrossWorld world, CrossMobType type, Position feet, MobHandler init);
}

public interface CrossMobType { Id id(); }

/** 処理 1 回の間だけ使える。 */
public interface CrossMob {
    CrossMobType type();
    CrossLiving living();
    CrossWorld world();
    <T> T get(DataField<T> field);
    <T> void set(DataField<T> field, T value);
    /** 負なら、大人になるまでの tick。正なら、次に繁殖できるまでの tick。 */
    int age();
    void setAge(int ticks);
    boolean hasCustomName();
    void drop(CrossItemStack stack);
    /** 何も落とさず、死んだことにもせずに消す。 */
    void remove();
}

@FunctionalInterface public interface MobHandler { void handle(CrossMob mob); }
@FunctionalInterface public interface BreedHandler { void breed(CrossMob first, CrossMob second, CrossMob child); }

public enum MobBehavior { SWIM, PANIC, BREED, TEMPT, FOLLOW_PARENT, WANDER, WATCH_PLAYERS, LOOK_AROUND }

public final class MobDef {
    public static MobDef create();
    public MobDef size(double width, double height);
    public MobDef health(double max);
    public MobDef speed(double blocksPerTick);
    /** 先に書いたものを優先する。 */
    public MobDef behaviors(MobBehavior... order);
    /** 繁殖に使い、TEMPT で寄ってくるアイテム。cf: の ID。 */
    public MobDef food(String... cfItemIds);
    public MobDef sounds(String ambient, String hurt, String death);
    /** 保存する値。synced() を付けた値は、見えているクライアントにも届く。 */
    public MobDef data(DataField<?>... fields);
    /** この値と同じ名前の画像を使う。synced() の付いた、data にある文字列だけ。 */
    public MobDef texturedBy(DataField<String> field);
    /** 自然の湧きと /summon で出たとき、最初の tick に 1 回。Mobs.spawn と繁殖では呼ばない。 */
    public MobDef onSpawn(MobHandler handler);
    public MobDef onServerTick(MobHandler handler);
    /** 子が生まれるとき。子の age は、このあとバニラが決める。 */
    public MobDef onBreed(BreedHandler handler);
}
```

`entities` に足すもの。

```java
// CrossLiving: バニラの生き物は cf: と 26.2 の名前。ほかの MOD の生き物は登録名のまま
Id typeId();
// Entities: アイテムを手に持って生き物を右クリックしたとき。両側で呼ばれる
// 44 章の区切り 2 から、バニラのアイテムも渡せる。呼ばれるのは、MOD が作った生き物だけ
void onItemUse(Handle<CrossItem> item, LivingUseHandler handler);

@FunctionalInterface public interface LivingUseHandler { UseResult use(LivingUseContext context); }
public interface LivingUseContext {
    CrossPlayer player();  CrossLiving target();  CrossItemStack stack();
    Hand hand();  CrossWorld world();  boolean isClientWorld();
}
```

- `ItemDef.onUse` の仲間にしないのは、`registry` が `entities` を知らないため。
- `MobHandler`、`BreedHandler`、`LivingUseHandler` は、MOD が実装してよいインターフェースとして 17 章の一覧に足す。
- [28 章](28-entities-and-rendering.md) の「種類の ID は返さない」は、ここで取り消した。版で名前が変わる問題は、対応表で直す（下の「種類の ID」）。
- 走る速さの倍率、寄ってくる距離などは前提MODが決める。値を選ぶ API は、使う MOD が出るまで作らない。乱数の API も足さない（MOD が `java.util.Random` を使う）。
- 生き物そのものを右クリックしたときの処理（`MobDef.onUse`）は、使う MOD が無いので入れない。

登録で止める誤り（CF2109）: 大きさ（0.1 から 8）、体力（1 から 1,024）、速さ（0 から 2）の範囲の外、同じ名前の `data`、`keptOnItem()` の付いた項目、`synced()` の無い `texturedBy`、対応表に無い餌と音、モデルの無い生き物、登録の無い生き物を指す湧き、1.12.2 で 33 種類目の登録。

## 値の保存と送信

- **保存の形。** 生き物の NBT の `crossforge2` という子に、`DataField` の名前で入れる。ブロックエンティティと同じ書き手（`SavedTag`、7 フォルダ）を、そのまま使う。前提MODの値は `-` で始める。いまは `-ready`（最初の設定が済んだ印）だけ。
- **最初の設定。** 保存する印 `-ready` が無い個体に、最初のサーバーの tick で `onSpawn` を呼ぶ。`Mobs.spawn` と繁殖の子には、先に印を付ける。バニラの `finalizeSpawn` は、引数の形が 7 通りあり、チャンクを作るときは別のスレッドで呼ばれるので使わない。
- **送る形。** `synced()` の値を、`data` に書いた順に `<文字数>:<値>` でつないだ文字列 1 本。`synced()` の文字列は 64 文字まで（`set` で止める）。クライアントは `validIf` で確かめ、読めないものは既定値にする。変わった tick にだけ送る。

## モデル

`crossforge/entity_models/<生き物>.json`。画像は `crossforge/textures/entity/<生き物>/<名前>.png`。

```json
{
  "texture_size": [64, 32],
  "textures": ["flint", "clay"],
  "shadow": 0.3,
  "parts": [
    { "pivot": [0, 9, -3], "motion": "look",
      "boxes": [ { "from": [-1.5, -1, -2], "to": [1.5, 5, 1], "uv": [0, 12] } ] },
    { "pivot": [1.5, 4, 0.5], "motion": "walk", "phase": 0,
      "boxes": [ { "from": [-0.5, -3, 0], "to": [0.5, 0, 1], "uv": [34, 0] } ] }
  ]
}
```

| 項目 | 決まり |
| --- | --- |
| 座標 | 1/16 ブロック。足元の中心が 0、上が +Y、前が -Z（北） |
| `parts` | 32 まで。入れ子は無い。`pivot` の周りに `rotation`（度。X、Y、Z の順）で回す |
| `boxes` | 合計 128 まで。大きさは 1 以上の整数。位置は小数でもよい |
| `uv` | 箱の展開図の左上。下の段が東、北、西、南、上の段が、北の上に上、その右に下。バニラと同じ並べ方 |
| `motion` | 無し、`look`（向いた方を見る）、`walk`（歩いた量で前後に振る。`phase` は 0 から 1）、`flap`（空中で左右に振る。向きは `pivot` の X の符号）、`wing`（地上では縦の軸で後ろへ 80 度畳み、空中ではゆっくり振る。向きは同じ） |
| `textures` | 使ってよい画像の一覧。`texturedBy` の値がここに無ければ、最初のもの。画像が無い、大きさが `texture_size` の整数倍でない、なら生成で止める |
| 子 | 全体を半分にする。体の判定も、全ターゲットでバニラが半分にする |

生成器は、上の決まりを確かめ（CF1307）、数字だけの行にして `META-INF/crossforge/<MOD ID>/mob_models.properties` に書く。画像は `assets/<MOD ID>/textures/entity/` に写す。

**描き方。** backend が `MobPose`（体と頭の向き、歩いた量と速さ、時間、死んでからの割合、子か、地面にいるか）を作り、共通部の `MobShape` が、足元を原点にした頂点を `VertexSink` に書く。色、明るさ、ダメージの赤は backend が足す。1.21.9 からの遅れて描く方式でも、`MobPose` は変わらない値なので、そのまま持てる。

影、火、名札は、バニラの `EntityRenderer` と、それを呼ぶ側が描く（確かめた）。ダメージの赤は、1.15 からは `OverlayTexture.pack`（71 のうち 1.15 以降の全部で公開）、1.14.4 までは、もう 1 度重ねて描く。ひもは 1.21.1 まで `MobRenderer` が描くので、つなげないようにする。

## 湧き

`crossforge/spawns/<名前>.json`。

```json
{ "mob": "mymod:fowl", "habitat": "plains", "weight": 8, "min": 2, "max": 4 }
```

- `habitat` は `plains`、`mountains`、`snowy`。値を足すのは互換のある変更。`weight` は 1 から 100、`min` と `max` は 1 から 8。
- `rarity` は 1 から 1000 で、無ければ 1。湧く場所に選ばれたうち、その数に 1 回だけ出る。
- 出る条件は、明るさ 9 以上と、`habitat` ごとの地面。`plains` は草ブロック、`mountains` はそれに石と雪のブロック、`snowy` は草、雪のブロック、氷、固めた氷。
- **条件は共通部の `MobFactory.maySpawn` だけで決める。** バニラの動物の判定は呼ばない。1.12.2 から 1.14.2 の判定は、決まった 1 種類のブロックの上しか通さない。
- 生成器は、全ターゲットに `spawns.properties` を、1.19 からは加えて `biome_modifier` の JSON を書く。誤りは CF1308。

## SPI

`CrossForgeBackend` に `default Optional<MobBackend> mobs()` を足す。空なら、いまの決まりどおり CF2004。`SPI_LEVEL` を 1 つ上げる。

```java
public interface MobBackend {
    void register(Id id, MobFactory factory);
    Optional<MobCore> core(EntityBackend.LivingHost living);
    boolean spawn(CrossWorld world, Id type, Position feet, Consumer<MobCore> init);
}

/** 共通部が作る。種類ごとに 1 つ。 */
public interface MobFactory {
    MobCore create(MobHost host);
    double width();  double height();  double health();  double speed();
    List<MobBehavior> behaviors();
    Set<Id> food();
    Optional<Id> sound(Sound kind);
    List<Spawn> spawns();
    float shadow();
    Id texture(String synced);
    void draw(MobPose pose, VertexSink out);
    enum Sound { AMBIENT, HURT, DEATH }
    record Spawn(String habitat, int weight, int min, int max) {}
}

/** 共通部が作る。1 体ごとに 1 つ。 */
public interface MobCore {
    void load(SaveReader in);
    void save(SaveWriter out);
    void serverTick();
    String synced();
    void born(MobCore first, MobCore second);
}

/** backend が作る。 */
public interface MobHost {
    EntityBackend.LivingHost living();  CrossWorld world();
    int age();  void setAge(int ticks);  boolean hasCustomName();
    void syncedChanged();  void drop(CrossItemStack stack);  void remove();
}

public record MobPose(float bodyYaw, float headYaw, float headPitch, float walkPosition, float walkSpeed,
                      float age, float dying, boolean baby, boolean onGround) {}
@FunctionalInterface public interface VertexSink { void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz); }
```

P の分は、`EntityBackend.LivingHost` に `Id typeId()`（ゲームの登録名。`cf:` に直すのは共通部）を足す。右クリックは、`CrossForgeItem` が `CrossForgeRuntime.useItemOnLiving(...)` を呼ぶ。

## 版ごとの違い

特に書かない限り、範囲の終わりは次の行の前まで。F は Forge、N は NeoForge。どの行も、全ターゲットのソースで確かめた。

### 登録、能力値、値

| すること | 使うもの |
| --- | --- |
| 種類を作る | 1.12.2 `EntityEntryBuilder`。1.13.2 `EntityType.Builder.create(Class, Function)`。1.14.2 から 1.16.1 `create(IFactory, EntityClassification)`。1.16.2 から `Builder.of`。1.17.1 から分類は `MobCategory` |
| 大きさ | 1.12.2 と 1.13.2 は `setSize`。1.14.2 から `size`、1.16.2 から `sized` |
| `build` の引数 | 1.13.2 から 1.21.1 は `String`。F 1.21.3、N 1.21.2 から `ResourceKey` |
| 登録先 | 1.12.2 から 1.18.2 `ForgeRegistries.ENTITIES`、F 1.19 から `ENTITY_TYPES`、N 1.20.2 から `Registries` |
| 能力値 | 1.12.2 `applyEntityAttributes`、1.13.2 から 1.15.2 `registerAttributes` を上書き。1.16.1 から 1.16.4 `GlobalEntityTypeAttributes.put`。1.16.5 と NeoForge の全版は `EntityAttributeCreationEvent`（受け取り方は、F 1.21.5 までと N は `modBus`、F 1.21.6 から 1.21.8 は `getBus`、F 1.21.9 から `BUS`） |
| 能力値の元 | 1.16.1 から `Mob.createMobAttributes`、F 1.21.3 と N 1.21.2 から `Animal.createAnimalAttributes`（`TemptGoal` が読む `TEMPT_RANGE` が入っている） |
| 送る値の宣言 | 1.12.2 `entityInit`、1.13.2 から 1.16.1 `registerData`、1.16.2 から 1.20.4 `defineSynchedData()`、その後は `defineSynchedData(Builder)` |
| 保存 | 1.12.2 `writeEntityToNBT`、1.13.2 から 1.16.1 `writeAdditional`、1.16.2 から 1.21.5 `addAdditionalSaveData(CompoundTag)`、1.21.6 から `(ValueOutput)`。読む側も同じ境目 |

気を付けること。

- **コンストラクタの中から呼ばれる。** 能力値（1.15.2 まで）、送る値、AI の 3 つは、親のコンストラクタから呼ばれ、自分のフィールドはまだ空。定義は `getType()`（1.12.2 はクラス）から引く。
- **`build(String)` に自分の名前を渡さない。** データ変換に無い名前だと、1.13.2 から 1.15.2 は警告、1.16.1 から 1.16.4 はエラーがログに出て、名前を含むので検査に落ちる。引数は、この確認にしか使われない。`"chicken"` を渡す。`ResourceKey` の版は、ログが `debug` か、N 26.4 からは確認そのものが切ってある。
- **1.12.2 の登録は、MOD の preInit の間に作る。** 通信の番号は MOD ごとに 0 から付ける。名前は `<MOD ID>.<生き物>`、翻訳のキーは、生成器が `entity.<MOD ID>.<生き物>` を `entity.<MOD ID>.<生き物>.name` に直す。

### AI と繁殖

| 部品 | 1.12.2、1.13.2 | 1.14.2 から 1.16.5 | 1.17.1 から |
| --- | --- | --- | --- |
| `SWIM` | `EntityAISwimming` | `SwimGoal` | `FloatGoal` |
| `PANIC` | `EntityAIPanic` | `PanicGoal` | `PanicGoal` |
| `BREED` | `EntityAIMate` | `BreedGoal` | `BreedGoal` |
| `TEMPT` | `EntityAITempt` | `TemptGoal` | `TemptGoal` |
| `FOLLOW_PARENT` | `EntityAIFollowParent` | `FollowParentGoal` | `FollowParentGoal` |
| `WANDER` | `EntityAIWanderAvoidWater` | `WaterAvoidingRandomWalkingGoal` | `WaterAvoidingRandomStrollGoal` |
| `WATCH_PLAYERS` | `EntityAIWatchClosest` | `LookAtGoal` | `LookAtPlayerGoal` |
| `LOOK_AROUND` | `EntityAILookIdle` | `LookRandomlyGoal` | `RandomLookAroundGoal` |

- 引数の形が変わるのは `TEMPT` だけ（1.12.2 は `Set<Item>`、1.20.4 まで `Ingredient`、その後は `Predicate<ItemStack>`）。足す場所は、1.13.2 まで `initEntityAI`、1.14.2 から `registerGoals`。
- 上書きは 3 つ。餌（`isBreedingItem`、1.16.2 から `isFood`）、子を作る（`createChild`、1.16.2 から `getBreedOffspring`）、**相手を選ぶ（`canMateWith`、1.16.2 から `canMate`）**。
- 相手を選ぶ処理は、クラスが同じかだけを見る（確かめた）。1.13.2 からは全種類が同じクラスなので、上書きして種類も比べないと、違う MOD の生き物どうしで子ができる。親を追う部品も同じだが、よその親に付いて行くだけなので直さない。
- 経験値、親の休み（6,000 tick）、子の年齢（-24,000）、子ができたイベントは、バニラが子を作ったあとに行う。

### 湧き

| 範囲（数） | バイオームに足す方法 | 草地の見分け方 |
| --- | --- | --- |
| 1.12.2（1） | `Biome.getSpawnableList` に足す | `BiomeDictionary` の `PLAINS` |
| 1.13.2 から 1.16.1（8） | `Biome.getSpawns` に足す | `getCategory` |
| **1.16.2（1）** | `WorldEvent.PotentialSpawns` | `getBiomeCategory` |
| 1.16.3 から 1.18.2（7） | `BiomeLoadingEvent.getSpawns().addSpawn`。鉱石と同じ場所 | イベントの `getCategory` |
| F 1.19 から（29）、N の全部（25） | `data/<MOD ID>/<forge か neoforge>/biome_modifier/<名前>.json` の `add_spawns`。N 1.20.1 は `forge` | `#forge:is_plains` か `#c:is_plains`。`rules.tag-namespace` と同じ境目 |

- **1.16.2 は `limited`。** 一覧が変えられず、イベントは、チャンクを作るときの群れには効かない。時間がたって湧く分だけになる。ほかのターゲットの草地の群れは出るので、遊べなくはならない。
- **26.3 で JSON の形が変わった。** `minCount` と `maxCount` が無くなり、`count` になった（整数か、`{"type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 4}`）。Forge の説明は古いまま。`spawners` を配列で書く形は、全版で通る。
- 26.3 からは、湧きの一覧がバイオームではなく、環境の値（`EnvironmentAttributes.NATURAL_MOB_SPAWNS`）にある。`add_spawns` で足したものも、ここに入る（`tck` で確かめた）。
- `is_plains` に入るバイオームは、`forge:` では平原、ヒマワリ平原、雪原、草地、`c:` では平原とヒマワリ平原。条件（草ブロックの上）で、雪原ではほとんど湧かない。
- 個体の判定は、1.12.2 `getCanSpawnHere`、1.13.2 と 1.14.2 から 1.16.1 `canSpawn`、1.16.2 から `checkSpawnRules`。1.13.2 からの全版で、時間で湧くときと、チャンクを作るときの両方から呼ばれる（呼び出し元を確かめた）。1.12.2 だけは、チャンクを作るときに呼ばれず、下が固いブロックかだけを見る。
- 1.13.2 と 1.14.2 だけは、配置の登録が無いと、時間で湧く処理が `null` で止まる。どちらも `register` は公開されている。

### 作る、消す、右クリック

| すること | 使うもの |
| --- | --- |
| 作る | 1.12.2 はクラスのコンストラクタ。1.13.2 から `EntityType.create(World)`、F 1.21.3 と N 1.21.2 から `create(Level, EntitySpawnReason)` |
| 出す | 1.13.2 まで `spawnEntity`、1.14.2 から 1.16.1 `addEntity`、1.16.2 から `addFreshEntity` |
| 入るかの確認 | `PlayerActions.teleport` が使っているものと同じ |
| 消す | 1.12.2 `setDead`、1.13.2 から 1.16.5 `remove`、1.17.1 から `discard` |
| 右クリック | 1.12.2 から 1.16.1 `Item.itemInteractionForEntity`（1.15.2 までは真偽値）、1.16.2 から `interactLivingEntity` |
| 種類の ID | 1.12.2 `EntityList.getKey(Entity)`、1.13.2 `EntityType.getId`、1.14.2 から `EntityType.getKey` |

- **右クリックは、アイテムの側のメソッドだけを使う。** 全ターゲットにあり、いまの `CrossForgeItem` 6 ファイルに上書きを足せば済む。イベントは、F 26.1 からと N 26.2 からで形が変わる。
- 生き物が先に処理すると（村人の取引など）、アイテムの側は呼ばれない。
- **クリエイティブでは、写しのスタックが渡される。** 書いたデータが捨てられるので、共通部には `player.getItemInHand(hand)` の実物を渡す。
- 1.13.2 から 26.4.1 までの種類の ID で、名前が変わったのは 1 つ、1.12.2 からは 6 つ。1.21.11 から 26.4.1 は増えただけ（ソースの一覧で確かめた）。`crossforge-content-db` に `entities.toml` を足す。

| 26.2 の名前 | 古い名前 |
| --- | --- |
| `evoker`、`illusioner`、`vindicator` | 1.12.2: `evocation_illager`、`illusion_illager`、`vindication_illager` |
| `snow_golem`、`iron_golem` | 1.12.2: `snowman`、`villager_golem` |
| `zombified_piglin` | 1.12.2 から 1.15.2: `zombie_pigman` |

### 描画

| 範囲 | 描くメソッド | 登録 |
| --- | --- | --- |
| 1.12.2、1.13.2、1.14.2 から 1.14.4 | `doRender`（1.14 は `func_76986_a`）。直接描く。形は `POSITION_TEX_COLOR_NORMAL` | `RenderingRegistry`（クラス） |
| 1.15 から 1.16.1、1.16.2 から 1.16.5 | `render(T, float, float, MatrixStack, IRenderTypeBuffer, int)`。`entityCutoutNoCull` | `RenderingRegistry`（種類） |
| 1.17.1 から 1.21.1 | 同じ形。`PoseStack`、`MultiBufferSource` | `EntityRenderersEvent.RegisterRenderers`（26.3 まで） |
| F 1.21.3、N 1.21.2 から 1.21.8 | `render(S, PoseStack, MultiBufferSource, int)` と `extractRenderState` | 同じ |
| 1.21.9 から 1.21.10、1.21.11、26.1 から | `submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)`。1.21.11 で `RenderTypes` に移り、26.1 で `CameraRenderState` のパッケージが変わって、`entityCutoutNoCull` が `entityCutout` になる（裏の面も描く） | 26.4 からは `ClientRegistries.ENTITY_RENDERER` |

- 頂点の書き方は、1.17.1 からは 1.20.4 まで、1.20.6 まで、1.21 からの 3 通り。
- 歩いた量は、1.16.1 まで `limbSwing`、1.19.3 まで `animationPosition`、その後は `walkAnimation`。

## C と D を後から足せるか

どちらも、上の型を消さず、形も変えずに足せる。使うクラスが全ターゲットにあることは確かめた。動作は推測。

| 足すもの | 足す場所 | 使うもの |
| --- | --- | --- |
| 持ち主 | `MobDef.tamedBy`、`CrossMob.owner`、保存 `-owner` | 自分の UUID。`TamableAnimal` は継承しない |
| 戦い、野生が襲う（44 章で作った） | `CrossMob.canAttack`、`strike`、`MobDef.onDrops`。バニラの部品は使わず、相手は MOD が選ぶ | ふつうの生き物の攻撃のダメージ |
| 命令（待つ、付いて来る、巡回）（44 章で作った） | `CrossMob.walkTo`、`stay`、`roam` | `SWIM` のすぐ次に、指示の部品 `OrderGoal` を 1 つ入れる |
| 成長の大きさ（44 章で作った） | `MobDef.stages`、`CrossMob.hasRoom` | 体の大きさを返すメソッド。44 章の「版ごとの違い」 |
| 飛行 | `MobBehavior.FLY` | 飛ぶ動きと経路のクラスが全版にある |
| 乗る（44 章で作った） | `MobDef.rideable`、`CrossMob.mount`、`rider` | どの版も `travel` の上書き。動きは共通部の `MobFlight` が決める。前のキーは、1.21.1 まで `zza`、1.21.2 から `getLastClientInput` |
| 動きの種類 | `motion` の値、`MobPose` の項目 | `MobPose` は SPI なので変えてよい |
| 弾 | 別の定義（`ProjectileDef`） | 生き物ではないので、`MobDef` には入れない。`VertexSink` とモデルの JSON、`EntityType` の登録を使い回す。出現の通知だけは新しく要る |

- 気を付けるのは `CrossMob` のメソッドの追加。MOD が実装する型ではないので、足しても壊れない。
- 部品を種類ごとの設定にしたくなったら、`behaviors` と別のメソッドを足す。`MobBehavior` を enum から変えることはしない。
- 大きい生き物の画像は大きい。1 枚の上限は決めていない。

## Capability

| 名前 | 状態 |
| --- | --- |
| `mob.register`、`mob.behavior`、`mob.breed` | 全部 `native` |
| `mob.model` | 全部 `adapted` |
| `mob.spawn` | 1.16.2 は `limited`（チャンクを作るときの群れが出ない）、ほかは `native` |
| `entity.type` | 全部 `adapted`（名前を対応表で直す） |
| `entity.item-use` | 全部 `native` |

`mob.stages`、`mob.orders`、`mob.combat`、`mob.ride` は [44 章](44-mob-growth-and-riding.md)。

1.16.2 を合わせるために Mixin や独自の群れの配置は入れない。`unsupported` にすると、1.16.2 だけ、独自の生き物のある MOD を作れなくなる。

## 作る順番と分担

| 段 | 内容 | ターゲット | 担当 |
| --- | --- | --- | --- |
| 0 | スタックを作る入口、種類の ID、アイテムでの右クリック。`entities.toml` | 71 | 1 人 |
| 1 | `mobs` の API、SPI、共通部、生成器、単体テスト | 無し | 1 人 |
| 2 | 1 体を、登録から描画まで通す | `neoforge-1.21.1`、`neoforge-26.2`、`forge-1.12.2` の順 | 段 1 と同じ 1 人 |
| 3 | 残りの系統 | 下の 3 組 | 3 人で同時に |

- **最初は `neoforge-1.21.1`。** Mojang の名前で読め、描画が前の作り、湧きが JSON で、1.17.1 からのソースの多くを使い回せる。次に描画の作りが違う 26.2、最後にクラスの割り当てが要る 1.12.2。この 3 つで通るまで、SPI を固定しない。
- 段 3 の組: 甲 1.13.2 から 1.16.1、乙 1.16.2 から 1.20.6（`forge-1.16.2` と `forge-1.18.2` を先に）、丙 F 1.21.3 と N 1.21.2 から 26.4.1。範囲のフォルダが分かれるので、ソースはほぼぶつからない。

**ぶつかるファイル。** 段 0 と段 1 で 1 人が先に直し、段 3 の間は変えない。

| ファイル | 変える段 |
| --- | --- |
| `CrossForgeRuntime.initialize`、`CrossForgeBackend`、`settings.gradle.kts`、`CommonBuild.MODULES`、`TargetProfile`、`NeutralResources`、`Lang` | 0、1 |
| `api/api-2.0.txt`、`api-2.0.toml` と表、`docs/guide/reference.md`、15 章、17 章 | 0、1 |
| `CrossForgeItem`（6）、`PlatformEntities`（5） | 0 だけ |
| `MobSupport`（登録、能力値、描画の登録）、`VersionedMob`、`SavedMob`、`CrossForgeMob`、`PlatformMobs`、`MobVertices`、`CrossForgeMobRenderer`、検査の `TckSpawns` | 2、3。フォルダごとに 1 人 |
| `gradle/targets.toml` の `rules.biome-modifier` と生成器の期待値、`api-2.0.toml` の `mob.` の行、`CapabilityDbTest` | 3。1 組が終わるごとに、続けて直す |
| `testkit` の手順、`TckPlayer`、`TckClient`、`expected/` | 0、2 |

段 3 で 1 つのターゲットを足すときの手順。

1. 空の `MobSupport` の範囲から外し、中身のあるものを、そのフォルダに置く。1.16.5 までは `MobSupport` が無いので、`PlatformBackend.mobs()` を足す（1.12.2 と同じ）。`minecraft/1.21+` の共通のクラスは、1.17.1 まで広げられるものと、範囲を分けるものがある。
2. `gradle/targets.toml` の `rules.biome-modifier` を広げ、生成器の期待値に `biome_modifier` の JSON を足す。最後は、1.18.2 までが `none`、1.19 から 26.2 が `min-max`、26.3 からが `count`。
3. 検査の `TckSpawns`（と、1.16.5 までは `PlatformTckWorld.spawns`、`PlatformTckGame.mob`）に中身を書く。
4. `api-2.0.toml` の `mob.` の行に足し、`writeMatrix` を動かす。
5. `tck` と `tckNetwork` を通し、`mobs-*.png` を見る。

段 3 は終わり、空の `MobSupport` は無くなった。1.13.2 から 1.16.1 の `MobSupport` は 1 つ。種類を作る `EntityTypes` は、`1.14.2-1.14.4` と `1.15.1-1.16.1` が同じ中身で、間の 1.15 だけが違う。`runtime/tools/common.gradle.kts` の「結果が空なら比べない」は、`gear` が全ターゲットで使えるようになったら、Capability の表で決めるように直す。

**行数の見立て。** 光線、生き物、鉱石のいまの行数を物差しにした推測。

| 部分 | 行 |
| --- | --- |
| API、SPI | 430 |
| 共通部（中身、モデルの計算、種類の ID と右クリック） | 670 |
| 生成器、`entities.toml` | 480 |
| 生き物のクラス（1.16.5 までの 5 系統と、1.17.1 からの共通 1 つ、値と保存の 4 つ） | 1,400 |
| 登録、作る、消す | 550 |
| 描画（10 系統、頂点 3、登録） | 750 |
| 湧き（6 系統） | 270 |
| 種類の ID と右クリックの backend | 130 |
| 単体テスト | 450 |
| 検査の手順とホスト | 700 |
| 合計 | 約 5,800 |

## 検査

**単体テスト。** 箱の 6 面の順番、法線、展開図。`look`、`walk`、`flap`、子、倒れる向き。送る文字列の往復と、壊れた文字列。保存と `-ready`。`born` の順番。CF2109 の各条件。生成器の期待値（`biome_modifier` は 1.21 から。数の幅が無いときの `count` の形は `SpawnsTest`）。

**`tck`。** 検査用の `showyard` に、生き物を 3 つ（`fowl`、`lizard` と、44 章の `wyrm`）置く。すべて期待値は 1 組で、`mobs.json` と `mobs-after-restart.json`。種類の ID と右クリックだけは、全ターゲットで動くので `nature.json` に入れる。対応していないターゲットでは、`showyard` は生き物を登録せず、`mobs.json` は空になる。空の結果は比べない。

| 項目 | 手順 | 期待値 |
| --- | --- | --- |
| 登録 | `/summon` で出し、動き始めてから（1.16 では、見えるより遅い）、範囲の一覧で読む | 種類、体力、値。大きさは、幅 1 の隙間に入るかで見る |
| 最初の設定 | `/summon` のあと 2 tick。`Mobs.spawn` でも | `onSpawn` は前者で 1 回、後者で 0 回 |
| 出せない場所 | 石の中、読み込まれていない場所、ワールドの外 | `false`。チャンクは読み込まれない |
| 繁殖 | 餌を 2 羽に使い、子が出るまで待つ | 子が 1 羽。`onBreed` が 1 回。親が休んでいる |
| 違う種類 | 違う 2 種類に餌を使い、近くに置いて 200 tick | 子ができない |
| 成長 | `setAge(-20)` のあと 40 tick | 大人になる |
| 消す、落とす | `remove`、`drop` | 1 体減り、戦利品と経験値は無い。スタックは 1 つ |
| 保存 | 値を変え、起動し直す | 値、年齢が続く。`onSpawn` は呼ばれない |
| 湧きの登録 | 平原のバイオームの一覧を、backend の検査用の読み出しで見る | 種類、重み、数。1.16.2 はイベントを起こして見る |
| 種類の ID | 対応表の全部を引く。牛、ゾンビピグリン、雪だるまを出す | 全部がゲームにある。`cf:` の名前で返る |
| 右クリック | 牛に、`SUCCESS` を返すアイテムと `PASS` を返すアイテム。クリエイティブでも | 1 回ずつ呼ばれる。書いたデータが手の実物に残る |

生き物を右クリックする操作は、`TckPlayer.useOnLiving` に足した（`PlatformTckPlayer` 6 フォルダ）。

**`tckNetwork`。** 送った値がクライアントに届き、変えると変わる。離れて戻っても届く（`mobs-network.json`）。右クリックがサーバーで 1 回だけ起きる。4 方向、夜、子、ダメージ、倒れるところ、歩くところのスクリーンショット（`runtime/build/<ターゲット>/tck/client/screenshots/mobs-*.png`）を残し、人が見る。画像は面ごとに色を変えてあり（北は赤、南は青、東は緑、西は黄、上は白、下は黒）、右の端にバニラのニワトリを並べて、明るさと赤を比べる。

## 危ない点

1. **描画が 10 系統に分かれ、間違いは画像でしか分からない。** 面の裏表、明るさ、赤の付き方は、数では見つからない。1.12.2 で赤の付き方の間違いを見つけたのも、画像だった。
2. **1.12.2 のクラスの割り当て。** クラスは保存されず、通信は番号で行う。2 種類で動かしたが、MOD を足し引きして割り当てが変わる場合は動かしていない。
3. **コンストラクタの中の呼び出し。** フィールドを読むと、起動ではなく、出した瞬間に落ちる。検査の「登録」で必ず分かる。
4. **チャンクを作るスレッド。** 生き物は、チャンクを作るときに別のスレッドで作られる。`MobFactory.create` と `load` で、ワールドに触れず、MOD の処理も呼ばない。

## 省いたもの、確かめていないもの

- 省いたもの: 独自の戦利品の表、水中と夜の湧き、平原、山、雪原のほかの場所、入れ子の部品、モデルの資源パックでの差し替え、ひも、バニラの形の卵、鳴き声の間隔、AI の倍率を選ぶこと。
- 動かして確かめたもの（2026-12-27）: 次のターゲットで `tck` と `tckNetwork`、`mobs-*.png`。ほかのターゲットは、前提MODと検査用 MOD のビルドだけ。`forge-1.15` は、2027-01-02 に同じ検査を通した。
  - Forge: 1.12.2、1.13.2、1.14.2、1.14.4、1.15.1、1.15.2、1.16.1、1.16.2、1.16.5、1.17.1、1.18.2、1.19.2、1.19.4、1.20.1、1.20.6、1.21、1.21.1、1.21.3、1.21.5、1.21.8、1.21.10、1.21.11、26.2、26.3、26.4.1
  - NeoForge: 1.20.1、1.20.4、1.20.6、1.21、1.21.1、1.21.4、1.21.8、1.21.10、1.21.11、26.1.2、26.2、26.3、26.4.1
- 確かめていないもの: 平原で本当に湧くこと（湧きの一覧に入ったことだけを見た）。1.12.2 の 33 種類目の CF2109。透明、輪郭（発光）、名札の見た目。1.16.2 の湧きの量の差。`EntityAnimal` のままで `/summon` の一覧と統計に出る名前。26.1 で入った、子の年齢を止めるアイテムと `setAge` の組み合わせ（止めた子も `setAge` で育つはず。推測）。
