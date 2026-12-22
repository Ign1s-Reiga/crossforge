# CrossForge で MOD を作る

CrossForge は、1 つの共通ソースから Forge 1.12.2、NeoForge 1.21.1、NeoForge 26.2 用の MOD を別々に生成します。この文書では、最初の MOD を作って Forge 1.12.2 と NeoForge 26.2 のゲームに入れるところまでを説明します。NeoForge 1.21.1 も同じ手順です。

- 書ける内容の一覧: [reference.md](reference.md)
- 感想と不具合の報告のしかた: [trial.md](trial.md)

## 必要なもの

- JDK 17 以上。`java -version` で確かめます。CrossForge を動かすためのもので、コンパイルに使う JDK 8、21、25 は、無ければ自動で取得します。
- インターネット接続。最初のビルドで、Gradle、JDK、Minecraft、Forge、NeoForge を取得します。
- 空き容量 5 GB ほど。

1.12.2 の最初のビルドは、逆コンパイルのために数分かかります。2 回目からは数秒です。

## 配布物の中身

| フォルダ | 内容 |
| --- | --- |
| `bin/` | `crossforge` コマンド |
| `runtime/` | 前提MOD。遊ぶ人も `mods` フォルダに入れる |
| `examples/example-mod/` | 動く見本。右クリックで使うハンマーと、叩くと鳴る鐘 |
| `docs/` | この文書、API の Javadoc（`docs/api/index.html`）、使える ID の一覧（`docs/content/`） |

## 最初の MOD

好きな場所に `mymod` というフォルダを作り、次の 5 つのファイルを置きます。

**`crossforge.toml`**

```toml
[mod]
id = "mymod"
name = "My Mod"
version = "1.0.0"
entrypoint = "com.example.mymod.MyMod"
license = "MIT"

[crossforge]
api = "1.0"
modules = ["core", "item-data", "events", "registry"]

[targets."forge-1.12.2"]
forge = "14.23.5.2847"
mcp = "stable_39"

[targets."neoforge-26.2"]
neoforge = "26.2.0.95"
```

`[targets."..."]` に書いたターゲットの分だけ JAR ができます。NeoForge 1.21.1 にも出すときは、次の 2 行を足します。

```toml
[targets."neoforge-1.21.1"]
neoforge = "21.1.268"
```

**`src/common/java/com/example/mymod/MyMod.java`**

```java
package com.example.mymod;

import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.ModContext;
import net.reiga7953.crossforge.api.ModInitializer;
import net.reiga7953.crossforge.api.event.UseResult;
import net.reiga7953.crossforge.api.registry.CreativeTab;
import net.reiga7953.crossforge.api.registry.ItemDef;
import net.reiga7953.crossforge.api.registry.Registrar;
import net.reiga7953.crossforge.api.world.CrossSound;
import net.reiga7953.crossforge.api.world.SoundCategory;

public final class MyMod implements ModInitializer {
    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        Handle<CrossSound> chime = r.sound("wand_chime");

        r.item("wand", ItemDef.create()
                .durability(50)
                .creativeTab(CreativeTab.TOOLS)
                .onUse(use -> {
                    // クライアント側とサーバー側の両方で呼ばれる。状態を変えるのはサーバー側だけ
                    if (use.isClientWorld()) return UseResult.SUCCESS;
                    use.stack().damage(1, use.player());
                    use.world().playSound(use.player().position(), chime, SoundCategory.PLAYERS, 1.0f, 1.5f);
                    return UseResult.SUCCESS;
                }));
    }
}
```

**`src/common/resources/crossforge/lang/en_us.json`**

```json
{
  "item.mymod.wand": "Wand"
}
```

**`src/common/resources/crossforge/recipes/wand.json`**

```json
{
  "type": "crossforge:shaped",
  "pattern": ["G", "S", "S"],
  "key": { "G": "cf:ingots/gold", "S": "cf:stick" },
  "result": { "item": "mymod:wand" }
}
```

**`src/common/resources/crossforge/sounds/wand_chime.json`**

```json
{
  "type": "crossforge:alias",
  "sound": "cf:block.note_block.chime"
}
```

見た目を付けるには、`textures/item/wand.png` に 16×16 の画像を置き、`models/item/wand.json` を足します。無くても動きますが、ゲーム内では「欠けたテクスチャ」の表示になります。

**`src/common/resources/crossforge/models/item/wand.json`**

```json
{
  "type": "crossforge:handheld",
  "texture": "mymod:wand"
}
```

## ビルドする

`mymod` フォルダで実行します。`<配布物>` は、CrossForge を展開した場所です。

```text
<配布物>/bin/crossforge build
```

成功すると、`mymod/build/crossforge/` にターゲットごとの JAR ができます。上の例では 2 つです。

```text
mymod-1.0.0-forge-1.12.2.jar
mymod-1.0.0-neoforge-26.2.jar
```

問題があれば、番号、ファイルの行、対処を表示して止まります。

```text
error[CF1301]: 'cf:stik' は対応表にありません
  --> src/common/resources/crossforge/recipes/wand.json:4
  |
4 |   "key": { "G": "cf:ingots/gold", "S": "cf:stik" },
  |
   = もしかして: cf:stick
```

`.crossforge/` と `build/` は生成物です。バージョン管理に含めず、中のファイルは編集しないでください。

## 動かす

ビルドしたあとに、生成された開発環境からゲームを起動できます。MOD と前提MOD が入った状態になります。

```text
cd .crossforge/targets/neoforge-26.2
./gradlew runClient
```

`forge-1.12.2` も同じです。`-Dcrossforge.strict=true` を付けると、API の誤った使い方の警告が例外になり、見つけやすくなります。

普段遊んでいる環境で試すときは、同じバージョンの 2 つのファイルを `mods` フォルダに入れます。

| ゲーム | 入れるもの |
| --- | --- |
| Forge 1.12.2 | `runtime/crossforge-runtime-forge-1.12.2-*.jar` と `mymod-1.0.0-forge-1.12.2.jar` |
| NeoForge 1.21.1 | `runtime/crossforge-runtime-neoforge-1.21.1-*.jar` と `mymod-1.0.0-neoforge-1.21.1.jar` |
| NeoForge 26.2 | `runtime/crossforge-runtime-neoforge-26.2-*.jar` と `mymod-1.0.0-neoforge-26.2.jar` |

1.12.2 は、Forge 14.23.5.2860 以降を使ってください。それより前の版には、Log4j の深刻な脆弱性（CVE-2021-44228）が残っているか、修正直後の不具合があります。`crossforge.toml` に書く 2847 は開発環境で使う版で、遊ぶときの版とは別です。

## IDE で開く

```text
<配布物>/bin/crossforge ide
```

`mymod` フォルダを IntelliJ IDEA で開くと、共通コードと各ターゲットをまとめて読み込みます。`crossforge.toml` や `src/common/resources/` を変えたら、`crossforge sync` を実行してから Gradle を再読み込みします。

IDE での読み込みは、まだ十分に確かめていません。うまくいかない場合は [trial.md](trial.md) の方法で教えてください。
