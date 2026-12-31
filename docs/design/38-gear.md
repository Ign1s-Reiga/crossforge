# 38. 道具と武器（gear）

> **実装の状況**
>
> - 段 0 から段 3 まで（甲、乙、丙）を作った（2026-12-28）。71 ターゲットのすべてで使える。設計から変えたものは「作って変えたこと」にまとめた。
> - 71 ターゲットすべてで、`tck` と `tckNetwork` に合格した（[25 章](25-all-versions.md) の「検査の結果」）。期待値は、`forge-1.14.2` の `gear.json` の 1 行を除いて同じ。
> - ほかの MOD が残りより多く減らすと、`forge-1.21` の Forge は道具を消すので、`PlayerDestroyItemEvent` で戻す（下の「直接減らす」の表）。
> - 「確かめた」は、71 ターゲットすべての、手元の Minecraft とローダーのソースを読んだという意味。動作を確かめたのは、上に名前のあるものだけ。推測には「推測」と書く。
> - 下の公開 API と SPI の型は、いまの `api/` と `spi/` と一緒に `javac --release 17` で通した。
> - 性能を決める関数、攻撃と掘ることの通知、落とす物の差し替えを決める。スタックを作る入口は、有るものとして書く。

## 決めたこと

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| モジュール | 新しい `gear`（`entities` の上）。色は `registry` の `ItemDef`、焼いた結果は `recipes` に足す | 色は、道具でない部品にも要る。焼く計算は `RecipeBackend` に既にある |
| 作り方 | 前提MODのアイテムのクラスを 1 つ足し（`GearItem`、`CrossForgeItem` の子）、メソッドを上書きする | 掘る速さ、当たり、掘り終わりが、イベント無しで、このアイテムの分だけ届く。バニラとほかの MOD の動作は変わらない |
| イベント | 使うのは 3 つだけ。落とす物の差し替え、金床、砥石。どれも、使う定義が登録されたときにだけ聞く | 使う MOD が無ければ、1 つも聞かない |
| 性能 | スタックから計算する関数。両側で呼ぶ。保存するのは MOD の `DataKey` だけ | 材料が正で、性能は写し。式を直すと、古い道具にも効く |
| 1.20.5 から | 最大耐久、能力値、色を、部品（Data Component）に書き写す。値が変わったときと、20 tick に 1 回 | Forge は 1.20.6 から、アイテムの側で最大耐久と能力値を決める口が無い（確かめた） |
| 耐久が 0 | ゲームの最大耐久を「使える回数 + 1」にし、残り 1 で止める。バニラの耐久の処理は通さない | 残り 0 のスタックは、消されるか、1.20.6、1.21、1.21.1 では 0 を減らしただけで壊れ、26.4 からは読み込みの検査で落ちる |
| 使えない道具 | 素手と同じ。速さ 1、採れない、攻撃力なし、処理も呼ばない | 読めない値の道具も同じ扱いにする |
| 効くブロック | 自分で判定せず、バニラの同じ種類の道具（木、石、鉄、ダイヤ）に聞く | 判定は、材質、タグ、等級の並べ替え、部品と 4 回変わる。聞けば、ほかの MOD のブロックも、その MOD の指定のとおりになる |
| エンチャント | 付かない。金床と砥石で合わせられない | 合わせると、最大耐久や等級の違う道具どうしで直せてしまう |

## 公開 API

`net.reiga7953.crossforge2.api.gear`。入口は `ctx.module(Gear.class)`。

```java
public interface Gear {
    /** 道具か武器を登録する。スタック数は 1、耐久は stats で決まるので、item に書かない。 */
    @Requires("gear.tool") Handle<CrossItem> gear(String path, ItemDef item, GearDef gear);
    /** あと何回使えるか。使えない状態なら 0。この入口で登録したものでなければ空。 */
    @Requires("gear.tool") OptionalInt usesLeft(CrossItemStack stack);
    /** 直す。クリエイティブモードでも効く。直した回数を返す。 */
    @Requires("gear.tool") int repair(CrossItemStack stack, int uses);
}

public final class GearDef {
    public static GearDef tool(ToolType type);      // registry にある PICKAXE、AXE、SHOVEL、HOE
    public static GearDef sword();
    /** 性能。読んでよいのは渡されたスタックだけ。使えない値なら空を返す。 */
    public GearDef stats(Function<CrossItemStack, Optional<GearStats>> stats);
    public GearDef onHit(GearHitHandler handler);
    public GearDef onMined(GearMinedHandler handler);
    @Requires("gear.drops") public GearDef changeDrops(GearDropHandler handler);
    public GearDef copy();                          // ほかに、読み出しのメソッド
}

public final class GearStats {
    public static GearStats create(int uses);       // 1 から 32,000
    public GearStats miningSpeed(float speed);      // 1 から 100。素手は 1、バニラの鉄は 6
    public GearStats tier(ToolTier tier);           // 書かなければ木と同じ
    public GearStats attackDamage(float damage);    // 素手の 1 を含む合計。1 から 1,000
    public GearStats attackSpeed(float perSecond);  // 1 秒に振れる回数。0.1 から 20。素手は 4
}

public interface GearHitContext   { CrossPlayer player(); CrossItemStack stack(); CrossLiving target(); CrossWorld world(); }
public interface GearMinedContext { CrossPlayer player(); CrossItemStack stack(); CrossWorld world(); BlockPosition position(); CrossBlockState state(); }
public interface GearDropContext  { CrossItemStack stack(); CrossWorld world(); BlockPosition position(); CrossBlockState state(); }

@FunctionalInterface public interface GearHitHandler   { void hit(GearHitContext context); }
@FunctionalInterface public interface GearMinedHandler { void mined(GearMinedContext context); }
@FunctionalInterface public interface GearDropHandler  { CrossItemStack change(GearDropContext context, CrossItemStack drop); }

// registry の ItemDef に足す。モデルの層の順に 0xRRGGBB
@Requires("item.colors") public ItemDef colors(Function<CrossItemStack, List<Integer>> colors);

// recipes の Recipes に足す。重なっている分をまとめて焼いた結果。焼けないものと、1 つの枠に収まらない結果は空
@Requires("recipe.smelting") Optional<CrossItemStack> smeltingResult(CrossWorld world, CrossItemStack stack);
```

- 耐久の減り方はバニラと同じ。道具は掘ると 1、当てると 2。剣は掘ると 2、当てると 1。固さ 0 のブロックは減らない。クリエイティブモードでは減らない。
- `CrossItemStack.damage(量, プレイヤー)` は、この道具でも使える。残りを使い切ると `true` を返し、スタックは残る。`damage()` と `maxDamage()` はゲームの値なので、最大は「使える回数 + 1」になる。画面と説明には `usesLeft` を使う。
- 性能が変わったとき、減った分は変えない。新しい最大を超えた分だけ切る。
- 1.12.2 から全部で、剣のなぎ払い、丸太の皮むき、耕す、盾を弾くことは起きない。

### 通知の決まり

| | 当てる（`onHit`） | 掘る（`onMined`） | 落とす物（`changeDrops`） |
| --- | --- | --- | --- |
| いつ | ダメージが入ったあと | 保護のイベントが通り、壊すことが決まったあと。ブロックは、まだ残っていることも、もう無いこともある | 戦利品の表が決まったあと、1 スタックに 1 回 |
| 側 | サーバーだけ | サーバーだけ | サーバーだけ |
| クリエイティブ | 呼ぶ。耐久は減らない | 呼ばれない（バニラが、この処理を通らない） | 何も落ちないので呼ばれない |
| 偽のプレイヤー | ふつうのプレイヤーと同じ。耐久も減る | 同じ | プレイヤーを調べない。道具だけを見る。ほかの MOD の採掘機がこの道具を使えば、効く |
| 生き物が持って当てた | 呼ばない。攻撃力だけが効く | | |
| 使えない道具 | 呼ばない | 呼ばない | 呼ばない |
| 最後の 1 回 | 耐久を減らしてから呼ぶ。`usesLeft` は 0 | 同じ | 呼ぶ。渡すのは、耐久が減る前の道具の写し |

- **保護。** `gear` は、ブロックを自分で変えない。壊してよいかの判定（スポーン地点、ほかの MOD の保護区域）は、その前にバニラとローダーが済ませている。処理の中で MOD がほかのブロックを変えるなら、先に `mayEdit` を調べる。Javadoc に書く。
- **爆発と、水で流れたもの**は、道具が無いので変えない。
- **入れ物の中身**は変えない。どの版も、戦利品の表とは別に落ちる。
- 処理から投げた例外は、いまの `onUse` と同じく、そのまま上に出す。`stats`、`colors` だけは下の決まりで受け止める。

### 読めない値

スタックのデータは、コマンド、ほかの MOD、改造したクライアントから、どんな値でも来る。

| 起きたこと | 扱い |
| --- | --- |
| `stats` が空を返す | 使えない道具。スタックは消さず、減った耐久も変えない |
| `stats` か `colors` が例外を投げる、`null` を返す | 使えない道具、または白。CF2206 をアイテムごとに 1 回だけログに出す。描画と能力値の計算の中なので、落とすとワールドに入れなくなる |
| 減った耐久が最大を超えている、負 | 使えない状態と新品の間に切る |
| `changeDrops` が `null` か、上限を超える個数を返す | 元の物を落とす。CF2206 |
| 1.20.5 からの部品が、データと食い違う（クリエイティブのクライアントが作った、攻撃力 1,000 の道具など） | 持ち物にある間、20 tick 以内に書き直す。`DataKey` の値だけを信じる |
| 色が 0 から 0xFFFFFF の外 | 下の 24 ビットだけを使う |

数の範囲は `GearStats` が調べ、外れると例外になる。だから、範囲の外の性能も「使えない道具」になる。

### 登録で止める誤り（CF2110）

`item` に `durability`、`damagedByCrafting`、1 でない `maxStackSize` がある。`stats` が無い。モデルの `layers` の数は、いまの CF1303 で調べる（1 から 5）。番号は、`mobs` の CF2109 の次。

## 見た目

```json
{"type": "crossforge:handheld", "layers": ["mymod:pickaxe_layer_handle", "mymod:pickaxe_layer_binding", "mymod:pickaxe_layer_head"]}
```

`texture` の代わりに `layers` と書く。下から順に重ね、`colors` の同じ番号の色を掛ける。白黒の絵を、素材の色で塗る。5 層までなのは、バニラの `item/generated` が `layer4` までのため（全版で確かめた）。`layers` で書いたモデルだけに色が付き、いままでのモデルの生成物は変わらない。

## SPI

```java
public interface GearBackend {                                  // CrossForgeBackend.gear()。既定は空（CF2004）
    void registerGear(Id id, GearCore core);                    // このすぐあとに、同じ ID が registerItem に来る。耐久は仮の 2
    int rawDamage(CrossItemStack stack);
    void setRawDamage(CrossItemStack stack, int damage);
    default Map<Id, String> dropFiles();                        // changeDrops を使う定義があるときだけ足す、GLM のファイル
}

public interface GearCore {                                     // 共通部が実装する
    Optional<ToolType> tool();                                  // 空なら剣
    boolean changesDrops();
    GearState state(CrossItemStack stack);                      // 例外を投げない
    boolean wear(CrossItemStack stack, int amount);             // いま使い切ったら true
    void hit(CrossItemStack stack, CrossPlayer player, EntityBackend.LivingHost target, CrossWorld world, boolean creative);
    void mined(CrossItemStack stack, CrossPlayer player, CrossWorld world, BlockPosition position, CrossBlockState state, boolean instant);
    CrossItemStack drop(CrossItemStack tool, CrossWorld world, BlockPosition position, CrossBlockState state, CrossItemStack drop);
}

/** uses は新品で使える回数。harvestLevel は木 0 からダイヤ 3。攻撃力と振る速さは、素手との差。 */
public record GearState(boolean valid, int uses, float miningSpeed, int harvestLevel, double attackDamage, double attackSpeed) {
    public int maxDamage(int damage);                           // ゲームに見せる最大。使える回数 + 1。読めないものは、減った分が残る大きさ
    public boolean works(int damage);
    public int clamp(long damage);                              // 新品と、使い切った状態の間に切る。読めないものは上を切らない
}
```

- `state` の中で `damage()` を呼ばない。最大耐久の上書きから `state` を呼ぶので、呼ぶと無限に回る。使えるかは、backend が `works` に生の値を渡して決める。
- 色は `CrossForgeRuntime.colors(def, stack)`。backend は、色を読む所（1.21.3 まで）か、部品に書く所（1.21.4 から）で呼ぶ。
- 部品に書く版では、書き直しを前提MODの中（`PlatformStack` の `create`、`set`、`remove`、`setRawDamage` と、`GearItem` の 20 tick ごと）で行う。共通部は、部品があることを知らない。
- 金床と砥石を聞くか、落とす物を聞くかは、登録された `GearCore` を見て決める。1.17.1 からは、アイテムの登録のイベントの中、1.12.2 は `postInit`。どちらも、全部の MOD の `onInitialize` のあとに来る。

## 版ごとの違い

F は Forge、N は NeoForge。範囲は両端を含む。何も書かない範囲は両方。N 1.20.1 は、Forge と同じ名前を使う。

### 掘る速さと、掘れる固さ（確かめた）

| | 上書きするもの |
| --- | --- |
| 速さ | 全部 `getDestroySpeed(ItemStack, 状態)`。1.17.1 から Mojang の名前 |
| 採れるか、1.12.2 | `canHarvestBlock(IBlockState, ItemStack)`、`getHarvestLevel(ItemStack, String, …)`、`getToolClasses` |
| 1.13.2 から 1.16.5 | `canHarvestBlock(ItemStack, 状態)`、`getHarvestLevel(ItemStack, ToolType, …)`、`getToolTypes` |
| 1.17.1 から | `isCorrectToolForDrops(ItemStack, BlockState)`。1.20.4 まではローダーの拡張、1.20.5 からは `Item` のメソッド |

- **1.16.5 までは 2 か所。** `ForgeHooks.canHarvestBlock` は、ブロックに道具の種類が決めてあると、先に `getHarvestLevel` に聞く。片方だけだと、ほかの MOD の鉱石だけ採れる、または採れないことになる。
- 速さは、同じ種類の木の道具に聞き、1 より大きければ `miningSpeed` を返す。採れるかは、`harvestLevel` と同じ等級のバニラの道具に聞く。剣は、速さも採れるかも、バニラの剣の答えをそのまま返す。
- 答えを決めるもの: 1.16.5 までは材質と、クラスの中の固定の一覧。1.17.1 から 1.20.4 は、タグと `TierSortingRegistry`。1.20.5 からは部品 `TOOL`。聞く形なら、どれも区別しなくてよい。
- 部品 `TOOL` と `WEAPON` は付けない。付けると、バニラが耐久を減らす。

### 攻撃力（確かめた）

| 範囲 | やり方 |
| --- | --- |
| 1.12.2 から 1.15.2 | `getAttributeModifiers(枠, ItemStack)` を上書き。`Multimap<String, AttributeModifier>` |
| 1.16.1 から 1.20.4 | 同じ。`Multimap<Attribute, AttributeModifier>` |
| 1.20.5 から | 部品 `ATTRIBUTE_MODIFIERS` を書く。`builder().add(…, MAINHAND).build()` は全部の版で同じ |

- 名札は、バニラの武器と同じものを使う。`ATTACK_DAMAGE_MODIFIER`（1.16.1 まで）、`BASE_ATTACK_DAMAGE_UUID`（1.16.2 から 1.20.6）、`BASE_ATTACK_DAMAGE_ID`（1.21 から。型は 1.21.10 まで `ResourceLocation`、1.21.11 から `Identifier`）。同じ名札なら、説明に「攻撃力 5.5」と合計が出る。
- 1.20.5 と 1.20.6 のゲームは、名札の UUID を、値ではなく実体で見分ける。通信で届いた道具では「+5」と差が出るので、説明を作る前に、クライアントでも部品を書き直す。1.21 からは値で見分ける（F と N で確かめた）。
- 持ち替えなくても、スタックが変わると能力値を計算し直す（全版の `LivingEntity` で確かめた）。使えなくなった道具の攻撃力は、次の tick に消える。1.20.4 までは、前のスタックの写しにもう一度聞いて外す。だから `stats` は、スタックだけで決まる関数でなければならない。設定や時刻を読むと、攻撃力が残ることがある。Javadoc に書く。

### 当てる、掘り終わる（確かめた）

| | |
| --- | --- |
| 当てる | `hitEntity` 1.16.1 まで、`hurtEnemy` 1.16.2 から。戻り値は 1.21.5 から無い。1.12.2 と 1.13.2 はクライアントでも呼ぶので、側を調べる。生き物の攻撃からも来るので、攻撃した側がサーバーのプレイヤーかを調べる |
| 掘り終わる | `onBlockDestroyed` 1.16.1 まで、`mineBlock` 1.16.2 から。両側で呼ばれる |
| 壊す順番 | 全部の版で、保護のイベント、クリエイティブなら消して終わり、採れるか、`mineBlock`、ブロックを消す、落とす |
| 定期の書き直し（1.20.5 から、サーバーだけ） | `inventoryTick(…, int, boolean)` 1.20.5 から 1.21.4、`(…, ServerLevel, Entity, EquipmentSlot)` 1.21.5 から |

### 耐久（確かめた）

| | |
| --- | --- |
| 最大 | 1.20.4 までと N の全部は `getMaxDamage(ItemStack)` を上書きできる。F 1.20.6 からは部品 `MAX_DAMAGE` だけ。1.20.5 からは、両方とも部品に書く |
| 減らす | 自分で `setDamage` に、切った値を入れる。バニラの `damageItem` と `hurtAndBreak` は通さない |
| ほかの MOD が直接減らしたとき | 下の口で止める |

ほかの MOD がこの道具に `hurtAndBreak` を呼ぶと、そのままでは消えることがある。

| 範囲 | 止める所 |
| --- | --- |
| 1.12.2 | `setDamage(ItemStack, int)`。入れたあとの値を読み直して壊すかを決めるので、切った値を入れれば壊れない |
| 1.13.2 から 1.16.1 | `getMaxDamage(ItemStack)`。ゲームは、減らしたあとの値をこの答えと比べて壊すかを決めるので、切った値を入れ直して、減った分より大きく答える。1.13.2 と 1.14.2 には `damageItem` が無いので、甲の 8 つでそろえた |
| 1.16.2 から F 1.20.6、F 1.21.1 から、N の全部 | `damageItem`。引数の形は 8 通りで、1.20.4 までは 1 通り |
| F 1.21 | 止める所が無い。残りより多く減らすと、個数を 0 にした直後に、同じスタックを渡して `PlayerDestroyItemEvent` が来るので、個数を 1 に戻し、使い切った状態にする。**プレイヤーが装備していないものを減らしたときは来ないので、消える** |

- 1.12.2 は、減った耐久が最大より大きいと壊れ、ほかは最大以上で壊れる。最大 - 1 で止めるので、どちらでも残る。
- 26.4 からは、耐久が最大以上のスタックを、読み込みと通信の検査が受け付けない。最大 - 1 なら通る。

### 落とす物（確かめた）

| 範囲 | やり方 |
| --- | --- |
| 1.12.2、1.13.2 | `BlockEvent.HarvestDropsEvent`。クラスは 1.16.1 まであるが、起こすのはこの 2 つだけ |
| **1.14.2、1.14.3、1.15、1.15.1** | どちらも無い。`EntityJoinWorldEvent` で、掘った場所に同じ tick に出たアイテムの中身を差し替える |
| F 1.14.4、1.15.2 から、N の全部 | Global Loot Modifier（GLM） |

GLM の作りは次のように変わる。

| | |
| --- | --- |
| 登録 | `GlobalLootModifierSerializer` を 1.18.2 まで、`Codec` を 1.19 から 1.20.4、`MapCodec` を 1.20.5 から |
| `apply` | `List` 1.18.2 まで、`ObjectArrayList` 1.19 から。F 1.21.3 からは、先頭に `LootTable` が付く |
| 一覧のファイル | F の全部と N 1.20.1 は `data/forge/loot_modifiers/global_loot_modifiers.json`。N 1.20.2 から 26.1.1 は `data/neoforge/…`。**N 26.1.2 からは無く、フォルダの中を全部読む。書くと、壊れた定義として読まれる** |
| 優先度 | N 26.1.2 から、順番を決める `priority()` を実装する |
| 道具の型 | 26.1 から `TOOL` は `ItemInstance`。`ItemStack` かを調べる |
| 文脈を読む | `getParamOrNull` 1.21.1 まで、`getOptionalParameter` 1.21.2 から、`getOptional` 26.3 から |

- ファイルは、前提MODがゲームに渡している仮想のデータパックに、`changeDrops` を使う定義があるときだけ足す。`GearBackend.dropFiles` で返せば、共通部の `CrossForgeRuntime.dataFiles` が足すので、`BlockDataPack` と `TagDataPack` は変えない。登録も同じ。
- 変えるのは、ブロックの状態と道具の両方がある呼び出しで、道具が `changesDrops` の `GearItem` のときだけ。ほかは、渡された一覧をそのまま返す。
- 1.14.2 からの 4 つで、ブロックエンティティのあるブロックは対象にしない。中身まで差し替えないため。Capability は `adapted`。
- 捨てた案は `LootTableLoadEvent`。1.14.2 は判定が逆で、バニラの表では起きない。1.14.3 から 1.15.1 は、MOD の表では起きない。

### 色（確かめた）

| 範囲 | やり方 |
| --- | --- |
| 1.12.2、1.13.2 | `ColorHandlerEvent.Item`。`MinecraftForge.EVENT_BUS` |
| 1.14.2 から 1.18.2 | 同じイベントを、MOD のバスで |
| F 1.19 から 1.21.3、N 1.20.1 から 1.21.3 | `RegisterColorHandlersEvent.Item` |
| 1.21.4 から | イベントが無い。`assets/<MOD ID>/items/*.json` の `tints` に、`{"type": "minecraft:custom_model_data", "index": 0, "default": 16777215}` を層の数だけ書き、スタックに部品 `CUSTOM_MODEL_DATA` で色の一覧を書く |

- 1.21.4 からのやり方は、クライアントに MOD の処理が要らない。N には、色を計算する登録もあるが、26.4 で作りが変わり、F には無いので使わない。
- `CUSTOM_MODEL_DATA` は、1.20.5 から 1.21.3 では整数 1 つなので使わない。
- **道具でない部品にも書く。** `colors` のあるアイテムは、作ったとき（`StackBackend.create`、クリエイティブタブ、画面の `stock` と `sample`）、`DataKey` を変えたとき、持ち物で 20 tick に 1 回、書く。同じデータなら同じ色なので、重ねられる。

### 直す、合わせる（確かめた）

| 場所 | やり方 |
| --- | --- |
| 作業台で 2 つを合わせる | 1.20.4 まで `isRepairable`、N は 1.20.5 から 1.21.3 が `isRepairable`、1.21.4 から 26.2 が `isCombineRepairable`、26.3 から `setNoCombineRepair`。F 1.20.6 からは、`RepairRecipe` の条件に道具を足した |
| 金床 | `AnvilUpdateEvent`（全部にあり、取り消せる）を、左が道具で、右が空でないときに取り消す。名前だけは変えられる |
| 砥石 | F 1.20.6 から `GrindstoneEvent.OnPlaceItem` を取り消す。F 1.14.3 から 1.20.4 と N は、上の `isRepairable` が効く。1.14.2 だけは合わせられるので、`GearGrindstone` で結果を消す。F の 1.18.1 まで、1.19、1.19.1、1.19.3 は、まったく同じ 2 つを入れると、直さずに 2 個重ねて出す（1.18.2、1.19.2、1.19.4 からは、重ねられない物なら出さない）。1.14.2 からは `GearGrindstone` が、砥石の画面を開いたときに結果の枠を見張り、2 つから出た道具を消す |
| エンチャント台 | 付けやすさが 0 なので何も出ない（1.12.2 で確かめた。ほかは、値を持たせないことから推測） |

## どの装備にも効く力を後から足せるか

足せる。上の型を消さず、形も変えない。下の型を足した版を `javac` で通した。イベントのクラスがあることも確かめた。表は初めの案で、作った形は [43 章](43-equipment-enchantments-loot.md) にある（能力値の付け方は変えた）。

| 足すもの | 足す場所 | 使うもの |
| --- | --- | --- |
| バニラとほかの MOD の装備に当てる、掘るの通知 | `Gear.onHit(条件, GearHitHandler)`、`Gear.onMined(条件, GearMinedHandler)` | 処理の型は同じ。自分のアイテムではないので、上書きではなくイベントで受ける。聞くのは、登録があるときだけ |
| 倒す | `Entities.onDeath`、`DeathContext` | `LivingDeathEvent`、`LivingDropsEvent`。71 すべてにある |
| 湧く | `Entities.onSpawn`、`SpawnContext` | `LivingSpawnEvent.SpecialSpawn`（F 1.19.3 まで）、`MobSpawnEvent.FinalizeSpawn`（F 1.19.4 から、N 1.20.5 まで）、`FinalizeSpawnEvent`（N 1.20.6 から）。独自の生き物を入れるかは、36 章の `onSpawn` と合わせて決める |
| 装備の種類、能力値 | `Gear.kind(stack)`、`Gear.setBonuses(stack, 一覧)` | スタックの能力値（1.20.4 まで NBT、1.20.5 から部品）。**書くと元の攻撃力が消えるので、元の値を写してから足す。** `ItemAttributeModifierEvent` は、F 1.16.3 までと F 1.21.3 からに無いので使わない |
| 説明文 | `registry` に、どのアイテムにも 1 行足す入口 | `ItemTooltipEvent` |
| 連鎖で掘る | `GearMinedContext` に、同じ人として隣を壊すメソッド | 壊す人の保護、耐久、落とす物を、もう一度バニラに通す。くり返しの上限と、入れ子を止める印が要る |
| エンチャント | 新しい `enchantments` | 1.20.6 までコードで登録、1.21 からデータ。`gear` には触れない |
| 戦利品 | 新しい `loot` | F 1.14.4、1.15.2 から、N の全部は、この章の GLM を使い回す。残りは `LootTableLoadEvent`。1.14.2 は判定が逆なので、別に確かめる |

- `Context` は MOD が実装しない型なので、メソッドを足しても壊れない。`GearHitHandler` など 3 つは MOD が実装するので、メソッドを足さない。17 章の「MOD が実装する型」の一覧に入れる。
- `GearDef` は「種類」を static メソッドで選ぶ。弓と鎧は、`GearDef.bow()` や `GearDef.armor(部位)` を足せばよい。`ToolType` には足さない。ブロックの側が、掘る道具の種類として使っている。
- `setBonuses` を `gear` の道具にも使うと、1.20.5 からの書き直しとぶつかる。足した力は前提MODのデータに持ち、書き直すときに足す。
- `GearStats` に項目を足すときは、書かなければ今と同じになる値を既定にする。

## Capability

| 名前 | 状態 |
| --- | --- |
| `gear.tool` | F 1.21 は `limited`（ほかの MOD が耐久を減らすと消えることがある）。ほかは、1.20.4 まで `native`、1.20.5 から `adapted` |
| `gear.drops` | 1.14.2、1.14.3、1.15、1.15.1 は `adapted`、ほかは `native` |
| `item.colors` | 1.21.3 まで `native`、1.21.4 から `adapted` |

## 作る順番と分担

| 段 | 内容 | ターゲット | 担当 |
| --- | --- | --- | --- |
| 0（済み） | `ItemDef.colors`、`layers`、`Recipes.smeltingResult`、`gear` の API、SPI、共通部、単体テスト | 無し | 1 人 |
| 1（済み） | 検査用の道具 2 つを、登録から落とす物まで通す | `forge-1.19.2`、`neoforge-1.21.1`、`neoforge-26.2`、`forge-1.12.2` の順 | 段 0 と同じ 1 人 |
| 2 | 残りの系統。丙は済み | 下の 3 組 | 3 人で同時に |
| 3 | 1.20.5 からの `damageItem` 7 通り、金床と砥石の残り。1.20.5 からは済み | 71 | 2 の手の空いた人 |

- 段 1 は `forge-1.19.2`、`neoforge-1.21.1`、`neoforge-26.2`、`forge-1.12.2` の順に作った。耐久の 2 通り（聞かれるたびに答える、部品に書く）、色の 2 通り、落とす物の 2 通りが、この 4 つで出そろう。
- **5 つ目は `forge-1.15.1`。** 落とす物が 3 通り目になる。段 2 の甲で作った。
- 段 2 の組: 甲 1.13.2 から 1.16.1（落とす物の窓を含む。済み）、乙 1.16.2 から 1.20.4（済み）、丙 1.20.5 から 26.4.1。
- 代表の 8: 1.12.2、1.13.2、1.15.1、1.16.5、1.19.2、F 1.20.6、N 1.21.1、26.2。F 1.20.6 は、砥石、`RepairRecipe`、部品だけの耐久が一度に初めて出る。

**段 1 で、1.17.1 からの全部の版につないだもの。** 段 2 で触らなくてよい。

| ファイル | したこと |
| --- | --- |
| `minecraft/1.17.1+` の `GearTool`、`ItemColors`、`PlatformBackend` と、`minecraft/1.13.2+` の `PlatformGears` | 速さ、採れるか、当てる、掘り終わる、落とす物の、版によらない分 |
| `minecraft/1.17.1-1.20.4` と `1.20.5+` の `PlatformStack` | 耐久を道具に回す。1.20.5 からは、変えるたびに `GearSupport.refresh` |
| `Registration`（F 1.17.1 からの 3 つ、N の 2 つ）と `RegistrationEvents`（F の 2 つ） | `GearSupport.item` でアイテムを作り、`GearSupport.listen` を呼ぶ |
| `minecraft/1.21.4+` の `ColorComponents` | 色を部品に書く |
| 検査の `PlatformTckPlayer`、`PlatformTckGame`、`TckWear` | 1.17.1 からの全部で動く形 |

**段 2 で足すもの。** 対応していない版には、同じ名前の空の `GearSupport` がある。それを、版ごとの `GearSupport`、`GearItem`、`GearDrops` に置き換える。フォルダの範囲は、中身が同じ所まで広げてよい。1 つのターゲットに、同じ名前のクラスが 2 つ入ってはいけない。

| 組 | いまの空のファイル | 元にするもの | 足す、変える |
| --- | --- | --- | --- |
| 甲 1.13.2 から 1.16.1（済み） | 無くした | `forge/1.16.2-1.16.5` | `forge/1.13.2` と `forge/1.14.2-1.16.1` の `CrossForgeItem`（`final` を外した）、`PlatformStack`、`Registration`。`GearItem` は `forge/1.13.2` と `forge/1.14.2-1.16.1` の 2 つで、後者は、能力値の部分だけを親の `VersionedGear`（1.15.2 までと 1.16.1）に分けた。`GearDrops` は 6 つ、`GearGrindstone` は `forge/1.14.2-1.16.1`。`GearSupport` は、1.13.2 と、乙から動かして共有した `forge/1.14.2-1.16.5`。検査は、`PlatformTck`、`PlatformTckPlayer`、`PlatformTckWorld`、`PlatformTckGame` |
| 乙 1.16.2 から 1.16.5（済み） | 無くした | `forge/1.12.2` | `forge/1.16.2-1.16.5` の `GearItem`、`GearDrops`、`GearSupport`。同じフォルダの `CrossForgeItem`、`PlatformStack`、`Registration` と、検査の 4 つを変えた。`PlatformGears` は、1.17.1 からと共有した（甲で `minecraft/1.13.2+` に広げた） |
| 乙 1.17.1 から 1.20.4（済み） | 無くした | `forge/1.19.2` | `GearItem` は 1 つで足り、`minecraft/1.17.1-1.20.4` に移した。`GearSupport` と `GearDrops` は、`forge/1.17.1-1.18.2`（色のイベントと、GLM の登録と `apply` の形が違う）、`forge/1.19-1.20.4`（N 1.20.1 も）、`neoforge/1.20.2-1.20.4` の 3 組 |
| 丙 1.20.5 から（済み） | 無い。すべて置き換えた | | 下の表 |

**丙で作ったもの。** 版ごとの違いだけを、下のクラスに分けた。`neoforge-1.21.1` と `neoforge-26.2` も、段 1 の写しをやめてこれを使う。

| クラス | 違い | フォルダ |
| --- | --- | --- |
| `GearComponents`、`GearModifiers` | 能力値の名札。1.20.6 までは UUID | `minecraft/1.20.5+`、名札だけ `1.20.5-1.20.6` と `1.21+` |
| `ComponentGear`（`GearItem` の親） | 定期の書き直しと、当てたときの通知の形 | `minecraft/1.20.5-1.21.4`、`1.21.5+` |
| `ColoredItem` | 同じ。1.21.3 までは要らない | `minecraft/1.21.4`、`1.21.5+` |
| `GearItems`（`GearSupport` の親） | アイテムの作り方。1.21.4 からは、色も部品に書く | `minecraft/1.20.5-1.21.3`、`1.21.4+` |
| `DropContext` | 戦利品の文脈を読むメソッドの名前 | `minecraft/1.20.5-1.21.1`、`1.21.2-26.2`、`26.3+` |
| `GearItem` | `damageItem` の引数。下の表 | F は `1.20.6`、`1.21`、`1.21.1`、`1.21.3-26.2`、`26.3+`。N は `1.20.5-1.20.6`、`1.21-1.21.3`、`1.21.4-26.2`、`26.3+` |
| `GearDrops` | GLM の `apply` の引数、一覧のファイルの有無と `priority` | F は `1.20.5-1.21.1`、`1.21.3+`。N は `1.20.5-26.1.1`、`26.1.2+` |
| `GearSupport` | イベントの聞き方と、色のイベントの有無 | F は `1.20.5-1.21.3`、`1.21.4-1.21.5`、`1.21.6+`。N は `1.20.5-1.21.3`、`1.21.4+` |

| 範囲 | `damageItem(ItemStack, int, …)` の残りの引数（確かめた） |
| --- | --- |
| F 1.20.6 | `RandomSource, ServerPlayer, Runnable` |
| F 1.21 | 無い |
| F 1.21.1 | `ServerLevel, ServerPlayer, Consumer<Item>` |
| F 1.21.3 から 26.2 | `ServerLevel, ServerPlayer, boolean, Consumer<Item>` |
| F 26.3 から | `ServerLevel, ServerPlayer, boolean, Consumer<ItemStack>` |
| N 1.20.5、1.20.6 | `T, Runnable` |
| N 1.21 から 26.2 | `T, Consumer<Item>` |
| N 26.3 から | `T, Consumer<ItemStack>` |

**ぶつかるファイル。**

| ファイル | 組 | 分け方 |
| --- | --- | --- |
| `forge/1.13.2-1.16.5` の `PlatformBackend` | 甲、乙 | 乙が、`GearSupport.backend()` を返すように変えた。甲は触らない |
| `api-2.0.toml` の `gear.tool`、`gear.drops`、`item.colors` と、`capability-matrix.md` | 全部 | 行の値だけを足し、表は最後に 1 人が `writeMatrix` で作り直す |
| `testkit` の `expected/gear*.json` | 全部 | 変えない。違いが出たら、直すのは前提MODの側 |
| `CapabilityDbTest` の例外、`common.gradle.kts` の空の結果の扱い | 最後の 1 人 | 71 がそろったら消す |

`SPI_LEVEL` は、`mobs` が 6 にした。同じ版で出すので、6 のままにした。

**行数の見立て（作る前）。** いまの `CrossForgeItem`、`ToolWear`、`TagDataPack` の行数を物差しにした推測。

| 部分 | 行 |
| --- | --- |
| API、SPI | 450 |
| 共通部（性能、耐久、通知、色、焼いた結果） | 420 |
| 生成器（`layers`、`tints`） | 90 |
| `GearItem`（1.12.2、1.13.2、1.14.2 から 1.16.1、1.16.2 から 1.16.5、1.17.1 から 1.20.4、1.20.5 から 1.21.4、1.21.5 から）と、能力値の小さい部品 4 | 900 |
| 部品への書き写し（2） | 130 |
| 落とす物（イベント 2、窓 2、GLM 8） | 550 |
| 色（5） | 200 |
| 金床、砥石、合わせる | 180 |
| 1.20.5 からの `damageItem`（7） | 150 |
| 単体テスト | 350 |
| 検査の手順とホスト | 750 |
| 合計 | 約 4,200 |

## 作って変えたこと

段 0、段 1、段 2 の甲と乙で、設計から変えたもの。上の節は、変えたあとの形に直してある。

| 変えたこと | 理由 |
| --- | --- |
| 使える回数の上限を、100,000 から 32,000 に | 1.12.2 は、減った耐久を 16 ビットで保存し、通信でも送る |
| `registerGear` に `ItemDef` を渡さない。アイテムは、いままでの `registerItem` で作る | 同じアイテムを 2 つの口に渡すと、どちらで作るかが版ごとに分かれる |
| SPI に `refresh` を置かない | 書き直しがいるのは部品のある版だけで、スタックを変える口は前提MODの `PlatformStack` にそろっている |
| `GearState` は、最大耐久ではなく使える回数を持つ | 性能を読めない道具でも、減った分を残すため。最大耐久を、そのときの減り方に合わせて大きくする。元の値に戻ると、続きから使える |
| 最後の 1 回で掘ったブロックにも `changeDrops` を呼ぶ | 戦利品の表に渡る道具は、耐久が減る前の写し。GLM の版では最後の 1 回だと分からず、呼ぶほうが、使える回数の分だけ効くという説明とも合う |
| `changeDrops` に渡す落とす物は、写し | 渡したものを書き替えてから `null` を返しても、元の物が落ちるようにする |
| GLM のファイルは、SPI の `dropFiles` で返す | 仮想のデータパックは 5 種類ある。共通部で足せば、1 つも変えずに済む |
| クリエイティブモードかを、`damageItem` の中でも調べる | N 1.21.1 は、調べる前に呼ぶ |
| 1.20.4 までと 1.12.2 でも、データを変えたときに、減った分を新しい最大で切る | 性能を下げてから元に戻すと、部品に書く版とだけ、減った分が食い違う |
| 1.12.2 で、掘ったことを覚える相手を、プレイヤーではなく道具の実物にした | 同じ tick に、別の道具に持ち替えて同じ場所を壊すと、前の道具として扱う |
| `PlatformGears` を `minecraft/1.16.2+`（甲で `1.13.2+` に広げた）に、`GearItem` を `minecraft/1.17.1-1.20.4` に置いた（段 2 の乙） | Minecraft とローダーの違う名前を使わないので、同じ中身のファイルを増やさずに済む |
| 砥石の結果の枠を見張る `GearGrindstone` を足した（段 2 の乙） | `isRepairable` だけでは、`forge-1.16.5` で、まったく同じ道具 2 つが 2 個重なって出た。この版には、砥石のイベントが無い |
| 1.13.2 から 1.16.1 で、使い切った所で止めるのを `getMaxDamage` にした（段 2 の甲） | 1.13.2 と 1.14.2 には `damageItem` が無い。ここで止めれば、`limited` にせずに済み、8 つで同じ形になる |
| `forge-1.14.2` だけ、`gear.json` の期待値を別に置いた（段 2 の甲） | 違うのは `combine.crafting` のバニラの道具の側だけ。1.14.2 には、作業台で道具を合わせて直すレシピ（`RepairItemRecipe`）が無い。1.14.3 で戻った |
| 1.14.4 の Global Loot Modifier は、壊す前のイベントで覚えた道具を使う（段 2 の甲） | この版だけ、戦利品の表に渡る道具が、耐久の減ったあとの写し。そのままだと、最後の 1 回で掘ったブロックに `changeDrops` が効かない |
| 1.13.2 から 1.16.1 のクワは、種類の合うブロックでも速く掘る（段 2 の甲） | 1.15.2 までのバニラのクワは、道具の種類を持たず、何も速く掘らない。バニラの道具に聞くだけでは、`tool = HOE` のブロックが遅いままになる |
| 1.21.4 からの、道具でない色付きのアイテムを、別のクラス（`ColoredItem`）にした | 20 tick ごとの書き直しを、色の無いアイテムにさせない |
| 1.20.5 と 1.20.6 で、説明を作る前に、クライアントでも部品を書き直す | この 2 つは、攻撃力の名札を値ではなく実体で見分けるので、通信で届いた道具の説明が、合計の「6」ではなく差の「+5」になっていた（写真で見つけた） |
| N 1.21.4 から 26.2 の道具で、`setNoCombineRepair` ではなく `isCombineRepairable` を上書きする | 1.21.11 までは、親の `WornItem` がこのメソッドを上書きしていて、設定が効かない（N 1.21.4 の `tck` で見つけた） |
| F 1.20.6 からのクリエイティブタブには、スタックではなく、部品を書いた `getDefaultInstance` を入れる | アイテムのまま入れると、最大耐久と色の無いスタックになる |

そのままにしたもの。

- 剣を持っていても、クリエイティブモードでブロックを壊せる（バニラの剣は壊せない）。
- ほかの MOD が `setDamageValue` で直接書いた値は、1.12.2 だけがその場で切る。ほかは、使うときに切る。

## 検査

**単体テスト。** 切り方（0、最大 - 1、`int` の上限、負）。使えない状態の境目。空、`null`、例外、範囲の外。CF2206 が 1 回だけ出る。減り方の表（道具と剣、固さ 0、クリエイティブ）。通知を呼ぶ条件の表の全部。CF2110 の各条件。`smeltingResult` の個数と、枠を超える場合。生成器の期待値（1.12.2、1.21.3、1.21.4、26.2）。

**`tck`。** 手順は `TckGear`。検査用の `showyard` に、つるはしと剣を 1 つずつ置く。性能は `INT` の `DataKey` 1 つで決め、0 から 3 が正しい値、4 は空、5 は例外、6 は `null`。期待値は、`forge-1.14.2` の作業台の 1 行を除いて、全ターゲットで 1 組。

| 項目 | 手順 | 期待値 |
| --- | --- | --- |
| 速さと固さ | 値 0 から 3 で、石、鉄鉱石、黒曜石、丸太、土を掘る割合（いまの `breakProgress`） | 式のとおり。採れない等級では 100 で割る |
| 検査用のブロック | `ToolTier.IRON` の検査用ブロック | 石の等級で落ちず、鉄で落ちる |
| 攻撃 | 能力値を読む。ゾンビを 1 回当てる | 攻撃力、振る速さ、減った体力 |
| 持ったまま変える | 手に持ったまま値を変えて 1 tick | 能力値が変わる。古い分は残らない |
| 使い切る | 使える回数 3 で、4 回掘る | 3 回は採れ、4 回目は素手の速さで落ちない。スタックは残り、通知は 3 回 |
| 起動し直し | 使い切った道具と、減った道具をしまう | 残っている。直すと、また使える |
| 直接減らす | ほかの MOD と同じ口で 1,000 減らす | 残る |
| 通知 | 掘る、当てる。クリエイティブ、固さ 0、ゾンビに持たせて当てる | 上の表のとおりの回数と耐久 |
| 落とす物 | 石、砂、鉄鉱石、チェスト（中に砂）、`fortune` の無い素の道具 | 焼いた物が落ちる。チェストの中の砂は砂のまま。素の道具では変わらない |
| 保護 | 壊すイベントを取り消す | 通知も耐久も 0 |
| 読めない値 | 値 4、5、6。範囲の外の耐久を `/give` で作る | 素手と同じ。落ちない。警告は 1 回 |
| 合わせる | 作業台、金床、砥石、エンチャントの本 | できない。金床の名前だけは変わる |

合わせる手順では、バニラの道具 2 つなら合わせられることも見る（手順が動いていることの確認）。範囲の外の耐久は、`/give` の書き方が版で違うので、値を変えて最大を下げることで作る。エンチャントの本は、手順に入れていない。定義を使わないときにファイルを足さないことは、単体テスト（`GearTest`）で見る。

足した操作: `TckPlayer` に、持っているものを足した攻撃力 `attack()`、生き物を当てる `attack(座標, クリエイティブか)`（1.13.2 からは、前に当てたあとの無敵の間は当てずに待つ。チャンクが読めても生き物はすぐには動き始めず、20 tick 待っても無敵が切れていないことがある）、生き物が当てる `struckBy`、壊す `breakBlock`、ゲームの口で減らす `wear`、金床の `rename`。`TckWorld` に、掘る割合 `breakProgress`。`TckClient` に、掘り続ける `mine`。金床、砥石、作業台は、いままでの画面の操作で動かす。

**`tckNetwork`。** 手順は `TckClientGear`。実際のクライアントで石を掘り終えるまでの tick を数え、式のとおりかと、サーバーでも壊れたままかを見る（速さは両側で計算するので、食い違うと、壊したブロックが戻る）。数えた tick には、掘り始める 1 と、2 つ目からは、前に掘ってからの待ち 5 が入る。画面を開いたまま掘る。閉じていると、ボタンを押していないので、ゲームが毎 tick 掘るのをやめさせる。

写真で見るもの: `gear-hand.png`（手持ちの左から、青、赤、緑、黄、白、青、赤、緑、黄。柄は茶色で、5 番目だけ、柄も白い。先の宝石は、どれも水色のまま。1 番目、7 番目、8 番目に耐久の棒）、`gear-tooltip-0.png` と `-5`（攻撃力 6、攻撃速度 1.6）、`gear-tooltip-6.png`（使い切ったので、能力値が出ない）。

## 危ない点

1. **1.20.5 からの書き写し。** データと部品の 2 か所に同じことがあり、書き忘れた経路では、最大耐久 2 の白い道具になる。作る入口、`DataKey`、耐久、20 tick ごとの 4 つで書くが、ほかの MOD が作ったスタックは、持つまで直らない。
2. **落とす物の 3 通り。** 一覧のファイルの場所が違うと、エラーも出ずに何も起きない。N 26.1.2 からは、逆に、一覧を書くと壊れる。`tck` の「落とす物」を、GLM の作りが変わる版の全部で動かす。
3. **1.16.5 までの、採れるかの 2 か所。** バニラのブロックだけで試すと、間違いに気付かない。
4. **毎フレームの計算。** `stats` は、耐久の棒を描くたびに呼ばれる。`DataKey` を 10 個ほど読むだけなら軽い見込みだが、測っていない。遅ければ、データが同じ間だけ前の答えを使う。

## 省いたもの、確かめていないもの

- 省いたもの: なぎ払い、皮むき、耕す、弓、鎧、エンチャント、壊れた音、性能の使い回し、生き物が持ったときの通知、広い範囲を掘ること、レシピ閲覧 MOD への表示。
- 確かめていないもの: 「実装の状況」に名前の無いターゲットの動作。エンチャントの本とエンチャント台。爆発と水で壊れたとき。1.14.3 からの 3 つと 1.14.2 で、掘った場所の外に出るアイテム（大きい植物や扉）の扱い。ほかの MOD の採掘機がこの道具を使ったときの順番。1.21.4 から、色の部品が変わったときに、持ち替えの動きが出ないか（同じ値なら書かないので、出ない見込み）。
