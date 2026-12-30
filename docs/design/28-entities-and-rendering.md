# 28. 生き物、プレイヤー、効果、描画

> **実装の状況**
>
> - 第 3 段の分（1 節のうち `heal`、`addEffect`、`ItemStorage.drop` を除いたもの、2 節のすべて、`showDust`）を実装した（2026-12-25）。いまの全ターゲットの適合性テストに合格している。第 4 段の分（3 節の回復、効果、定期の処理、`ItemStorage.drop`、5 節の光線）は、公開 API と SPI と共通部まで作った。ランタイムは、いまの全ターゲットで動く。
> - 実装で決めた点と変えた点は次のとおり。下のコード例と SPI は案のまま残してある。
>   - `CrossPlayer.placeBlock` を足した。「2. プレイヤー」に書いた。ブロックを置く道具に要る。
>   - `DroppedItemHost` は、`SlotPort` を返す代わりに、中身の写し、差し替え、消す、その場に落とす、という小さな操作の組にした。数の計算、`committed()` まで消さない決まり、戻せないときに落とすことを、共通部の 1 か所に置くため。
>   - `droppedItems` の `position()` と `stack()` は、拾われたあとでも呼べる。`stack()` は空を返す。
>   - `living` と `droppedItems` は、クライアント側では空を返す。
>   - `launch` で 3.9 の速さにしても、サーバーは「速すぎる」と戻さなかった（いまの全ターゲットの `tckNetwork`）。
> - 下の公開 API と SPI の型と使用例は、いまの `api/` と `spi/` に足した形で、JDK 17 の `javac --release 17` に通した。中身は空なので、動作は確かめていない。
> - 版ごとの境目は、次のもので調べた。1.12.2、1.13.2、1.19.2、1.19.4、1.21.1、26.2 はソース。1.14.4 から 1.21.11 は Mojang の対応表。26.1.2、26.3、26.4.1 は配布 JAR のクラスとメンバー。Forge と NeoForge のクラスは、全 71 ターゲットの配布 JAR。どれも名前と引数の有無で、動作ではない。
> - 1.14.2 と 1.14.3 は、第 3 段で使うものだけ、Forge の JAR に対するコンパイルで確かめた（2026-12-26）。

[26 章](26-machines-api.md) が残した、生き物とプレイヤーの API と、描画の API を決める。対象は、機械や道具の MOD が実際に使うものだけ。考え方は 26 章と同じで、判断と計算を共通部に置き、backend にはプラットフォームの呼び出しだけを書く。

## 決めたこと

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| 生き物の見分け | プレイヤー、敵、そのほかの 3 つだけ。種類の ID は返さない。**この「返さない」は取り消した（2026-12-27）。** `CrossLiving.typeId()` が、対応表で直した `cf:` の名前で返す（[36 章](36-mobs.md)） | 機械や道具の MOD には足りる。ID は版で変わるので、返すと対応表が要る |
| ダメージ | 1 種類（鎧で減らない魔法）で、加害者は付けない。戻り値は、実際に減った体力 | 設備は持ち主が居なくても動くので、加害者を付けられない。減った分だけを何かに替えるなら、増殖しない |
| 落ちたアイテム | 26 章の `ItemPort` として扱う。`moveTo` で在庫に移す | 増殖を防ぐ処理を、もう 1 組作らずに済む |
| プレイヤーの tick | 毎 tick ではなく、20 tick 以上の間隔で 1 人ずつ呼ぶ | 使うのはプレイヤーへの効果だけで、かけ直しが間に合えばよい |
| 効果 | バニラの効果を `cf:` の ID で付けるだけ。独自の効果は作らない | 要る効果は、バニラの効果で表せる |
| 粒子 | 色の付いた粉の 1 種類。サーバーから送る | 色で血と星の光を作り分けられる。粒子の ID の対応表が要らない |
| ブロックの描画 | 毎フレーム描くのは**光線だけ**。サーバーが光線の一覧を決め、クライアントは受け取って描くだけ | ほかの見た目は、26 章のブロックの状態で作れる。共通コードに、クライアントで動く処理を書かせない |
| 6 面の接続 | サーバーが隣から計算し、ブロックの状態に入れる | クライアントは、隣の面の設定と、ほかの MOD の口を知らない |
| 画像の色付け | 入れない | 色の付いた画像を、MOD の側で用意すれば足りる |
| 手の道具と入力 | キーの割り当ては入れない。見ているブロックを返すメソッドを足す | どの道具も、右クリックで使える |

## 機能と段

| 機能 | 段 |
| --- | --- |
| 範囲内の生き物、ダメージ | 3 |
| 落ちたアイテムの回収 | 3 |
| 文字の表示 | 3 |
| 見ている先、書き換えてよい場所か | 3 |
| 速さを変える | 3 |
| テレポート | 3 |
| 粉の粒子 | 3 |
| 回復、効果、定期の処理 | 4 |
| 在庫からアイテムを落とす | 4 |
| 光線 | 4 |

## モジュール

| 置き場所 | 足すもの |
| --- | --- |
| `entities`（新しい） | `Entities` と、生き物、落ちたアイテム、効果。`block-entity` の上に置く。落ちたアイテムが `ItemPort` を使うため |
| `core` | `CrossPlayer` と `CrossWorld` のメソッド、`BlockHit` |
| `block-entity` | `Beam`、`setBeams`、`ItemStorage.drop` |

- 既存のモジュールに足すものは、すべてのターゲットで `native` か `adapted` にできる見込み（[17 章](17-compatibility-policy.md) の条件）。
- `core` は `entities` を知らない。プレイヤーの体力と効果は、`Entities.living(player)` で取る。
- MOD が実装してよいインターフェースに、`PlayerHandler` を足す。

## 1. 生き物と落ちたアイテム

### 公開 API

```java
// net.reiga7953.crossforge2.api.entity
public interface Entities {                              // ctx.module(Entities.class)
    /** 中心から radius ブロック以内の立方体にいる、生きているもの。近い順。サーバー側だけ。 */
    List<CrossLiving> living(CrossWorld world, BlockPosition center, int radius);   // 1 から 32
    /** 落ちていて、いま拾えるアイテム。近い順。サーバー側だけ。 */
    List<DroppedItem> droppedItems(CrossWorld world, BlockPosition center, int radius);
    CrossLiving living(CrossPlayer player);
    Handle<CrossEffect> vanillaEffect(String cfId);                                 // 3 節
    void onPlayerInterval(int ticks, PlayerHandler handler);                        // 3 節
}

/** 生き物への窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。 */
public interface CrossLiving {
    LivingKind kind();
    Position position();                                 // 足元
    float health();
    float maxHealth();
    /** 鎧で減らないダメージ。実際に減った体力を返す。死ぬこともある。 */
    float damage(float amount);
    void heal(float amount);
    void addEffect(CrossEffect effect, int ticks, int level);                       // 3 節
}
public enum LivingKind { PLAYER, HOSTILE, OTHER }

/** 落ちたアイテムへの窓口。取り出すだけの、枠 1 つの口。 */
public interface DroppedItem extends ItemPort {
    Position position();
    CrossItemStack stack();                              // 写し
}

// block-entity
public interface ItemStorage {                           // 追加分
    /** 枠からブロックの場所に落とす。落とした数を返す。 */
    int drop(int slot, int count);
}
```

体力と落ちたアイテムを集める設備は、次のように書ける。

```java
for (CrossLiving living : entities.living(be.world(), be.position(), 8)) {
    if (living.kind() == LivingKind.PLAYER) continue;
    float taken = living.damage(1);
    be.set(STORED, be.get(STORED) + Math.round(taken * PER_HEALTH));
    be.world().showDust(living.position(), 0xA00000, 4, 0.3);
}
be.itemPort(Direction.UP).ifPresent(chest -> {
    for (DroppedItem item : entities.droppedItems(be.world(), be.position(), 8)) {
        item.moveTo(chest, item.stack().count(), id -> true);
    }
});
```

### 決まり

- **対象。** プレイヤーと、`Mob`（1.12.2 では `EntityLiving`）を継ぐもの。防具立ては入らない。観戦モードのプレイヤーと、死んだものも入らない。`HOSTILE` は、バニラが敵の印を付けたもの（`IMob`、`Enemy`）。
- **並び。** 範囲に入るかは、足元の位置で共通部が決める。中心からの距離、同じなら UUID の順に並べる。ゲームが返す順は、ターゲットで違いうるため。
- **読み込まれていない場所。** 居ないものとして扱う。1.12.2、1.13.2、1.14.4、1.16.5 のソースで、チャンクを読み込まないことを確かめた。1.17 以降は、読み込んだ生き物だけを調べる仕組みに変わっていて、動作は未確認。
- **保持しない。** 次の tick にも使いたいときは、一覧を取り直す。プレイヤーだけは UUID で覚えてよい。一覧を取ったあとで死んだか、拾われたものへの操作は、何もしない。
- **ダメージ。** 前の値との差を共通部が計算して返す。クリエイティブモード、耐性、ほかの MOD の取り消しで減らなかった分は含まれない。前より体力が多ければ 0 とし、負の値は返さない。不死のトーテムが働くと、体力 1 から始めて回復の効果が付くので、増えることがある。負の値をそのまま足すと、設備にためた量が減ってしまう。ほかの MOD の機械が動かす偽のプレイヤーも、減らなければ 0。ダメージを受けた直後（10 tick ほど）は、前より大きい分だけが減る。バニラと同じ。黄色いハート（衝撃吸収）が先に減った分は、体力が減っていないので 0 になる。
- **死んだあとの続き。** 右クリックの処理の中で `damage` を呼び、そのプレイヤーが死んでも、続きの処理はそのまま動く。持っていたアイテムはもう落ちているので、`stack()` への変更は、落ちたアイテムに届かなくてよいが、増やしてもいけない。死んだときも減った分を設備に足せるように、ブロックエンティティは使えなければならない。
- **加害者を付けない影響。** 生き物は反撃せず、死んでも経験値と、プレイヤーが倒したときだけのドロップを落とさない。死んだプレイヤーには「魔法で殺された」と出る。
- **拾えないアイテム。** 拾えるまでの待ち時間が残っているものは、一覧に入れない。飾りのために「永久に拾えない」としたアイテム（待ち時間 32767）を守るためで、投げた直後のものも、待ち時間が過ぎるまで入らない。
- **消す時期。** 落ちたアイテムの実体は、個数が 0 になっても、`committed()` までは消さない。相手が受け取りを断ったとき、26 章の `moveTo` が元に戻せるようにするため。個数は、スタックを新しいものに差し替えて変える。
- **生成。** 何も無い所からアイテムを作る API は足さない。ものを生む設備は、26 章の機械のレシピ（確率付き）で枠に作り、`drop` で落とす。

### SPI

```java
public interface EntityBackend {                         // CrossForgeBackend.entities()。Optional
    /** 並べる必要は無い。範囲より広くてもよい。 */
    List<LivingHost> living(CrossWorld world, BlockPosition center, int radius);
    List<DroppedItemHost> droppedItems(CrossWorld world, BlockPosition center, int radius);
    LivingHost living(CrossPlayer player);

    interface LivingHost {
        UUID uuid();
        LivingKind kind();
        Position position();
        float health();
        float maxHealth();
        void damage(float amount);
        void heal(float amount);
        void addEffect(Id effect, int ticks, int amplifier);
    }
    interface DroppedItemHost {
        UUID uuid();
        Position position();
        SlotPort port();
    }
}
```

`ItemStorage.drop` は、いまある `BlockEntityHost.drop` を使うので、SPI は増えない。`moveTo` の共通部は、いまは出す側にブロックエンティティがあることを前提にしている。スタックの操作と、戻せないときに落とす場所だけを受け取る形に直す。

### 世代ごとの実現

| 操作 | 使うもの | 境目 |
| --- | --- | --- |
| 範囲内の一覧 | 1.12.2 と 1.13.2 は `getEntitiesWithinAABB`、1.14.4 からは `getEntitiesOfClass` | 名前だけの違い |
| ダメージの種類 | 1.19.3 までは定数の `DamageSource.MAGIC`、1.19.4 からは `damageSources().magic()` | 1.19.4 からはデータパックの登録になったが、魔法はバニラにあるので、ファイルは要らない |
| ダメージを与える | 1.12.2 と 1.13.2 は `attackEntityFrom`、1.21.1 までは `hurt`、1.21.2 からは `hurtServer` | 戻り値は版で違うので使わない |
| 回復 | `heal` | 1.12.2 から 26.4.1 まで同じ |
| 敵の印 | 1.16.5 までは `IMob`、1.17.1 からは `Enemy` | クラスの名前だけの違い |
| 拾えるか | 1.12.2 と 1.13.2 は `cannotPickup`、1.14.4 からは `hasPickUpDelay` | 名前だけの違い |

## 2. プレイヤー

### 公開 API

```java
// core（net.reiga7953.crossforge2.api.world）
public interface CrossPlayer {                           // 追加分
    /** 5 ブロック以内で見ているブロック。無ければ空。fluids が true なら、水源と溶岩源にも当たる。 */
    Optional<BlockHit> lookedAtBlock(boolean fluids);
    /** 目から見ている向きに distance ブロック進んだ位置。0 なら目の位置。途中のブロックは調べない。 */
    Position pointInSight(double distance);
    /** この場所のブロックを、このプレイヤーが置いたり壊したりしてよいか。 */
    boolean mayEdit(BlockPosition pos);
    /** 速さを (x, y, z) にする。単位は、1 tick に進むブロックの数で、それぞれ -3.9 から 3.9。 */
    void launch(double x, double y, double z);
    /** 同じ次元の、読み込まれている場所に移す。feet は足元の位置。移せなければ何もせず false。 */
    boolean teleport(Position feet);
    /** 画面の下の方に、短い時間だけ文字を出す。args は文字列か整数。 */
    void showMessage(String key, Object... args);
}
public record BlockHit(BlockPosition position, Direction side) {}
```

- **`mayEdit` を必ず通す。** `setBlockState` は、だれが変えたかを知らない。水や溶岩を置く道具がこれを調べないと、スポーン地点の保護とアドベンチャーモードを破れてしまう。ほかの MOD が作る保護区域には効かない（「未決定のもの」）。面と持ち物を受け取らないので、アドベンチャーモードでは、`CanPlaceOn` や `CanBreak` の付いた物を持っていても false にする。バニラの `mayUseItemAt` が持ち物より先に見る `mayBuild` だけを使う。
- **持ち主は UUID で表す。** いまの `uuid()` と、26 章の `WorldData` で足りる。居ないプレイヤーを探す API は要らない。
- **見ている錨は共通コードで探す。** `pointInSight` を少しずつ伸ばし、`blockState` で錨かどうかを見る。読み込まれていない場所は空が返るので、チャンクを読み込まない。
- **`teleport` が断るとき。** 読み込まれていない場所、ワールドの高さか境界の外、体がブロックや乗り物に重なる場所、死んだか眠っているプレイヤー。乗り物からは降ろし、動いている速さと落下の距離を 0 にする。距離の上限は MOD が決める。
- **`launch` は足し算ではない。** プレイヤーの本当の速さは、クライアントしか知らない。サーバーの値に足すと、版や状況で結果が変わる。上限の 3.9 は、1.12.2 が速さを送るときに切り詰める値。
- **`showMessage` は翻訳キーを送る。** クライアントの言語で表示される。画面を持たない設備の量や、道具が働かない理由を、これで出せる。

- **`placeBlock` は、プレイヤーが手で置くのと同じ決まりで置く。**

```java
/** hit のブロックか、その面の隣に、このプレイヤーが置いたことにして state を置く。置いた場所を返す。置けなければ空で、何も変えない。 */
Optional<BlockPosition> placeBlock(BlockHit hit, CrossBlockState state);
```

  `hit` のブロックが草や雪や水のように置き換えてよいものなら、その場所に、そうでなければ面の隣に置く。`mayEdit`、読み込まれているか、ワールドの高さ、体や生き物との重なり、そのブロックがそこに立てるかを調べ、1 つでも合わなければ何もしない。置いたあとは、バニラの設置の最後と同じ `setPlacedBy`（1.12.2 は `onBlockPlacedBy`）を通し、音を鳴らす。アイテムは減らさない。`setBlockState` で書くと、この全部を MOD が書くことになり、体の重なりは書けない。
- **ローダーの設置のイベントは出さない。** ほかの MOD の保護区域と、設置を数える MOD には伝わらない。「未決定のもの」の保護区域と一緒に決める。

すべてサーバー側で呼ぶ。`pointInSight` と `lookedAtBlock` だけは、クライアント側でも答える。

### SPI と世代

`CrossPlayer` は backend が実装しているので、SPI の型は増えない。引数の検査は共通部に置き、全 backend が呼ぶ。

| 操作 | 使うもの | 境目 |
| --- | --- | --- |
| 見ているブロック | 1.13.2 までは `rayTraceBlocks`、1.14.4 からは `clip` | 液体を含めるかの引数の形が、1.12.2、1.13.2、1.14.4 で違う |
| 目の位置と向き | 目は `getEyePosition`（1.12.2 だけ `getPositionEyes`）、向きは `getViewVector`（1.13.2 までは `getLook`） | 名前だけの違い |
| 書き換えてよいか | スポーンの保護は `mayInteract`（1.13.2 までは `isBlockModifiable`）、モードは `mayBuild`（1.13.2 までは `canPlayerEdit` に空のアイテムを渡す） | 1.21.5 から、`mayInteract` の引数が `Entity` になる |
| 速さ | 速さを決めて、送る印を付ける。1.13.2 までは `velocityChanged`、1.14.4 からは `hurtMarked` | 26.3 から `syncVelocity` に変わる |
| 移動 | `ServerPlayer#teleportTo(x, y, z)`。1.13.2 までは `setPositionAndUpdate` | 1.14.4 から 26.4.1 まで同じ引数。1.21.2 からは速さが残るので、先に速さ 0 を送る（1.21.1 と 26.2 のソースで確認。境目は `Relative.DELTA` のできた版からの推測） |
| 出口の空き | `noCollision`。1.12.2 は `getCollisionBoxes`、1.13.2 は `isCollisionBoxesEmpty` | 境界の外も調べるかは版で違うので、別に調べる |
| 文字 | 1.13.2 までは `sendStatusMessage`、1.21.11 までは `displayClientMessage`、26.1 からは `sendOverlayMessage` | 翻訳する文の作り方は 1.19 で変わる（`TranslatableComponent` から `Component.translatable`） |

`launch` で動いたプレイヤーを、サーバーは「速すぎる」と戻さない。上限の速さで、いまの全ターゲットで確かめた。

## 3. ポーション効果と、プレイヤーの定期の処理

```java
/** バニラのポーション効果。例: vanillaEffect("cf:speed") */
public interface CrossEffect { Id id(); }

@FunctionalInterface
public interface PlayerHandler { void handle(CrossWorld world, CrossPlayer player); }
```

- **`vanillaEffect` は起動時に調べる。** 表に無い ID は、そこで止める。26 章の `vanillaBlock` と同じ形。
- **対応表は `effects.toml` に置く。** 載せたのは、続けて付けて使う 6 つ（`speed`、`haste`、`strength`、`resistance`、`weakness`、`slowness`）。1.12.2 にある 27 の効果は、調べたすべての版（1.12.2 から 26.4 までの 21）で同じ名前だった。表の値はすべて `{}` になる。即時に効く `instant_health` と `instant_damage` は載せない。`heal` と `damage` で足りるため。`cf:slow_falling` のような、1.12.2 に無い効果も載せない。
- **引数。** `ticks` は 1 から 72,000、`level` は 1 から 10（1 がバニラの I）。粒子を隠す指定は、使う MOD が無いので外した。
- **外す API は足さない。** 効果は短く付けて、かけ直す。やめれば 15 秒ほどで切れる。外す API は、プレイヤーがポーションで得た効果まで消してしまう。
- **独自の効果は作らない。** 移動速度、採掘速度、攻撃力、耐性のような、バニラの効果から選ぶ。独自の効果は、登録、画像、インベントリの表示が版ごとに違い、得るものが少ない。

**定期の処理。** `onPlayerInterval(100, handler)` は、サーバーで、生きているプレイヤー 1 人につき 100 tick に 1 回呼ぶ。`ticks` は 20 から 1,200。プレイヤーごとの経過 tick で数えるので、全員が同じ tick に重ならない。使う例は、100 tick ごとに、26 章の `WorldData` に置いたプレイヤーごとの値を読み、300 tick の効果をかけ直すこと。死んでも、牛乳を飲んでも、次の回に戻る。処理がワールドも受け取るのは、`WorldData` を読むのに要るため。

SPI は `CrossForgeRuntime.playerTick(CrossWorld world, CrossPlayer player, int age)` の 1 つ。`age` は実体の経過 tick（1.12.2 は `ticksExisted`、1.17.1 からは `tickCount`）で、間隔の計算と、死んでいる人を飛ばすのは共通部がする。登録した MOD が無ければ（`hasPlayerIntervals`）、backend は何も作らずに戻る。26 章の「毎 tick の全体のイベントを入れない」は、そのまま守る。

体の経過 tick は、止まることがある。1.19.2 から 1.21.1 では、プレイヤーが離れた所へ移ると、地形を読み込むまで `tickCount` は進まず、プレイヤーの tick のイベントだけが毎 tick 来る。1.12.2 と 1.16.5 も、立っているチャンクが読み込まれていない間は同じ見込み（ソースで見ただけ）。経過を増やすのは、チャンクに入っているとき（`addedToChunk`、`inChunk`）だけで、イベントは通信の側から来るため。止まった値が間隔の倍数だと、毎 tick 呼んでしまう。共通部は、プレイヤーごとに最後の `age` を覚え、同じ値が続けて来たら何もしない。サーバーが止まったら、backend が `forgetPlayers` を呼んで空にする。

| 項目 | 使うもの |
| --- | --- |
| プレイヤーの tick | サーバー側の、tick の終わりだけで呼ぶ。Forge は全版で `TickEvent.PlayerTickEvent`（中の `Post` に分かれた版は、それだけを聞く。1.21.11 と 26.4.1 のソースでは `PlayerTickEvent.Post.BUS`、1.20.1 までは `phase` を調べる）。NeoForge は 1.20.4 まで同じで、1.20.5 からは `PlayerTickEvent.Post` |
| 効果を付ける | `LivingEntity#addEffect(MobEffectInstance)`。実行時の名前は、1.12.2 が `func_70690_d`、1.16.5 が `func_195064_c`、1.17.1 から 1.20.1 と Forge 1.21.1 が `m_7292_`。1.20.4 までは `MobEffect`、1.20.5 からは `Holder<MobEffect>` を渡す。1.16.5 までは別のクラス名（1.12.2 は `Potion` と `PotionEffect`） |

同じ効果がすでにあるときの重なり方は、バニラに任せる。強さの違う効果が残るかは版で違うので、適合性テストでは、効果の無い相手だけを調べる。

## 4. 粒子と音

```java
public interface CrossWorld {                            // 追加分
    /** 色の付いた粉。32 ブロック以内のプレイヤーに見える。サーバー側だけ。 */
    void showDust(Position center, int rgb, int count, double spread);
}
```

- **サーバーから送る。** 設備が動いているかは、サーバーしか知らない。クライアントだけで出すには、状態を送り、クライアントで動く共通コードも要る。
- **通信の量。** `count` は 1 から 16、`spread` は 0 から 8 ブロック。1.13.2 以降は 1 回で 1 通、約 60 バイトの見込み。1.12.2 は `count` 通に分かれる。1.12.2 の通信は、個数を 1 以上にすると色を運べないため（ソースで確認）。1 つの設備が出すのは 10 tick に 1 回まで、と作る人向けの文書に書く。設備 20 個が 1.12.2 で 4 粒ずつ出しても、1 人あたり毎秒 160 通、約 6 KB。
- **音は足さない。** いまの `playSound` と、バニラの音声の別名で足りる。鳴り続ける音は、使う MOD が無い。

| 世代 | 粉の作り方 | 確認 |
| --- | --- | --- |
| 1.12.2 | `REDSTONE` を個数 0 で送り、ずれの 3 つの値に色を入れる。赤が 0 だと 1 とみなされるので、1/255 にする | ソース |
| 1.13.2 から 1.16.5 | 赤、緑、青、大きさの 4 つの小数 | 1.13.2 と 1.16.5 はソース、ほかは対応表 |
| 1.17.1 から 1.21.1 | `Vector3f` と大きさ。`Vector3f` のパッケージが 1.19.3 で変わる | 対応表 |
| 1.21.2 以降 | 整数の色と大きさ | 対応表と配布 JAR |

## 5. ブロックの描画

### 毎フレームの描画が要るもの

機械や道具の MOD に要る見た目を 1 つずつ見直すと、26 章のブロックの状態と `crossforge:boxes` で作れないのは、光線だけだった。

| 見た目 | 作り方 |
| --- | --- |
| ふたの動き | 作らない |
| タンクの中身 | 量を 0 から 8 の状態（`integer`）、溶岩かどうかを `bool` にし、箱のモデルを重ねる。18 通り |
| 液体の高さ | 5 段の状態 |
| 粒子 | `showDust` |
| 導管の束の形 | 6 面の接続の状態（下） |
| 動作中の光 | 動作中の状態で、モデルと `light` を変える |
| 光線 | **光線の API** |

状態で作ると、見た目が段階的になる。タンクの中身は 9 段でしか動かない。引き換えに、版ごとの描画のコードが要らず、欠けたモデルを `tckNetwork` のログで見つけられる。量が変わっても、段が変わらなければ何も送られない。

### 6 面の接続

26 章の「1.12.2 での表し方」のとおり、接続はブロックの状態にする。隣から求める計算は、**サーバーの共通コードで行う**。1.12.2 の拡張状態（`IExtendedBlockState`）は使わない。

1. `onLoad` と `onNeighborChanged` と、面の設定を変えたときに、6 面を隣から計算する。
2. 結果が変わった面だけを `setState` で変える。変えると、隣にも通知が届く。
3. 1.12.2 では、26 章の決まりどおり、メタデータに入らない分をブロックエンティティに書き、`getActualState` で補う。保存した値は計算の写しで、読み込むたびに計算し直す。古い値が残っても直る。

クライアントで隣から計算する案は採らない。つながるかは、相手の面の「切断」の設定と、ほかの MOD の口の有無で決まり、どちらもクライアントには無い。サーバーと違う形が見える不具合になる。

当たり判定も同じ状態から決まる（26 章の `BlockShape.and`）。束の太さは 1 つにする。種類ごとの細い線を状態で描き分けると、4 種 × 6 面で約 1,700 万通りになり、26 章の上限（1,024 通り）を超える。

### 光線の公開 API

```java
// block-entity
/** まっすぐな光線。座標はワールドの座標、幅の単位はブロック。 */
public record Beam(Position from, Position to, int rgb, double width) {}

public final class BlockEntityDef {                      // 追加分
    public BlockEntityDef beams();                       // 光線を出す種類だけが付ける
}
public interface CrossBlockEntity {                      // 追加分
    /** 出す光線をすべて置き換える。前と同じなら何も送らない。サーバー側だけ。 */
    void setBeams(List<Beam> beams);
}
```

```java
be.setBeams(List.of(new Beam(be.position().center(), lens.center(), 0x4080FF, 0.1)));
```

- **1 つのブロックエンティティに 16 本まで。** 端は、ブロックの中心から 32 ブロック以内。幅は 1/16 から 1。
- **クライアントの処理を MOD に書かせない。** 画面（26 章の 5 節）と同じく、値はサーバーで決め、クライアントは描くだけにする。「箱、面、光線を並べた値を返す」関数をクライアントで呼ぶ形も考えたが、箱と面を使う MOD が無い。
- **保存しない。** `onLoad` か次の処理で、もう一度 `setBeams` を呼ぶ。消すときは空の一覧を渡す。
- **動きは付けない。** 光が流れる感じは、`showDust` で足す。
- **見え方。** 奥のブロックに隠れ、暗い所でも同じ明るさで見える。出しているブロックから 64 ブロック以上離れると描かない。色は背景に足されるので、`0xBFE0FF` のような淡い色は、昼の草や空の前で白く見える。濃い色を選ぶ。

### SPI

光線は、26 章が第 3 段で足す `saveSynced` と `loadSynced` に載せて送る。新しい通信は作らない。あとから近づいた人にも、チャンクと一緒に届く。置き場所は、MOD が使えない `-beams` という名前の文字列。1 本につき、両端の座標、太さ、色の 8 つの整数を空白で区切って並べる。座標はブロックの角からの差で、太さと同じく 1/256 ブロックの整数にする。1 本は 40 バイトほどで、16 本でも 1 KB に収まる。クライアントは、数と範囲を調べ直し、合わなければ 1 本も描かずに CF2301 を出す。

```java
public interface BlockEntityFactory {                    // 追加分
    boolean hasBeams();                                  // true の種類にだけ描画を登録する
}
public interface BlockEntityCore {                       // 追加分
    /** クライアント側の、描くもの。届いた内容が変わるまで、同じ一覧を返す。 */
    List<BeamQuads> beams();
}
/** 1 本の光線を描く四角形。xyz はブロックの角からの位置で、12 個で 1 枚。どの面も、外から見て反時計回り。 */
public record BeamQuads(float[] xyz, int rgb) {}
```

光線は、両端も閉じた四角い柱（6 面）にし、頂点は共通部が計算する。長さの無いものは描かない。どちらのメソッドも、`BlockEntityFactory` と `BlockEntityCore` を実装しているのは共通部だけなので、backend のコンパイルは変わらない。`render.beam` を作るまでは、`beams()` を呼ばなければよい。カメラを使わないので、どの版でも同じ計算になり、単体テストで向きまで確かめられる。backend は、頂点をその版の書き方で渡すだけになる。

### 世代ごとの実現

どの版も、ブロックエンティティの描画（1.12.2 の `TileEntitySpecialRenderer`、1.17.1 からの `BlockEntityRenderer`）を使う。

| 世代 | 描くメソッド | 頂点の渡し先 | 確認 |
| --- | --- | --- | --- |
| 1.12.2、1.13.2、1.14.2 から 1.14.4 | `render(…, double x, y, z, …)` | `Tessellator`。画像、照明、混ぜ方は自分で設定し、終わったら戻す | 1.12.2、1.13.2、1.14.3 はソース、ほかはコンパイル |
| 1.15 から 1.21.4 | 行列（1.16.5 までの名前は `MatrixStack`）と、描く先の一覧を受ける `render` | `RenderType.lightning()` | 1.19.2、1.21.1 はソース、ほかは対応表 |
| 1.21.5 から 1.21.8 | 同じ。`render` の最後に、カメラの位置（`Vec3`）が増える。1.21.6 から、`shouldRenderOffScreen` の引数が無くなる | 同じ | 1.21.8 はソース。NeoForge の 1.21.5 と 1.21.8 は動作まで |
| 1.21.9 から 1.21.10 | `render` が無くなり、状態を作る `createRenderState`、書き出す `extractRenderState`、描く `submit` に分かれる。型引数に状態のクラスが増える | `SubmitNodeCollector#submitCustomGeometry` に `RenderType.lightning()` | 1.21.9 はソース。NeoForge の 1.21.10 は動作まで |
| 1.21.11 | 同じ | 種類の置き場所が `renderer.rendertype` の `RenderTypes.lightning()` に変わる | ソース |
| 26.1 以降 | 同じ。`submit` が受ける `CameraRenderState` のパッケージが、`renderer.state` から `renderer.state.level` に変わる | 同じ | 26.1、26.2、26.4.1 はソース |

`BeamRenderer` は、この境目ごとに分けてある。

| 登録 | ターゲット | 確認 |
| --- | --- | --- |
| `ClientRegistry` | Forge 1.12.2 から 1.16.5。1.14.4 まではブロックエンティティのクラスごと、1.15 からは種類ごと。1.15 だけは、描画を作る関数ではなく、作った描画を渡す | コンパイルで確認 |
| `EntityRenderersEvent.RegisterRenderers` | 1.17.1 から 26.3。両方のローダー | クラスで確認 |
| クライアント用のレジストリ（`ClientRegistries.BLOCK_ENTITY_RENDERER`） | 26.4 以降。NeoForge には `DependentDeferredRegister.BlockEntityRenderers` がある | クラスで確認。Forge 26.4 での登録の時期は未確認 |

- `lightning` は、26.4.1 まで残っている。`RenderPipelines` が 26.4 で消えても、この経路には関係しない。頂点は位置と色だけで、画像は要らない。
- **描く範囲を広げる。** 広げないと、出しているブロックが画面の外に出たとたんに光線が消える。`getRenderBoundingBox` で、光線の端までを返す。Forge の全版と NeoForge 1.20.1 はブロックエンティティの側、NeoForge は 1.20.2 から描画の側にある（クラスで確認）。1.12.2 は `TileEntity#getRenderBoundingBox`。これに加えて `shouldRenderOffScreen`（1.12.2 は `isGlobalRenderer`）も要る。true にしないと、ブロックのある区画が見えていない間は、範囲を調べる前に飛ばされる。

  | 版 | 画面の外の扱い（ソースで確認） |
  | --- | --- |
  | Forge 1.19.2 から 1.20.1、NeoForge 1.20.1 | `shouldRenderOffScreen` が true のものは、区画に関係なく、`BlockEntity#getRenderBoundingBox` が視界に入れば描く |
  | Forge 1.21.1 | 同じ。ただし範囲を調べず、いつも描く |
  | NeoForge 1.20.4、1.21.1、26.2 | 同じ。範囲は `BlockEntityRenderer#getRenderBoundingBox` で調べる |

  1.21.1 までは、その区画の形が 1 度作られるまで、この一覧に入らない。区画の形は視界に入ったときに作るので、近づいてから 1 度もブロックのほうを見ていなければ、光線も見えないことがある。
- **まだ見ていないもの。** 水、ガラス、雨と重なったときの見え方と、影を付ける MOD を入れたときの見え方。
- **両面で描かない。** 面は外を向くので、裏を消す設定のままでよい。`lightning` は色に透明度を掛けて足し合わせる種類なので、透明度は 255 にする。足し合わせると、明るい所では白に近づく。これでよいかは、目で見て決める。
- 描く範囲は、`BeamQuads.xyz` の最小と最大を、ブロックの位置に足せば求まる。
- 1.21.9 からの描画の状態には、ブロックエンティティではなく、`BeamQuads` の一覧だけを入れる。

## 6. 画像の色付け、光、手の道具

- **画像の色付けは入れない。** 素材ごとに色の付いた PNG を、MOD の側で用意する。26 章の `FluidDef.color` は液体だけのもので、そのまま残す。
- **動作中の光は、26 章で足りる。** 周りを照らすのは `BlockDef.light`、見た目は動作中のモデル。画像の一部だけを暗い所で光らせる指定は入れない。版ごとに書き方が違うため。
- **キーの割り当ては入れない。** どの道具も右クリックで使う。光を結ぶ道具と杖は、1 回目に押した場所を `DataKey` でアイテムに保存し、2 回目で結ぶ。手がかりの杖は、足りない場所に `showDust` を出す。
- **水を置く道具のような、ほかのブロックに向けて使う道具**は、`ItemDef.onUse` の中で `lookedAtBlock` を呼ぶ。バニラのバケツと同じやり方で、「アイテムでブロックを右クリックした」イベントを足さずに済む。
- 望遠鏡の画面で線を引く部品は、26 章の画面の話なので、ここでは決めない。

## 7. 保存、検査、Capability

**保存。** この章で新しく保存するものは無い。効果はバニラが、調律は `PlayerAttachment` が、持ち主の量は `WorldData` が保存する。光線は送るだけで、保存しない。`effects.toml` の ID も、ワールドには書かれない。

**クライアントから届くもの。** この章は、クライアントからサーバーへの通信を足さない。使う入力は、バニラが確かめた右クリックと、プレイヤーの位置と向きだけ。向きは改造したクライアントが自由に送れるので、「見ているから許す」とは考えない。距離と、`mayEdit` か `teleport` の答えを、必ずサーバーで調べる。

**引数。** 範囲の外の数、`NaN`、無限大、範囲の外の色は、共通部が例外にする。`damage`、`heal` の量は 0 より大きく 1,000 以下。クライアントが受け取った光線の数と座標も、描く前に同じ範囲で調べる。

| Capability | 状態 | 段 |
| --- | --- | --- |
| `entity.living` | native。`neoforge-1.21` と `neoforge-1.21.2` だけ limited（ローダーの不具合。25 章） | 3 |
| `entity.dropped-items` | 全ターゲットで native | 3 |
| `player.actions`（2 節のすべて） | 全ターゲットで native | 3 |
| `particle.dust` | 1.12.2 は adapted、ほかは native | 3 |
| `entity.effect` | 全ターゲットで native | 4 |
| `player.interval` | 全ターゲットで adapted | 4 |
| `render.beam` | 全ターゲットで adapted | 4 |

**無くても動く飾りの扱い。** `particle.dust` と `render.beam` は、作れないターゲットがあっても `unsupported` にせず、`limited` にする。呼んでも何も見えないだけで、サーバーの結果は変わらない。`unsupported` にすると、飾りのために MOD が `ifUsable` で分けて書くか、ターゲットを外すことになる。`limited` なら、MOD はそのまま書け、ビルドのときに CF1202 が「光線が見えない」と知らせる。いまは、`limited` になる見込みのターゲットは無い。タンクの中身のような状態で作る見た目は、`block.state` に含まれるので、分けて書かない。

**診断番号。** 案。実装のときに [15 章](15-diagnostics.md) でまとめて割り当てる。

| 番号 | 内容 |
| --- | --- |
| CF2107（新しい） | 対応表に無い `cf:` の名前を、起動時に渡した。`vanillaEffect` と、26 章の `vanillaBlock`、`vanillaItem` で使う |
| CF2203（既存） | `CrossLiving` と `DroppedItem` を、処理のあとに使った |
| CF2204（既存） | `beams()` を書いていない種類で `setBeams` を呼んだ |

## 8. TCK

**サーバーだけで調べる（`tck`）。** 生き物は、ターゲット側のテストのコードが置く。

1. 牛、ゾンビ、防具立て、偽の接続のプレイヤーを範囲の内と外に置く。数、種類、近い順の並びが合い、防具立ては入らない。
2. 牛に 3 のダメージで 3 が返る。直後の 3 は 0、20 tick 後は 3。残りより大きいダメージは、残りの分だけが返る。ドロップは 1 回だけ。死んだあとは 0。
3. 鎧を着たゾンビでも、同じ量が減る。クリエイティブモードのプレイヤーは 0。
4. データの付いた 64 個のアイテムを、40 個分だけ空いたチェストに移す。24 個が残り、合計とデータが変わらない。拾えない印のアイテムは残る。
5. 空いた場所には移り、石の中、読み込まれていない場所、ワールドの外には移らない。断られたとき、位置は変わらず、チャンクも読み込まれない。
6. `mayEdit` が、アドベンチャーモードで false になる。`lookedAtBlock` が、向けたブロックと面、水源を返す。
7. 効果が、決めた長さと強さで付く。`heal` は最大を超えない。対応表のすべての行がゲームにある。
8. `onPlayerInterval` が、1,000 tick で決めた回数だけ呼ばれる。
9. 導管を並べ、壊し、面を切断し、再起動して、6 面の接続の状態が合う。

`BeamQuads` の計算（6 方向、斜め、長さ 0、向き）と、並べ方、引数の範囲は、backend を使わない単体テストで調べる。

**クライアントが要る（`tckNetwork`）。** 光線の一覧が届き、変えると変わり、空にすると消える。離れて戻っても届く。描画の登録があり、光線と粉を出したまま 200 tick 動かして、エラーが出ない。`launch` と `teleport` のあとの位置が、クライアントとサーバーで合う。文字のキーが届く。

**目で見るしかない。** 1 ターゲットにつき 1 度、決めた場所のスクリーンショットを撮って比べる。

- 光線が、どの方向からも見え、色と太さが合う。奥のブロックに隠れる。
- 出しているブロックが画面の外でも、光線が消えない。
- 水、ガラス、雨と重なったときの見え方。版によって前後が違うことは認める。
- 粉の色。タンクの段と、導管の形。

## 段階と見積もり

量は、いまの backend の大きさからの見込みで、測ったものではない。「1 系統」の意味は 26 章と同じ。

| 段 | できるようになるもの | 共通部とツール | 1 系統の backend | 1 系統の TCK |
| --- | --- | --- | --- | --- |
| 3 | 生き物、ダメージ、落ちたアイテム、プレイヤーの操作、粉 | 350 行 | 200 行 | 120 行 |
| 4 | 回復、効果、定期の処理、`drop`、光線 | 350 行 | 150 行 | 70 行 |

26 章の第 3 段と第 4 段の見積もりとは別に要る量。

- 第 3 段のうち、導管とタンクの見た目は、26 章の状態だけで進められる。この章を待たない。
- 光線の描画のソースは、メソッドの形と名前の組で、1.12.2、1.13.2、1.14、1.15 から 1.16.5、1.17.1 から 1.21.4、1.21.5 から 1.21.8、1.21.9 から 1.21.10、1.21.11、26.1 以降の 9 つに分かれる見込み。1 つ 50 行ほど。
- 1.12.2、1.19.2、1.21.1、26.2 の 4 つで通るまで、公開 API を固定しない。光線は、1.21.4 までと 1.21.9 からで作りが違うので、1.21.1 と 26.2 を先に作る。

## 入れないもの

| 機能 | 理由 |
| --- | --- |
| 生き物の種類の ID、名前、装備、AI、湧かせること | 使う MOD が無い。ID は版で名前が変わる。種類の ID と、独自の生き物は、あとから [36 章](36-mobs.md) で足した |
| ダメージの種類と加害者 | 上の「決めたこと」のとおり |
| 効果を外すこと、独自の効果、能力値の変更 | 3 節のとおり |
| 次元をまたぐ移動、読み込まれていない場所への移動 | 使う MOD が無い。チャンクの読み込みを待つ仕組みが要る |
| ほかの MOD への、移動と設置の通知 | イベントが版ごとに違う。「未決定のもの」に置く |
| 毎 tick のプレイヤーの処理、ログインと死亡のイベント | 間隔を空けた処理で足りる |
| 粉のほかの粒子、鳴り続ける音 | 粉の色とバニラの音で足りる |
| 箱、面、アイテム、液体、文字の動く描画、チェストのふた | 使う MOD が無いか、状態で作れる |
| 光線の点滅と動き、画像 | 使う MOD が無い。粉で足りる |
| 画像の色付け、暗い所で光る画像 | 6 節のとおり |
| キーの割り当て、画面の外のクリック | どの道具も右クリックで足りる |

## 危ない点

1. **落ちたアイテムの増殖。** 個数を減らす時期と、実体を消す時期がずれると、増えるか消える。26 章の在庫と同じ共通の `moveTo` だけを通し、相手が途中で断る場合を単体テストに入れる。
2. **描画は自動で確かめにくい。** ログに何も出ずに、見えないだけの不具合がある。頂点の計算を共通部に集め、残りはスクリーンショットで見る。
3. **26.4 の描画の登録。** ローダーの登録のイベントが無くなった。Forge での代わりが使えなければ、その間だけ `render.beam` を `limited` にする。
4. **プレイヤーが死ぬ API。** 量の間違いが、そのまま死亡になる。MOD が説明文に書くことにし、API では止めない。

## 未決定のもの

| 項目 | 選択肢と推奨 |
| --- | --- |
| 作物の成長と、ブロックを壊してドロップを出すこと | `grow` は、下の形で 26 章の 7 節に仮に入れた（2026-12-25）。`breakBlock` も 26 章の 7 節に入れた。作物を育てる設備（第 3 段）と、ブロックを掘る設備（第 4 段）に要る。推奨は、26 章の `CrossWorld` に `boolean grow(BlockPosition)` と `boolean breakBlock(BlockPosition)` を足すこと。決めた形: `grow` はサーバー側だけ。効いたら true、効かない、育ちきった、読み込まれていないときは false で、何も変えない。骨粉のアイテムは要らず、減らず、粒子と音も出さない。伸びる量はバニラの乱数のままなので、適合性テストでは「段階が増えた」ことだけを見る。草の上の花のように、隣に生えるものもバニラのとおり。骨粉の処理（`growCrop`、1.13.2 までは `applyBonemeal`）と `destroyBlock` は、1.12.2 から 26.x までにある |
| ほかの MOD の保護区域 | 推奨は、初めは入れない。`mayEdit` は、バニラの保護だけを見る。公開のサーバーで使うなら、置く前にローダーの設置のイベントを出す形を考える |
