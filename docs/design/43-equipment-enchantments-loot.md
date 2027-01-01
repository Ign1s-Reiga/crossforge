# 43. どの装備にも効く力、エンチャント、チェストの戦利品

> **実装の状況**
>
> - **3 つのモジュール（`equipment`、`enchantments`、`loot`）を作った（2026-12-27）。** 「作る順番」の 1 から 4。2026-12-28 に、71 のすべてのターゲットに広げた。
> - 3 つのモジュールの `tck` と `tckNetwork` は、71 ターゲットすべてで合格した（[25 章](25-all-versions.md) の「検査の結果」）。`neoforge-1.20.2`、`1.20.3` と、`forge-1.20.6` から `1.21.4` までの 5 つは、強い敵の名前の 1 点だけ、ターゲット別の期待値を使う（下の「作って変えたこと」）。
> - MOD を外して開き直す `tck -PtckRemoved=true` に合格したのは、次の 32（2026-12-28）: `forge-1.13.2`、`1.14.2`、`1.14.4`、`1.15.1`、`1.16.1`、`1.16.2`、`1.16.5`、`1.17.1`、`1.18.2`、`1.19.2`、`1.19.4`、`1.20.1`、`1.20.4`、`1.20.6`、`1.21`、`1.21.1`、`1.21.3`、`1.21.4`、`1.21.5`、`1.21.8`、`1.21.11`、`26.4.1`、`neoforge-1.20.1`、`1.20.4`、`1.20.5`、`1.21`、`1.21.4`、`1.21.5`、`1.21.11`、`26.1.1`、`26.1.2`、`26.4.1`。
> - `forge-1.21.6` から、保護の MOD は取り消しではなく `DENY` を返す。`mineAlso` がそこで止まることは、`forge-1.21.8`、`1.21.11`、`26.4.1` で確かめた。

F は Forge、N は NeoForge。

## 決めたこと

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| どこに乗せるか | `gear` には足さず、新しいモジュール `equipment` を作る | `gear` は「自分の MOD の道具」で、いま 4 ターゲットだけ。`backend.gear()` が空の 67 ターゲットではモジュールごと取れない（CF2004）。`equipment` は「だれの物でもよい装備」で、71 の全部で要る。実装中の `gear` にも触らずに済む |
| 能力値の付け方 | スタックには能力値を書かない。**装備している生き物の側に**、一時的な能力値を付ける | 下の「能力値」 |
| 倒した、湧いた | `equipment` の通知にする | 使い道が装備に限られる。汎用の「死んだ」「湧いた」は作らない |
| エンチャント | Java で定義する。モジュール `enchantments`。1.21 からの JSON は、前提MODが起動中に作る | 中立の JSON も生成器も要らない。効き目は `equipment` の通知の中で段を読んで書く |
| 戦利品 | モジュール `loot`。**チェストに 1 スタック足すだけ** | チェストの元の中身は版で違う。変える API にすると、同じ結果にならない |

### 能力値: 38 章の `setBonuses`（スタックに書く）をやめる理由

1. スタックに能力値を書くと、バニラの元の値（剣の攻撃力など）が消えるので、写しておく必要がある。鉄からネザライトのように強化すると、**古い値が残る**。
2. NBT（1.20.4 まで）と部品（1.20.5 から）で道が 2 つになる。ほかの MOD も同じ場所を書く。
3. 持ち主の側なら、`LivingEquipmentChangeEvent` が 71 の全部にあり、バニラが装備の能力値を付け替えるのと同じ場所で来る。MOD を外しても、スタックには読まれないデータが残るだけ。

代わりに失うもの: バニラの説明欄の「攻撃力 +7」には入らない（自分の説明の行で見せる）。入り直すと、最大体力の付け足しで増えていた分の体力は、元の最大まで減る（装備の付け替えの前に体力が読まれるため。バニラの能力値でも同じ）。

## `equipment`

### 公開 API

パッケージは `net.reiga7953.crossforge2.api.equipment`。依存は core、item-data、entities。

```java
public interface Equipment {
    /** 剣か、道具か、防具か。gear で登録した物、弓、盾、クワなどは空。 */
    @Requires("equipment.kind")     Optional<EquipmentKind> kind(CrossItemStack stack);
    /** その種類の正しい枠に装備している間だけ効く力。サーバーでもクライアントでも呼ばれる。スタックだけを見て答える。 */
    @Requires("equipment.bonus")    void bonuses(Function<CrossItemStack, List<EquipmentBonus>> bonuses);
    /** 種類のある物すべての説明に足す行。null なら出さない。ItemDef.tooltip と同じ形。 */
    @Requires("equipment.tooltip")  void tooltip(String key, Function<CrossItemStack, List<Object>> values);
    @Requires("equipment.strike")   void onStrike(StrikeHandler handler);
    @Requires("equipment.breaking") void onBreaking(BreakingHandler handler);
    @Requires("equipment.kill")     void onKill(KillHandler handler);
    @Requires("equipment.spawn")    void onHostileSpawn(SpawnHandler handler);
}

public enum EquipmentKind { SWORD, AXE, PICKAXE, SHOVEL, HELMET, CHESTPLATE, LEGGINGS, BOOTS }
public enum EquipmentSlot { MAIN_HAND, HEAD, CHEST, LEGS, FEET }
public enum BonusKind { ATTACK_DAMAGE, ATTACK_SPEED, ARMOR, MAX_HEALTH, MOVEMENT_SPEED, MINING_SPEED }
/** MOVEMENT_SPEED と MINING_SPEED は元の値への割合（0.1 で 1 割増し）。ほかは足す量。-1,000 から 1,000。 */
public record EquipmentBonus(BonusKind kind, double amount) { }

public interface StrikeContext {              // プレイヤーが近接で当て、体力が減る直前
    CrossPlayer player(); CrossItemStack stack(); CrossLiving target();
    float damage();                           // 実際に減る体力。鎧、薬、黄色いハートのあと。いまの体力を超えない
}
public interface BreakingContext {            // 正しい道具で掘り、保護の判定が通って、壊れる直前
    CrossPlayer player(); CrossItemStack stack(); CrossWorld world(); BlockPosition position(); CrossBlockState state();
    boolean mineAlso(BlockPosition position); // 同じ人が同じ道具で掘る。だめなら何もせずに false
}
public interface KillContext {                // プレイヤーが近接で、プレイヤー以外を倒し、落とす物が決まったあと
    CrossPlayer player(); CrossItemStack stack(); CrossLiving target();
    void gatherDrops();                       // 落とす物を、倒した人の足元に出す
    void addExperience(int points);           // 1 から 1,000
}
public interface SpawnContext {               // 敵が初めてワールドに入った tick の終わり。1 体に 1 回だけ
    CrossLiving living(); CrossWorld world();
    Random random();                          // 種は UUID で決まる
    CrossItemStack equipment(EquipmentSlot slot);
    void setEquipment(EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops);
    void addBonus(EquipmentBonus bonus);      // その個体に保存される。種類ごとに 1 つ。最大体力なら、体力も満たす
    void setName(String key);
}
```

`StrikeHandler`、`BreakingHandler`、`KillHandler`、`SpawnHandler` は、文脈を 1 つ受け取るだけの interface。すべてサーバー側で呼ぶ。

- 種類ごとの正しい枠: 道具と剣は利き手、防具はその場所。剣を頭に載せても効かない。敵が装備しても効く（`MINING_SPEED` はプレイヤーだけ）。
- 作らないもの: 飛び道具、盾、オフハンド、受けたときの通知、与える量の変更、湧いた理由、落とす物の一覧。どれも、使う MOD が無い。
- `EquipmentSlot` を `EquipmentKind` と別にするのは、`equipment(MAIN_HAND)` に弓なども入るため。

### SPI と分担

`CrossForgeBackend.equipment()`（`Optional`。既定は空で CF2004）を足す。下は設計のときの形で、作ったものとの違いは「作って変えたこと」にある。

```java
public interface EquipmentBackend {
    Optional<EquipmentKind> kind(CrossItemStack stack);
    /** 登録が終わったときに 1 回。needs に入っている通知だけを、ゲームのイベントにつなぐ。空なら呼ばれない。 */
    void listen(Set<EquipmentEvent> needs, EquipmentCore core);
    interface BreakHost { boolean mine(BlockPosition position); int usesLeft(); }
    interface KillHost { void gatherDrops(); void addExperience(int points); }
    interface SpawnHost { UUID uuid(); CrossItemStack equipment(EquipmentSlot slot); void setEquipment(...); void addBonus(...); void setName(String key); }
}
/** 共通部が実装する。 */
public interface EquipmentCore {
    double bonus(BonusKind kind, EquipmentSlot slot, CrossItemStack stack);
    List<ScreenText> tooltip(CrossItemStack stack);
    void strike(...); void breaking(...); void kill(...); void spawn(...);
}
```

| 共通部 | 前提MOD |
| --- | --- |
| 複数の MOD の値の合計、範囲の検査、枠と種類の照合 | 能力値の付け外し、掘る速さ |
| 例外と `null` を受けて、力なしとして扱い、CF2206 を 1 回出す（`readStack` を使う） | イベントの受け口と、種類の見分け |
| `mineAlso` の判定（下）、入れ子を止める印 | ゲームの「プレイヤーが掘る」を呼ぶ |
| 乱数（`new Random(上位 ^ 下位)`）、`EventScope` | 湧いた個体を tick の終わりまでためる、済んだ印の保存 |

**使う MOD が無いとき:** `bonuses` などの登録が無ければ `listen` を呼ばず、イベントを 1 つも聞かない。登録が `tooltip` だけなら説明のイベントだけを聞く。platform の分け方は `GearSupport` と同じ。

### 能力値の付け外し

`LivingEquipmentChangeEvent` が来た枠について、`ATTACK_DAMAGE` から `MOVEMENT_SPEED` の 5 種類を見る。前に付けたものと同じ値なら触らない。違えば外して、0 でなければ一時的なもの（保存しない）として付ける。その生き物に無い能力値は飛ばす。

- 印は、枠と種類で決まる固定のもの。1.20.6 までは `UUID.nameUUIDFromBytes("crossforge2:bonus/<枠>/<種類>")`、1.21 からは `crossforge2:bonus/<枠>/<種類>`。
- **読み込み直後:** 前の装備が空なので、最初の tick に必ず来る。
- **`MINING_SPEED`:** 能力値は 1.20.5 からしか無いので、全ターゲットで `PlayerEvent.BreakSpeed` を使う。元の速さが 1 より大きいときだけ掛ける（素手と同じ速さのブロックには効かせない）。クライアントとサーバーの両方で同じ計算をする。片方だけだと、掘り終わる時がずれてブロックが戻る。

### `mineAlso` の判定

上から順に見て、どれかに当たれば `false`。

1. `mineAlso` の中で起きた別の `onBreaking`（入れ子の通知は出さない。中で起きる保護のイベントは、ふつうに出す）。
2. クリエイティブモード。
3. 元のブロックと同じ場所、または元の場所から 16 ブロックを超える。読み込まれていない。空気。
4. `player.mayEdit` が `false`。
5. 道具の残りの耐久が 2 未満（連鎖で道具を壊さない。元のブロックの分を 1 残す）。
6. ゲームの「プレイヤーが掘る」が `false`。保護の MOD は、この中のイベントで 1 つずつ止められる。

ドロップ、経験値、耐久、空腹、幸運、シルクタッチは、1 つずつ手で掘ったのと同じになる。順は、隣が先、元のブロックが最後。

### 湧いた敵

`EntityJoin` のイベントでは記録だけして、**その tick の終わりに**処理する。1.12.2 の地形生成（`WorldEntitySpawner` の 311 行と 312 行）と `/summon` は、ワールドに入れてから装備を付けるので、入った時点で処理すると上書きされる。

- 済んだ印は `getPersistentData()` の `crossforge2:spawned`。印のある個体は何もしない。
- 対象は、`LivingKind.HOSTILE` で、装備と落とす割合を持つもの（1.16.1 までの `EntityLiving` / `MobEntity`、1.16.2 からの `Mob`）。
- 導入する前からいた敵も、次に読み込まれたときに 1 回だけ対象になる。
- 湧き出し機から来たかどうかは分からない。伝える API も作らない。
- `alwaysDrops` は落とす割合を 2.0 にする。1 より大きいと、バニラは必ず落とし、耐久も減らさない。`false` なら割合を変えない。

### 版ごとの違い

| 点 | ターゲット | 道 |
| --- | --- | --- |
| 種類の見分け | F・N 1.21.4 まで | クラス（`ItemSword`／`SwordItem`、`ArmorItem` と枠など）。`gear` の道具は先に除く |
| | F・N 1.21.5 から | タグ `swords`、`axes`、`pickaxes`、`shovels`、`head_armor`、`chest_armor`、`leg_armor`、`foot_armor`。剣、ツルハシ、防具のクラスが 1.21.5 で、残りが 26.3 で消えた |
| 能力値の印 | 1.20.6 まで / 1.21 から | `UUID` / `ResourceLocation`（1.21.11 から `Identifier`） |
| 一時的なもの | 1.15.2 まで / 1.16.1 から | `applyModifier` と `setSaved(false)` / `addTransientModifier`（1.16.1 は `func_233767_b_`） |
| 掛け算の番号 | 1.13.2 まで / 1.20.4 まで / 1.20.5 から | `1` / `MULTIPLY_BASE` / `ADD_MULTIPLIED_BASE` |
| 当てた量 | F の全部、N 1.20.6 まで | `LivingDamageEvent`。鎧と黄色いハートのあと |
| | N 1.21 から | `LivingDamageEvent.Pre`。黄色いハートの前なので、その分を引く |
| 近接だけにする | 全部 | 直接の相手がプレイヤーで、ダメージの名前が `player`。とげの鎧を除くため |
| 壊す直前 | F の全部、N 26.1.1 まで / N 26.1.2 から | `BlockEvent.BreakEvent` / `BreakBlockEvent`（クライアントでも来るので、サーバーだけ見る）。どちらも優先度は最後、取り消し済みは無視。F 1.21.6 からは、取り消しではなく `Result.DENY` を見る |
| 正しい道具か | 1.15.2 まで / 1.16.2 から | `canHarvestBlock` / `hasCorrectToolForDrops`。1.16.1 は `func_234569_d_`。N 26.4 で、場所を渡す形が消えた |
| プレイヤーが掘る | 1.16.1 まで / 1.16.2 から | `tryHarvestBlock` / `destroyBlock`。中で上のイベントが出る |
| 倒した | 全部 | `LivingDropsEvent`。`doMobLoot` が切でも、落とす物が空でも来る |
| tick の終わり | F 1.20.3 まで / F 1.20.4 から / N 1.20.4 まで / N 1.20.5 から | `ServerTickEvent` の `END` / `Post` / `END` / `Post` |
| イベントの形 | F 1.21.6 から、1.21.9 から | つなぎ方が `EventBus` に変わり、1.21.9 から一部が record |
| 名前 | 1.12.2 | 名札が文字だけなので、サーバーの言語（ふつうは英語）で書く。1.13.2 からは、見る人の言語 |

### Capability と診断

| 行 | 状態 |
| --- | --- |
| `equipment.kind`、`equipment.tooltip`、`equipment.strike`、`equipment.breaking`、`equipment.kill` | `"*"` = `native` |
| `equipment.bonus` | `"*"` = `adapted`（バニラの説明欄に出ない） |
| `equipment.spawn` | `"1.12.2"` = `limited`（名前が見る人の言語にならない）、`"*"` = `native` |

診断は CF2206（`gear` が予約した、スタックを読む関数の失敗）を使い回す。`EquipmentBonus` の範囲外は、作るときの `IllegalArgumentException`。

## `enchantments`

### 公開 API

パッケージは `...api.enchantment`。依存は core、item-data、`equipment`（`EquipmentKind`）。

```java
public interface Enchantments {
    @Requires("enchantment") Handle<CrossEnchantment> enchantment(String path, EnchantmentDef def);
}
public interface CrossEnchantment {
    Id id();
    /** 付いている段。無ければ 0。命令で、定義の最大より大きいこともある。 */
    int level(CrossItemStack stack);
}
public final class EnchantmentDef {
    public static EnchantmentDef create(EquipmentKind... kinds);  // 1 つ以上
    public EnchantmentDef maxLevel(int level);                    // 1 から 5。初めは 1
    public EnchantmentDef rarity(EnchantmentRarity rarity);       // COMMON、UNCOMMON（初め）、RARE、VERY_RARE
    public EnchantmentDef cost(int first, int perLevel);          // 台で出る強さの下限。上限は下限 + 30
}
```

エンチャントの台、本、金床、村人の取引に、バニラの普通のエンチャントと同じように出る。宝物だけ、呪い、一緒に付かない組は作らない。名前の翻訳キーは、全部の版で `enchantment.<MOD ID>.<名前>`。

### 版ごとの作り方

| ターゲット | 登録 | 段の読み方 |
| --- | --- | --- |
| 1.12.2 から 1.20.4 | `Enchantment` を継承。珍しさは同じ名前の列挙。種類は `canApplyAtEnchantingTable` を上書きして `Equipment.kind` で決める（台も金床もここを通る）。分類は、種類に近いものを渡すだけ | `getEnchantmentLevel`（1.16.1 まで）、`getItemEnchantmentLevel`（1.16.2 から） |
| 1.20.5、1.20.6 | `Enchantment.definition(...)`。種類は、下のタグ | 同じ |
| 1.21 から | 登録しない。前提MODの仮想のデータパックに JSON を出す | スタックの一覧から、名前が同じものを探す。ワールドは要らない |

1.21 からの JSON（`data/<MOD ID>/enchantment/<名前>.json`）:

```json
{ "description": {"translate": "enchantment.mymod.vein"},
  "supported_items": "#mymod:enchantable/vein", "weight": 2, "max_level": 3,
  "min_cost": {"base": 15, "per_level_above_first": 9}, "max_cost": {"base": 45, "per_level_above_first": 9},
  "anvil_cost": 4, "slots": ["any"] }
```

- 重みと金床の費用は、珍しさで決まる: 10／5／2／1 と 1／2／4／8。
- タグ `<MOD ID>:enchantable/<名前>`（1.20.5 から）に、`#minecraft:swords` などを並べる。フォルダは 1.20.6 まで `tags/items`、1.21 から `tags/item`。
- `minecraft:non_treasure` に足す（1.21 から）。台（`in_enchanting_table`）、取引（`tradeable`）、戦利品（`on_random_loot`）のタグは、どれもこれを含む（1.21.1、1.21.11、26.4.1 のデータで確認）。
- 仮想のパックは `BlockDataFiles` に `add` で足す。1.21 からの登録の一覧は、このパックも入った一覧から読まれる（`WorldLoader` で確認）。
- 登録が 1 つも無ければ、JSON もタグも出さない。

**Capability:** `enchantment` は `"*"` = `native`、`"1.21+"` = `adapted`（データで作るので、データパックで値を変えられる）。

**診断 CF2112:** エンチャントの定義の誤り（種類が無い、段か費用が範囲外、名前の重複）。起動時に止める。15 章に足す。

**保存:** バニラの形のまま。MOD を外すと、そのエンチャントは消える。

## `loot`

```java
public interface Loot {
    /** チェストの中身が決まるたびに呼ばれる。見せるためだけに引かれることもあるので、ほかの物を変えない。 */
    @Requires("loot.chest") void onChestLoot(ChestLootHandler handler);
}
public interface ChestLootContext {
    Id table();            // 例: minecraft:chests/simple_dungeon
    Random random();       // 種は、ゲームの戦利品の乱数から引く
    void add(CrossItemStack stack);   // 処理 1 回に 1 つまで
}
```

対象は、名前が `chests/` で始まる表。ほかの MOD のものも入る。釣り、敵、ブロックは入らない。

| ターゲット | 道 | 状態 |
| --- | --- | --- |
| F 1.16.5 から、N の全部 | Global Loot Modifier。`gear` の `GearDrops` と同じ登録で、`getQueriedLootTableId()` で表を選ぶ | `native` |
| F 1.12.2、1.14.3 から 1.16.4 | `LootTableLoadEvent` で、項目 1 つの `LootPool` を足す。項目は、引いたときに処理を呼び、無ければ空のスタックを返す | `adapted` |
| F 1.13.2、1.14.2 | 同じ。ただし下の下準備が要る | `adapted`（両方で確かめた） |

- F 1.14.4 から 1.16.4 にも Global Loot Modifier はあるが、表の名前が分からないので使わない。
- **F 1.13.2 と 1.14.2:** Forge の判定が逆で、バニラの表ではイベントが来ない（38 章は 1.14.2 だけと書いているが、1.13.2 も同じ）。判定はパックの名前が `Default` かどうかなので、前提MODの仮想パックから、バニラの `loot_tables/chests/*.json` を**読んでそのまま**渡す。読めなければ CF2207 を 1 回出し、その表には足さない。1.13.2 と 1.14.2 は、これで動いた。
- 表の中からほかのチェストの表を呼ぶと、`LootPool` の道では 2 回足されうる。バニラで表が入れ子になるのは、見た版では 1.21 からの試練の間だけで、そこは Global Loot Modifier の側なので当たらない（1.17.1 には無い。1.16.4 までの実物は見ていない）。
- 使う MOD が無ければ、登録も、下準備もしない。

## 作って変えたこと（`equipment`、`enchantments`、`loot`）

71 のすべてのターゲットで、3 つのモジュールが使える。

| 変えたこと | 理由 |
| --- | --- |
| `EquipmentCore.bonus(種類, 枠, スタック)` を、全部の種類を返す `bonuses(枠, スタック)` と `miningSpeed` に | 種類の数だけ、MOD の関数を呼び直さずに済む |
| 説明の行は `EquipmentCore` ではなく `CrossForgeRuntime.equipmentTooltip` | いままでの `ItemDef.tooltip` と同じ場所。検査もここを読む |
| `MINING_SPEED` を掛ける条件を、「元の速さが 1 より大きい」から「道具がそのブロックに効く（`getDestroySpeed` が 1 より大きい）」に | 元の速さには、水の中、空中、採掘速度上昇が入っていて、素手でも 1 を超え、道具でも 1 を下回る |
| `mineAlso` は、岩盤（固さが負）と液体も断る | ゲームの「プレイヤーが掘る」は、固さを見ない。呼ぶ側が調べる約束なので、そのままだと岩盤が壊れる |
| 道具の残りの耐久は、「2 以上」ではなく「1 つ掘って減る量の 2 倍以上」 | 剣は 1 つ掘ると 2 減る |
| 種類の見分けは、1.20.4 までがクラス、1.20.5 からがタグ | 防具のタグ（`head_armor` など）が 1.20.5 からあり、エンチャントが付く物とそろう。クラスの消える 1.21.5 を境にせずに済む |
| 湧いた敵の乱数は、処理ごとに、同じ種から作り直す | ほかの MOD が何回引いても、結果が変わらない |
| 敵の `addBonus(MINING_SPEED)` は例外 | 敵は掘らない。黙って捨てると気付けない |
| 名前の重複は CF2112 ではなく CF2102 | ほかの登録と同じ番号。CF2112 は定義の誤りだけ |
| 一覧の中の `null` を、共通部が自分で調べる | 古い Java 向けに下げた `List.copyOf` は、`null` を断らない。Java 8 の単体テストで見つけた |
| エンチャントを作るのは、定義を受け取ったときではなく、レジストリの順番が来たとき | 1.20 の途中からの版は、それより前に作ると例外で止まる。1.20.6 の検査で見つけた |

わかったこと。

- **F 1.13.2 の下準備は動く。** 前提MODの仮想パックからバニラの `chests/` の表をそのまま渡すと、`LootTableLoadEvent` が来る。`adapted` に決めた。1.14.2 も同じやり方で動いた（2026-12-28）。別の MOD がバニラの表を差し替えているとき、どちらのパックが勝つかも確かめていない。
- **力は、ゲームの付け替えに消されない。** 持ったままデータを変えても、古い分は残らない。強化台で替えたネザライトの剣は、データを引き継ぎ、新しい元の値に力が足される。
- **入り直した直後の最大体力は 20。** 最初の tick で 24 に戻る。力を保存していないため。体力そのものは、20 に切られている。
- **`onStrike` の中で相手を傷つけると、危ない。** N 26.x は、`LivingDamageEvent.Pre` の間に相手が死ぬと例外を投げる（ソースを読んだ。動かしていない）。API の説明に書いた。
- **MOD を外しても、同じワールドを開ける。** 1.21 からの、データで足したエンチャントでも同じ。剣は残り、エンチャントだけが消える。F 1.12.2、1.17.1 からの代表（上の「実装の状況」）で確かめた。
- **台の抽選にも出る。** 1.21 からは、`non_treasure` に足すだけで台のタグに入る。
- 1.12.2 で湧いた敵の名前は、サーバーの言語になる。Forge 1.12.2 は、ワールドのフォルダに置いた表では `LootTableLoadEvent` を出さないので、そこには足せない。

1.17.1 から 1.20.4 に広げたとき（2026-12-28）。

- 版で違うのは `PlatformEquipment`、`ChestLoot`、`LootSupport`、`EnchantmentSupport` の 4 つで、`forge/1.17.1-1.18.2`、`forge/1.19-1.20.4`、`neoforge/1.20.2-1.20.4` にある。`EquipmentSupport` は、いまは `minecraft/1.13.2+` の 1 つ。ほかの共通のクラス、API、SPI、検査、期待値は変えていない。
- F 1.18.2 までは、登録が `RegistryEvent.Register`、Global Loot Modifier が `GlobalLootModifierSerializer`。装備の付け替え、ダメージ、落とす物のイベントの持ち主は `getEntityLiving()`、掘る速さは `getPlayer()`。湧きは `EntityJoinWorldEvent`。
- F 1.20.4 の `tick` の終わりは、境目にしなくてよい。`ServerTickEvent.Post` は `ServerTickEvent` を継承し、`phase` も `END` なので、1.19 からと同じ受け口で動く。
- **N 1.20.2 と 1.20.3 の専用サーバーは、MOD の翻訳を持たない。** ローダーがサーバーで言語ファイルを読む処理が、データパックの側だけを探し、`assets/` を見ない（Forge は `lang/` だけ `assets/` に読み替え、N 1.20.4 では直っている）。サーバーが名前を文字にすると、`Elite` ではなく `entity.tckmachines.elite` になり、`tck` の `equipment.json` と `equipment-after-restart.json` が期待値と違う。名前は翻訳のキーのまま送るので、プレイヤーには、その人の言語で見える（別の MOD の検査で、クライアントに出る名前を確かめた）。検査は、`expected/neoforge-1.20.2/` と `expected/neoforge-1.20.3/` に、この 1 点だけが違う期待値を置いて、ローダーの不具合として記録した。
- 道具の落とし物とチェストの戦利品は、1 つの一覧で両方効く（1.20.5 からの代表でも同じ）。両方を使う `tckmachines` の `gear.json`（砂を掘るとガラスになる）と `loot.json`（ネザースターが 1 つ足される）が、同じ起動で期待値と一致した。

1.20.5 からに広げたとき（2026-12-28）。

- 版で違うクラスと置き場所。1.21 からの `EnchantmentSupport` は、ローダーの型を使わないので、`minecraft/1.21+` の 1 つで足りる。N 1.21.1 と N 26.2 にあった同じ中身の写しは、消した。

| クラス | フォルダ |
| --- | --- |
| `PlatformEquipment` | `forge/1.20.5-1.21.5`、`forge/1.21.6+`、`neoforge/1.20.5+` |
| `StrikeEvents`（当てた通知のイベントだけ） | `neoforge/1.20.5-1.20.6`、`neoforge/1.21+` |
| `BreakEvents`（壊す直前のイベントだけ） | `neoforge/1.20.5-26.1.1`、`neoforge/26.1.2+` |
| `LootSupport` | `forge/1.20.5-1.21.5`、`forge/1.21.6+`、`neoforge/1.20.5+` |
| `ChestLoot` | `forge/1.20.5-1.21.1`、`forge/1.21.3+`（表そのものも渡される）、`neoforge/1.20.5-26.1.1`、`neoforge/26.1.2+`（`priority()` が要る） |
| `EnchantmentSupport`（1.20.6 まで） | `forge/1.20.6`、`neoforge/1.20.5-1.20.6` |

- F 1.21.9 で record になったイベントは、読む側の名前（`getEntity()` など）がそのままなので、境目にしなくてよい。1.21.8、1.21.9、1.21.11、26.1、26.2、26.3、26.4.1 のソースを比べて確かめた。
- **F 1.21.6 から、ブロックを守る MOD は `BreakEvent` を取り消さず、`Result.DENY` にする。** 取り消し（受け口が `true` を返す）は、残りの受け口を止めるだけで、ブロックは壊れる（`ForgeHooks.onBlockBreakEvent` は `getResult().isDenied()` だけを見る）。最後に聞く受け口も `DENY` のあとに呼ばれるので、`onBreaking` は `DENY` を見て自分で抜ける。検査用の「土地を守る MOD の代わり」も、取り消しから `DENY` に直した。F 1.21.8 の検査で見つけた。
- **F 1.20.6 から 1.21.4 の専用サーバーも、MOD の翻訳を持たない。** N 1.20.2 と同じ形の不具合。`PathPackResources` にあった、`lang/` だけ `assets/` に読み替える行が 1.20.5 からの版で消え、`LanguageHook` が `assets/` を読むように直ったのは 1.21.5（ソースで確かめた）。`tck` の `equipment.json` と `equipment-after-restart.json` で、強い敵の名前が `Elite` ではなく `entity.tckmachines.elite` になる。N 1.20.2 と同じく、この 1 点だけが違う期待値を、`expected/forge-1.20.6/`、`forge-1.21/`、`forge-1.21.1/`、`forge-1.21.3/`、`forge-1.21.4/` に置いた。
- **`tck -PtckRemoved=true` は、敵の読み込みを待ってから体力を読む。** 落ちた物が見えた tick には、ディスクの敵はまだ読み終わっていないことがある。待たずに読んでいたときは、`forge-1.21.4`、`1.21.8`、`neoforge-1.21.4`、`26.1.1` で `elite` が空になった。敵は消えていなかった。
- **検査の試験場は、夜にする。** 敵が日光で燃えないように屋根を置いていたが、影の計算が、敵が湧くまでに間に合わないことがある。
- Global Loot Modifier の一覧の名前空間は、`gear` の `GearDrops.LIST` から取る。1 つのパックに置ける一覧は 1 つなので、2 か所に書くと、食い違ったときに片方が効かなくなる。

1.13.2 から 1.16.5 に広げたとき（2026-12-28）。

- 置き場所。イベントの受け口（`PlatformEquipment`）は 1.14.4 から 1.18.2 まで同じ。1.14.3 までは `TickEvent` のパッケージだけが違う。

| クラス | フォルダ（`forge/`） |
| --- | --- |
| `PlatformEquipment` | `1.13.2-1.14.3`、`1.14.4-1.18.2` |
| `EquipmentActions`、`SpawnedMobs`、`EquipmentKinds`、`CrossForgeEnchantment` | `1.13.2`、`1.14.2-1.16.1`、`1.16.2-1.16.5` |
| `BonusModifiers`（能力値の付け外し） | `1.13.2`、`1.14.2-1.15.2`、`1.16.1`、`1.16.2-1.16.5` |
| `EnchantmentSupport`、`PlatformEnchantments` | `1.13.2-1.16.5` |
| `ChestLoot` | `1.13.2`、`1.14.2`、`1.14.3-1.15.2`、`1.16.1`、`1.16.2-1.16.4`、`1.16.5`（Global Loot Modifier） |

- **ブロックを守る MOD は、`BreakEvent` を取り消す。** `ForgeHooks.onBlockBreakEvent` は `isCanceled()` を見る（1.13.2、1.14.2、1.15.2、1.16.1 のソースと、上の 7 つの保護の検査で確かめた）。
- **1.14.2 のエンチャントには、強さの上限が無い。** 台の抽選は下限だけを見る（1.14.3 で上限が入った）。`cost` の「下限 + 30」は効かない。下限が 12 で 1 段だけのエンチャントなら、上限の 42 を超える強さ 43 以上でも候補に残る。台の強さは 47 まで。強さ 43 以上は、いちばん上の段（30）で金の剣や斧のとき、約 2.6 %（1.14.2 と 1.14.3 のソースを読み、式で計算した。ゲームでは比べていない）。
- 1.16.1 から 1.16.4 の `LootEntry` は種類を返すが、使うのは表を JSON に書き出すときだけ。空の項目の種類を返しておく。
- 道具は、1.13.2 から、傷が最大に届いた時点で壊れる。残りの回数に 1 を足すのは 1.12.2 だけ。
- 強い敵の名前は、検査した 7 つとも `Elite`。ターゲット別の期待値は要らなかった。

## 検査

共通の検査用 MOD（`showyard`）で、次を見る。

| 手順 | 見ること |
| --- | --- |
| 種類 | 鉄の 8 種類が正しい。弓、クワ、盾、`gear` の道具は空 |
| 能力値 | 鉄の剣に攻撃力 +2。元の攻撃力に 2 足された値になる。持ち替えると戻る。頭に載せても付かない |
| 最大体力 | チェストプレートに +4 で 24。脱ぐと 20。保存して入り直すと、また 24 |
| 掘る速さ | +50 % で、掘る進みが 1.5 倍。素手では変わらない |
| 当てた量 | 鎧の無い牛、鎧のあるゾンビ、残り体力 1 の相手、黄色いハートのある相手。とげの鎧では呼ばれない |
| `mineAlso` | 隣が壊れて落ちる。耐久が 2 減る。保護した場所、クリエイティブ、残り耐久 1 では `false` |
| 倒した | 落とした物の数が変わらず、足元に来る。経験値が増える |
| 湧いた | 1 回だけ。保存して読み直しても 2 回めは無い。必ず落とす |
| エンチャント | `/enchant` で付けて段が読める。剣だけのものはツルハシに付かない |
| チェスト | 表を指定したチェストを開くと 1 つ足される。釣りの表では呼ばれない |
| 使う MOD が無い | イベントの登録が 0（共通部の単体テスト `EquipmentTest`、`LootTest`） |

`tckNetwork` では、説明の行と、エンチャントの本、掘る速さがクライアントとずれないことを見る。

## 行数の見立て

| 場所 | 行 |
| --- | --- |
| API（`equipment`、`enchantments`、`loot`） | 420 |
| SPI | 150 |
| 共通部 | 450 |
| 前提MOD: `equipment` | 1,900 から 2,500 |
| 前提MOD: `enchantments` | 600 から 800 |
| 前提MOD: `loot` | 400 から 550 |

前提MODの分は、版の境目の数から見積もった推測。

## 作る順番

すべて済んだ。

1. `equipment` の `kind`、`bonuses`、`tooltip` を、代表 4 つ（1.12.2、F 1.19.2、N 1.21.1、26.2）で通す。
2. `onStrike`、`onKill`、`onBreaking`。続けて `onHostileSpawn`。
3. `loot` を代表 4 つと F 1.15.1 で通す。**ここで F 1.13.2 の下準備も試し、だめなら `unsupported` に決める。**
4. `enchantments` を代表 4 つと F 1.20.6 で通す。
5. 残りのターゲットへ広げる。1.17.1 からと、F 1.13.2 から 1.16.5 の順に、2026-12-28 に済んだ。

## 危ない点

1. **チェストの戦利品（F 1.14.2）。** イベントが来る条件を、パックの名前で作る案は、1.13.2 と 1.14.2 の両方で動いた。別の MOD が同じ表を差し替えているときの順番は、確かめていない。
2. **1.21 からのエンチャントを、起動中に作るデータパックで足すこと。** JSON が 1 つ読めないだけで、ワールドが開けなくなる。既にあるワールドと、MOD を外したあとも調べる。
3. **掘る途中に、ほかのブロックを掘ること。** イベントの中から、同じイベントを出す処理を呼ぶ。保護や一括破壊の MOD と重なったときの順番は、ゲームでしか分からない。

## 選んだ形

どれも左の列で作った。**新しいモジュールと、能力値の付け方は、この形で確定した（2027-01-01）。** ほかの行は、2.0.0 のあとでも、いまの形を壊さずに変えられる。

| 論点 | 選んだ形 | ほかの案 | 理由 |
| --- | --- | --- | --- |
| 新しいモジュール | `equipment` を `gear` と分ける | `gear` に足す | 役目が違う。`gear` は自分で作る道具、`equipment` はどの MOD の装備にも効く力。決めたときの理由は、対応するターゲットの数の違いだったが、いまはどちらも 71 ターゲットで使える |
| 能力値 | 持ち主に付ける。バニラの説明欄に出ない | スタックに書く | 強化したあとに古い値が残らない |
| 湧いた理由 | 渡さない | API に足す | 理由の取り方が版で違う |
| 導入前からいた敵 | 1 回だけ対象にする | 対象にしない | 見分けるには、導入した時刻の保存が要る |

## 省いたもの、確かめていないもの

### 省いたもの

弓、盾、クワ、オフハンド、独自の能力値。

### 確かめたこと（ソースを読んだ）

- 上の「版ごとの違い」の表の、イベント、クラス、タグ、メソッドの有無と名前。71 ターゲットのソースの索引で調べた。
- 1.12.2 の地形生成と `/summon` は、敵をワールドに入れてから装備を付ける。F 1.14.4、1.16.5、1.19.2、N 1.21.1、26.4.1 の湧き、湧き出し機、`/summon` は、付けてから入れる順に見える。ほかの版は見ていない。
- 「プレイヤーが掘る」の中で保護のイベントが出る。71 の全部。
- 台で付く物を決めるのは、1.20.4 まで `canApplyAtEnchantingTable`、1.20.5 からはタグ。
- F 1.13.2 と 1.14.2 で、`LootTableLoadEvent` の判定が逆。

### 確かめていないこと

- 保護と一括破壊の MOD の実物と、一緒に入れたときの動き。検査は、イベントを取り消す代わりのものでしている。
- 性能。敵 200 体、プレイヤー 10 人での、装備の付け替えと湧きの処理の時間。
