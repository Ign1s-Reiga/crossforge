# 25. API 1 から API 2 への移行

> **実装の状況**
>
> - API 2 の実装より前に、[24 章](24-api-2.md) の設計から書いた手順。API 2 を出すときに、実装に合わせて直し、MOD 作者向けの文書（`docs/guide/`）に移す。そのときは、配布物だけを使って手順のとおりに移せることを確かめる。

API 1 で作った MOD を、API 2 に移す手順。ほとんどは書き換えるだけで済む。ゲームに保存される形は変えないので、移したあとも同じワールドを遊び続けられる。

## 始める前に決めること

**1.12.2 向けの MOD を出し続けるか。** API 2 は 1.12.2 を扱わない。1.12.2 の利用者にも版を出し続けるなら、API 1 のプロジェクトを残す。

- API 1 のプロジェクトでは、API 2.0 の正式版から 12 か月の間、前提MODの不具合とセキュリティの修正を受けられる。
- API 1 と API 2 では、パッケージが違う。同じ共通ソースを両方でビルドすることはできない。両方を出すときは、バージョン管理のブランチなどで分ける。

## 手順

### 1. CLI を API 2 のものに替える

API 2 の配布物を展開し、その `bin/crossforge` を使う。API 1 の CLI では API 2 の MOD をビルドできない。API 2 の CLI でも、API 1 の MOD はビルドできない。

### 2. `crossforge.toml` を直す

```toml
[crossforge]
api = "2.0"                 # "1.0" や "1.1" から
modules = ["core", "item-data", "events", "registry", "content"]

# [targets."forge-1.12.2"] は消す

[targets."neoforge-1.21.1"]
neoforge = "21.1.268"

[targets."neoforge-26.2"]
neoforge = "26.2.0.95"
```

- `forge-1.12.2` が残っていると、ビルドは CF1001 で止まる。
- モジュールの名前は変わらない。`networking` と `modern` も同じ名前で使える。

### 3. `import` を書き換える

パッケージの先頭を、`net.reiga7953.crossforge.api` から `net.reiga7953.crossforge2.api` に替える。その下のパッケージと型の名前は同じ。

```java
// 前
import net.reiga7953.crossforge.api.ModInitializer;
import net.reiga7953.crossforge.api.registry.ItemDef;

// 後
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.registry.ItemDef;
```

### 4. 名前が変わった型を直す

コンパイルが通らない箇所だけを直す。

**クリエイティブタブ。** 現代版のタブと同じ 10 区分になった。API 1 の区分は、次のタブに並んでいた。同じ場所に並べるなら、右の列に替える。

| API 1 | API 2 |
| --- | --- |
| `BUILDING_BLOCKS` | `BUILDING_BLOCKS` |
| `DECORATIONS` | `FUNCTIONAL_BLOCKS` |
| `REDSTONE` | `REDSTONE_BLOCKS` |
| `TOOLS` | `TOOLS_AND_UTILITIES` |
| `COMBAT` | `COMBAT` |
| `FOOD` | `FOOD_AND_DRINKS` |
| `MATERIALS` | `INGREDIENTS` |
| `MISC` | `INGREDIENTS` |

`COLORED_BLOCKS`、`NATURAL_BLOCKS`、`SPAWN_EGGS` も使えるようになった。

**ターゲットの定数。** `Target.FORGE_1_12_2` は無い。ターゲットで処理を分けていた箇所は、`ctx.target()` を `Target.NEOFORGE_1_21_1` か `Target.NEOFORGE_26_2` と比べる。

### 5. 要らなくなった確かめ方を消す（任意）

API 1 では、1.12.2 で使えない機能を、使う前に確かめていた。API 2 ではどのターゲットでも使えるので、確かめるコードは消してよい。残しても動く。

```java
// API 1。1.12.2 には Data Attachment が無いので確かめていた
ctx.capabilities().ifUsable("modern.data-attachment", () -> {
    Attachments attachments = ctx.module(Attachments.class);
    // ...
});

// API 2
Attachments attachments = ctx.module(Attachments.class);
```

### 6. 新しく使えるものを使う（任意）

- 共通コードを Java 21 で書ける。record、sealed、switch 式などが使える。
- ブロックの音、合う道具、道具が無いとドロップしないか、必要な道具の等級を、1 つずつ指定できる。`BlockDef.create(BlockMaterial.STONE)` のような書き方も、これまでどおり使える。
- `UseResult.CONSUME` は、どのターゲットでも腕を振らない。API 1 の 1.12.2 では `SUCCESS` と同じ扱いだった。

### 7. ビルドして確かめる

```text
<API 2 の配布物>/bin/crossforge build
```

`build/crossforge/` に `neoforge-1.21.1` と `neoforge-26.2` の JAR ができる。ゲームでは、API 1 のワールドをそのまま開いて、アイテムのデータとプレイヤーのデータが残っていることを確かめる。

## 保存したデータを引き継ぐための条件

次のものを変えなければ、API 1 で保存したワールドを、移した MOD でそのまま開ける。

- アイテム、ブロック、音声を登録するときの名前（`r.item("copper_hammer", ...)` の `"copper_hammer"` など）。
- `DataKey` と Data Attachment を登録するときの名前と、値の型（`DataType.INT` など）。
- MOD ID（`crossforge.toml` の `mod.id`）。

名前や型を変えると、保存したデータは読まれずに消える。

## 遊ぶ人に伝えること

- API 2 で作った MOD には、前提MOD `crossforge2-runtime-<ターゲット>-*.jar` が要る。
- まだ API 1 のままの MOD も一緒に使うなら、これまでの `crossforge-runtime-<ターゲット>-*.jar` も残す。2 つの前提MODは並べて入れられる。
- 同じ MOD の API 1 版と API 2 版は、MOD ID が同じなので、一緒には入れられない。

## 確かめる項目

- [ ] `crossforge.toml` の `api` が `"2.0"` になっている
- [ ] `forge-1.12.2` のターゲットを消した
- [ ] `import` をすべて `net.reiga7953.crossforge2.api` に替えた
- [ ] クリエイティブタブの区分を直した
- [ ] 登録の名前、`DataKey` と Data Attachment の名前と型、MOD ID を変えていない
- [ ] API 1 のワールドを開いて、データが残っていることを確かめた
- [ ] 1.12.2 の版も出し続けるなら、API 1 のプロジェクトを別に残した
