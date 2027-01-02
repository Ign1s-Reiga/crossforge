# CrossForge で MOD を作る

CrossForge 2 は、1 つの共通ソースから、Forge 1.12.2、1.13.2、1.14.2 から 1.14.4、1.15 から 1.15.2、1.16.1 から 1.16.5、1.17.1、1.18 から 1.18.2、1.19 から 1.19.4、1.20 から 1.20.4、1.20.6、1.21、1.21.1、1.21.3 から 1.21.11、26.1 から 26.4.1 と、NeoForge 1.20.1 から 1.20.6、1.21 から 1.21.11、26.1 から 26.4.1 用の MOD を別々に生成します。この文書では、最初の MOD を作って NeoForge の 2 つのゲームに入れるところまでを説明します。Forge のターゲットも、同じ手順で足せます。

> この版は API 2 の正式版です。API 2.0 の型とメンバーは、2.x の間は互換性の無い形では変えません。API 1 で作った MOD を移す手順は [migration.md](migration.md) にあります。

- 書ける内容の一覧: [reference.md](reference.md)
- 向きやデータを持つブロックの作り方: [machines.md](machines.md)
- 感想と不具合の報告のしかた: [trial.md](trial.md)

## 必要なもの

- JDK 21 以上。`java -version` で確かめます。CrossForge を動かすためのもので、コンパイルに使う JDK 8、17、21、25 は、無ければ自動で取得します。
- インターネット接続。最初のビルドで、Gradle、JDK、Minecraft、Forge か NeoForge を取得します。
- 空き容量 5 GB ほど。

Forge 1.16.3 と 1.16.4 は、8u321 からの Java 8 では、MOD が無くても起動しません（`NoSuchMethodError: sun.security.util.ManifestEntryVerifier`）。Forge に入っている ModLauncher と Java の[組み合わせの問題](https://github.com/McModLauncher/modlauncher/issues/91)で、前提MODが読み込まれる前に止まるので、CrossForge では直せません。

- 公式のランチャーの Java で遊ぶなら、何もしなくて構いません。ランチャーが入れる Java 8 は、どの OS でも 8u321 より古いものです（Windows は 8u51）。
- サーバーなど、自分で Java を選ぶときは、8u321 より前の Java 8 で起動します。8u302 で、サーバーとクライアントが動くことを確かめました。古い Java には、あとで直されたセキュリティの問題が残っています。
- 版を選べるなら、Forge 1.16.5 を使ってください。新しい Java 8 でも起動します。

Forge 1.20.1 までのいくつかの版では、まれに、サーバーへのログインが `ConcurrentModificationException` で失敗します。Forge の不具合です。もう一度つなぎ直してください。

最初のビルドは、ゲームの取得と準備のために数分かかります。Forge のターゲットは 10 分を超えることもあります。NeoForge 1.20.2、1.20.3、1.20.5 は、MOD のプロジェクトごとに、最初のビルドが 8 から 20 分かかります（ゲームの準備の結果を、プロジェクトの間で使い回さないため）。2 回目からは、変えていなければ、ターゲット 1 つにつき 10 秒から 20 秒ほどです。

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
api = "2.0"
modules = ["core", "item-data", "events", "registry"]

[targets."neoforge-1.21.1"]
neoforge = "21.1.268"

[targets."neoforge-26.2"]
neoforge = "26.2.0.95"
```

`[targets."..."]` に書いたターゲットの分だけ JAR ができます。一部だけを書けば、その JAR だけを作ります。Forge のターゲットには `forge = "52.1.22"` のように Forge の版を、NeoForge のターゲットには `neoforge = "21.1.268"` のように NeoForge の版を書きます。使えるターゲットと、確かめた版は [reference.md](reference.md) の表にあります。1.12.2 だけの違いは [reference.md](reference.md#1122-だけの違い) にあります。

**`src/common/java/com/example/mymod/MyMod.java`**

```java
package com.example.mymod;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.CreativeTab;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.SoundCategory;

public final class MyMod implements ModInitializer {
    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        Handle<CrossSound> chime = r.sound("wand_chime");

        r.item("wand", ItemDef.create()
                .durability(50)
                .creativeTab(CreativeTab.TOOLS_AND_UTILITIES)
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
mymod-1.0.0-neoforge-1.21.1.jar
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

### ネットワークの無いところでビルドする

Forge のターゲットは、ゲームの版の一覧を 1 時間ごとに取り直すので、ネットワークが無いと `crossforge build` が CF1501 で止まることがあります。一度ビルドしたことがあれば、生成されたフォルダで直接ビルドできます。JAR は、そのフォルダの `build/mod/` にできます。

```text
cd .crossforge/targets/forge-1.19.2
./gradlew build --offline
```

## 動かす

ビルドしたあとに、生成された開発環境からゲームを起動できます。MOD と前提MOD が入った状態になります。

```text
cd .crossforge/targets/neoforge-26.2
./gradlew runClient
```

ほかのターゲットも同じです。Forge のターゲットは、最初の `runClient` で音声などのファイルを 1 つずつ取得するので、10 分ほどかかることがあります。`-Dcrossforge.strict=true` を付けると、API の誤った使い方の警告が例外になり、見つけやすくなります。

普段遊んでいる環境で試すときは、同じバージョンの 2 つのファイルを `mods` フォルダに入れます。

| ゲーム | 入れるもの |
| --- | --- |
| Forge 1.12.2 | `runtime/crossforge2-runtime-forge-1.12.2-*.jar` と `mymod-1.0.0-forge-1.12.2.jar` |
| Forge 1.13.2 | `runtime/crossforge2-runtime-forge-1.13.2-*.jar` と `mymod-1.0.0-forge-1.13.2.jar` |
| Forge 1.14.2 | `runtime/crossforge2-runtime-forge-1.14.2-*.jar` と `mymod-1.0.0-forge-1.14.2.jar` |
| Forge 1.14.3 | `runtime/crossforge2-runtime-forge-1.14.3-*.jar` と `mymod-1.0.0-forge-1.14.3.jar` |
| Forge 1.14.4 | `runtime/crossforge2-runtime-forge-1.14.4-*.jar` と `mymod-1.0.0-forge-1.14.4.jar` |
| Forge 1.15 | `runtime/crossforge2-runtime-forge-1.15-*.jar` と `mymod-1.0.0-forge-1.15.jar` |
| Forge 1.15.1 | `runtime/crossforge2-runtime-forge-1.15.1-*.jar` と `mymod-1.0.0-forge-1.15.1.jar` |
| Forge 1.15.2 | `runtime/crossforge2-runtime-forge-1.15.2-*.jar` と `mymod-1.0.0-forge-1.15.2.jar` |
| Forge 1.16.1 | `runtime/crossforge2-runtime-forge-1.16.1-*.jar` と `mymod-1.0.0-forge-1.16.1.jar` |
| Forge 1.16.2 | `runtime/crossforge2-runtime-forge-1.16.2-*.jar` と `mymod-1.0.0-forge-1.16.2.jar` |
| Forge 1.16.3 | `runtime/crossforge2-runtime-forge-1.16.3-*.jar` と `mymod-1.0.0-forge-1.16.3.jar` |
| Forge 1.16.4 | `runtime/crossforge2-runtime-forge-1.16.4-*.jar` と `mymod-1.0.0-forge-1.16.4.jar` |
| Forge 1.16.5 | `runtime/crossforge2-runtime-forge-1.16.5-*.jar` と `mymod-1.0.0-forge-1.16.5.jar` |
| Forge 1.17.1 | `runtime/crossforge2-runtime-forge-1.17.1-*.jar` と `mymod-1.0.0-forge-1.17.1.jar` |
| Forge 1.18 | `runtime/crossforge2-runtime-forge-1.18-*.jar` と `mymod-1.0.0-forge-1.18.jar` |
| Forge 1.18.1 | `runtime/crossforge2-runtime-forge-1.18.1-*.jar` と `mymod-1.0.0-forge-1.18.1.jar` |
| Forge 1.18.2 | `runtime/crossforge2-runtime-forge-1.18.2-*.jar` と `mymod-1.0.0-forge-1.18.2.jar` |
| Forge 1.19 | `runtime/crossforge2-runtime-forge-1.19-*.jar` と `mymod-1.0.0-forge-1.19.jar` |
| Forge 1.19.1 | `runtime/crossforge2-runtime-forge-1.19.1-*.jar` と `mymod-1.0.0-forge-1.19.1.jar` |
| Forge 1.19.2 | `runtime/crossforge2-runtime-forge-1.19.2-*.jar` と `mymod-1.0.0-forge-1.19.2.jar` |
| Forge 1.19.3 | `runtime/crossforge2-runtime-forge-1.19.3-*.jar` と `mymod-1.0.0-forge-1.19.3.jar` |
| Forge 1.19.4 | `runtime/crossforge2-runtime-forge-1.19.4-*.jar` と `mymod-1.0.0-forge-1.19.4.jar` |
| Forge 1.20 | `runtime/crossforge2-runtime-forge-1.20-*.jar` と `mymod-1.0.0-forge-1.20.jar` |
| Forge 1.20.1 | `runtime/crossforge2-runtime-forge-1.20.1-*.jar` と `mymod-1.0.0-forge-1.20.1.jar` |
| Forge 1.20.2 | `runtime/crossforge2-runtime-forge-1.20.2-*.jar` と `mymod-1.0.0-forge-1.20.2.jar` |
| Forge 1.20.3 | `runtime/crossforge2-runtime-forge-1.20.3-*.jar` と `mymod-1.0.0-forge-1.20.3.jar` |
| Forge 1.20.4 | `runtime/crossforge2-runtime-forge-1.20.4-*.jar` と `mymod-1.0.0-forge-1.20.4.jar` |
| Forge 1.20.6 | `runtime/crossforge2-runtime-forge-1.20.6-*.jar` と `mymod-1.0.0-forge-1.20.6.jar` |
| Forge 1.21 | `runtime/crossforge2-runtime-forge-1.21-*.jar` と `mymod-1.0.0-forge-1.21.jar` |
| Forge 1.21.1 | `runtime/crossforge2-runtime-forge-1.21.1-*.jar` と `mymod-1.0.0-forge-1.21.1.jar` |
| Forge 1.21.3 | `runtime/crossforge2-runtime-forge-1.21.3-*.jar` と `mymod-1.0.0-forge-1.21.3.jar` |
| Forge 1.21.4 | `runtime/crossforge2-runtime-forge-1.21.4-*.jar` と `mymod-1.0.0-forge-1.21.4.jar` |
| Forge 1.21.5 | `runtime/crossforge2-runtime-forge-1.21.5-*.jar` と `mymod-1.0.0-forge-1.21.5.jar` |
| Forge 1.21.6 | `runtime/crossforge2-runtime-forge-1.21.6-*.jar` と `mymod-1.0.0-forge-1.21.6.jar` |
| Forge 1.21.7 | `runtime/crossforge2-runtime-forge-1.21.7-*.jar` と `mymod-1.0.0-forge-1.21.7.jar` |
| Forge 1.21.8 | `runtime/crossforge2-runtime-forge-1.21.8-*.jar` と `mymod-1.0.0-forge-1.21.8.jar` |
| Forge 1.21.9 | `runtime/crossforge2-runtime-forge-1.21.9-*.jar` と `mymod-1.0.0-forge-1.21.9.jar` |
| Forge 1.21.10 | `runtime/crossforge2-runtime-forge-1.21.10-*.jar` と `mymod-1.0.0-forge-1.21.10.jar` |
| Forge 1.21.11 | `runtime/crossforge2-runtime-forge-1.21.11-*.jar` と `mymod-1.0.0-forge-1.21.11.jar` |
| Forge 26.1 | `runtime/crossforge2-runtime-forge-26.1-*.jar` と `mymod-1.0.0-forge-26.1.jar` |
| Forge 26.1.1 | `runtime/crossforge2-runtime-forge-26.1.1-*.jar` と `mymod-1.0.0-forge-26.1.1.jar` |
| Forge 26.1.2 | `runtime/crossforge2-runtime-forge-26.1.2-*.jar` と `mymod-1.0.0-forge-26.1.2.jar` |
| Forge 26.2 | `runtime/crossforge2-runtime-forge-26.2-*.jar` と `mymod-1.0.0-forge-26.2.jar` |
| Forge 26.3 | `runtime/crossforge2-runtime-forge-26.3-*.jar` と `mymod-1.0.0-forge-26.3.jar` |
| Forge 26.4 | `runtime/crossforge2-runtime-forge-26.4-*.jar` と `mymod-1.0.0-forge-26.4.jar` |
| Forge 26.4.1 | `runtime/crossforge2-runtime-forge-26.4.1-*.jar` と `mymod-1.0.0-forge-26.4.1.jar` |
| NeoForge 1.20.1 | `runtime/crossforge2-runtime-neoforge-1.20.1-*.jar` と `mymod-1.0.0-neoforge-1.20.1.jar` |
| NeoForge 1.20.2 | `runtime/crossforge2-runtime-neoforge-1.20.2-*.jar` と `mymod-1.0.0-neoforge-1.20.2.jar` |
| NeoForge 1.20.3（beta） | `runtime/crossforge2-runtime-neoforge-1.20.3-*.jar` と `mymod-1.0.0-neoforge-1.20.3.jar` |
| NeoForge 1.20.4 | `runtime/crossforge2-runtime-neoforge-1.20.4-*.jar` と `mymod-1.0.0-neoforge-1.20.4.jar` |
| NeoForge 1.20.5（beta） | `runtime/crossforge2-runtime-neoforge-1.20.5-*.jar` と `mymod-1.0.0-neoforge-1.20.5.jar` |
| NeoForge 1.20.6 | `runtime/crossforge2-runtime-neoforge-1.20.6-*.jar` と `mymod-1.0.0-neoforge-1.20.6.jar` |
| NeoForge 1.21 | `runtime/crossforge2-runtime-neoforge-1.21-*.jar` と `mymod-1.0.0-neoforge-1.21.jar` |
| NeoForge 1.21.1 | `runtime/crossforge2-runtime-neoforge-1.21.1-*.jar` と `mymod-1.0.0-neoforge-1.21.1.jar` |
| NeoForge 1.21.2（beta） | `runtime/crossforge2-runtime-neoforge-1.21.2-*.jar` と `mymod-1.0.0-neoforge-1.21.2.jar` |
| NeoForge 1.21.3 | `runtime/crossforge2-runtime-neoforge-1.21.3-*.jar` と `mymod-1.0.0-neoforge-1.21.3.jar` |
| NeoForge 1.21.4 | `runtime/crossforge2-runtime-neoforge-1.21.4-*.jar` と `mymod-1.0.0-neoforge-1.21.4.jar` |
| NeoForge 1.21.5 | `runtime/crossforge2-runtime-neoforge-1.21.5-*.jar` と `mymod-1.0.0-neoforge-1.21.5.jar` |
| NeoForge 1.21.6（beta） | `runtime/crossforge2-runtime-neoforge-1.21.6-*.jar` と `mymod-1.0.0-neoforge-1.21.6.jar` |
| NeoForge 1.21.7（beta） | `runtime/crossforge2-runtime-neoforge-1.21.7-*.jar` と `mymod-1.0.0-neoforge-1.21.7.jar` |
| NeoForge 1.21.8 | `runtime/crossforge2-runtime-neoforge-1.21.8-*.jar` と `mymod-1.0.0-neoforge-1.21.8.jar` |
| NeoForge 1.21.9（beta） | `runtime/crossforge2-runtime-neoforge-1.21.9-*.jar` と `mymod-1.0.0-neoforge-1.21.9.jar` |
| NeoForge 1.21.10 | `runtime/crossforge2-runtime-neoforge-1.21.10-*.jar` と `mymod-1.0.0-neoforge-1.21.10.jar` |
| NeoForge 1.21.11 | `runtime/crossforge2-runtime-neoforge-1.21.11-*.jar` と `mymod-1.0.0-neoforge-1.21.11.jar` |
| NeoForge 26.1（beta） | `runtime/crossforge2-runtime-neoforge-26.1-*.jar` と `mymod-1.0.0-neoforge-26.1.jar` |
| NeoForge 26.1.1（beta） | `runtime/crossforge2-runtime-neoforge-26.1.1-*.jar` と `mymod-1.0.0-neoforge-26.1.1.jar` |
| NeoForge 26.1.2 | `runtime/crossforge2-runtime-neoforge-26.1.2-*.jar` と `mymod-1.0.0-neoforge-26.1.2.jar` |
| NeoForge 26.2 | `runtime/crossforge2-runtime-neoforge-26.2-*.jar` と `mymod-1.0.0-neoforge-26.2.jar` |
| NeoForge 26.3 | `runtime/crossforge2-runtime-neoforge-26.3-*.jar` と `mymod-1.0.0-neoforge-26.3.jar` |
| NeoForge 26.4（beta） | `runtime/crossforge2-runtime-neoforge-26.4-*.jar` と `mymod-1.0.0-neoforge-26.4.jar` |
| NeoForge 26.4.1（beta） | `runtime/crossforge2-runtime-neoforge-26.4.1-*.jar` と `mymod-1.0.0-neoforge-26.4.1.jar` |

API 1（CrossForge 1.x）で作った MOD も一緒に使うときは、その前提MOD（`crossforge-runtime-*.jar`）も入れます。2 つの前提MODは並べて入れられます。

Forge 1.21（51.0.33）と 1.21.9（59.0.5）の専用サーバーは、起動中に設定ファイルが 1 度でも変わると、止めてもプロセスが残ることがあります。Forge の不具合で、CrossForge の有無には関係ありません。ワールドの保存は済んでいるので、`All dimensions are saved` が出たあとなら、プロセスを終わらせて構いません。

NeoForge 1.21（21.0.167）と 1.21.2（21.2.1-beta）では、ダメージを受けた直後の無敵の時間に、前より大きいダメージを受けると、差ではなく全部が減ります。NeoForge の不具合で、剣やほかの MOD の攻撃でも同じです。1.21.1 と 1.21.3 からは直っています。

Minecraft 1.16.1 から 1.18.2 の専用サーバーは、まれに起動の途中で止まり、`Done` が出ないままになります（ログの最後は、1.18.1 までは `Reloading ResourceManager`、1.18.2 ではコマンドの `Ambiguity` の警告）。Minecraft の不具合で、CrossForge の有無には関係ありません。止めて、もう一度起動してください。

## IDE で開く

```text
<配布物>/bin/crossforge ide
```

`mymod` フォルダを IntelliJ IDEA で開くと、共通コードと各ターゲットをまとめて読み込みます。`crossforge.toml` や `src/common/resources/` を変えたら、`crossforge sync` を実行してから Gradle を再読み込みします。

IDE での読み込みは、まだ十分に確かめていません。うまくいかない場合は [trial.md](trial.md) の方法で教えてください。
