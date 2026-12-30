# API 1 から API 2 への移行

> この手順は API 2 の開発版（`2.0.0-alpha`）に合わせて書いています。2.0.0 を出すまでに変わることがあります。

API 1（CrossForge 1.x）で作った MOD を、API 2（CrossForge 2）に移す手順です。ほとんどは書き換えるだけで済みます。ゲームに保存される形は変えていないので、移したあとも同じワールドを遊び続けられます。

## 始める前に決めること

**いつ移すか。** API 2 は、API 1 のターゲットをすべて含みます。1.12.2 の利用者にも、API 2 で作った版を出せます。API 2 の正式版を待つ間は、API 1 のプロジェクトを残せます。

- API 1 のプロジェクトでは、API 2.0 の正式版から 12 か月の間、前提MODの不具合とセキュリティの修正を受けられます。
- API 1 と API 2 では、パッケージが違います。同じ共通ソースを両方でビルドすることはできません。両方を出すときは、バージョン管理のブランチなどで分けます。

## 手順

### 1. CLI を API 2 のものに替える

API 2 の配布物を展開し、その `bin/crossforge` を使います。動かすには JDK 21 以上が要ります。API 1 の CLI では API 2 の MOD をビルドできません。API 2 の CLI でも、API 1 の MOD はビルドできません（CF1002）。

### 2. `crossforge.toml` を直す

```toml
[crossforge]
api = "2.0"                 # "1.0" や "1.1" から
modules = ["core", "item-data", "events", "registry", "content"]

[targets."forge-1.12.2"]
forge = "14.23.5.2860"      # mcp と toolchain は消す

[targets."neoforge-1.21.1"]
neoforge = "21.1.268"

[targets."neoforge-26.2"]
neoforge = "26.2.0.95"
```

- `forge-1.12.2` では、`mcp` と `toolchain` の行を消し、`forge` を新しくします。API 1 では `14.23.5.2847` しか書けませんでした。
- モジュールの名前は変わりません。`networking` や `modern` を使っている MOD は、`modules` にそのまま残します（手順 5 の例の `Attachments` は `modern` にあります）。

### 3. `import` を書き換える

パッケージの先頭を、`net.reiga7953.crossforge.api` から `net.reiga7953.crossforge2.api` に替えます。その下のパッケージと型の名前は同じです。

```java
// 前
import net.reiga7953.crossforge.api.ModInitializer;
import net.reiga7953.crossforge.api.registry.ItemDef;

// 後
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.registry.ItemDef;
```

### 4. 名前が変わった型を直す

コンパイルが通らない箇所だけを直します。

**クリエイティブタブ。** バニラのタブと同じ 10 区分になりました。API 1 の区分は、次のタブに並んでいました。同じ場所に並べるなら、右の列に替えます。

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

`COLORED_BLOCKS`、`NATURAL_BLOCKS`、`SPAWN_EGGS` も使えるようになりました。アイテムの既定のタブは `INGREDIENTS` です（API 1 の `MISC` と同じ場所）。

**ターゲットの定数。** `Target.FORGE_1_12_2` はありません。`Target.of("forge", "1.12.2")` と書きます。Forge 1.16.5 は `Target.of("forge", "1.16.5")` です。ターゲットで処理を分けていた箇所は、`ctx.target()` を、これらや `Target.NEOFORGE_1_21_1`、`Target.NEOFORGE_26_2` と比べます。API 2 には Forge 1.19 の `Target.FORGE_1_19_2` と `Target.FORGE_1_19_4` もあります。

**値の型。** `Id`、`Position`、`BlockPosition`、`Target` は record になりました。`of` や `parse` での作り方と、`namespace()` や `x()` などの読み方は変わりません。

**1.12.2 の `itemId()`。** 番号で種類を分けているアイテムは、`minecraft:planks/2` のように番号が付くようになりました。API 1 は、どの種類でも `minecraft:planks` を返していました。

### 5. 要らなくなった確かめ方を消す（任意）

API 1 では、1.12.2 で使えない機能を、使う前に確かめていました。API 2 ではどのターゲットでも使えるので、確かめるコードは消してかまいません。残しても動きます。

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

- 共通コードを Java 17 で書けます。record、sealed、switch 式などが使えます。
- ブロックの音（`sound`）、合う道具（`tool`）、道具が無いとドロップしないか（`requiresTool`）、必要な道具の等級（`toolTier`）を、1 つずつ指定できます。`BlockDef.create(BlockMaterial.STONE)` のような書き方も、これまでどおり使えます。

### 7. ビルドして確かめる

```text
<API 2 の配布物>/bin/crossforge build
```

`build/crossforge/` に、`crossforge.toml` に書いたターゲットごとの JAR ができます。ゲームでは、API 1 のワールドをそのまま開いて、アイテムのデータとプレイヤーのデータが残っていることを確かめます。

## 保存したデータを引き継ぐための条件

次のものを変えなければ、API 1 で保存したワールドを、移した MOD でそのまま開けます。

- アイテム、ブロック、音声を登録するときの名前（`r.item("copper_hammer", ...)` の `"copper_hammer"` など）。
- `DataKey` と Data Attachment を登録するときの名前と、値の型（`DataType.INT` など）。
- MOD ID（`crossforge.toml` の `mod.id`）。

名前や型を変えると、保存したデータは読まれずに消えます。

## 遊ぶ人に伝えること

- API 2 で作った MOD には、前提MOD `crossforge2-runtime-<ターゲット>-*.jar` が要ります。
- まだ API 1 のままの MOD も一緒に使うなら、これまでの `crossforge-runtime-<ターゲット>-*.jar` も残します。2 つの前提MODは並べて入れられます。
- 同じ MOD の API 1 版と API 2 版は、MOD ID が同じなので、一緒には入れられません。

## 確かめる項目

- [ ] `crossforge.toml` の `api` が `"2.0"` になっている
- [ ] `forge-1.12.2` のターゲットから `mcp` と `toolchain` を消した
- [ ] `import` をすべて `net.reiga7953.crossforge2.api` に替えた
- [ ] クリエイティブタブの区分を直した
- [ ] 登録の名前、`DataKey` と Data Attachment の名前と型、MOD ID を変えていない
- [ ] API 1 のワールドを開いて、データが残っていることを確かめた
