# 40. ほかの MOD を前提にする宣言

> **実装の状況**
>
> - 前提の宣言を、`tooling/` と `runtime/` の検査の道具に作った（2026-12-27）。生成物は 71 ターゲット分を、golden と比べている。
> - 前提のある MOD を 1 つ、`forge-1.15` のほかの 70 ターゲットで `tck` と `tckNetwork` に通した。その MOD は、いまはこのリポジトリに無い。
> - 前提の MOD を入れない専用サーバーは、`forge-1.12.2`、`neoforge-1.21.1`、`neoforge-26.2` で試し、どれも起動のはじめで止まった。

CrossForge の MOD が、別の CrossForge の MOD のクラスを直接呼べるようにする。例では、使う側を `addon`、使われる側を `base` と呼ぶ。

## 前提の宣言

### 書き方

使う側と、使われる側の `crossforge.toml`。

```toml
# addon/crossforge.toml
[dependencies.base]
project = "../base"
version = "[0.1.0,0.2.0)"

# base/crossforge.toml
[mod]
exports = ["com.example.base.api"]
```

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| 相手の指定 | 相手の `crossforge.toml` のあるフォルダ。相対パスだけ | 共通コードは 1 回だけ、下げる前のクラスでコンパイルする。配る JAR には、ターゲットに合わせて下げたクラスしか入らないことがある |
| 見せるもの | 相手が `mod.exports` に書いたパッケージだけ。中のパッケージは含まない | 何を約束するかは、使われる側が決める。ほかのクラスを使うと、コンパイルが失敗する |
| `exports` が無い相手 | 使える。クラスは 1 つも見えない | 登録したアイテムを、ID で使うだけのこともある |
| 版の範囲 | 使う側が Maven の書き方で書く。必須 | 3 つのローダーが、同じ形を同じ意味に読む。どこまで動くかは、使う側にしか分からない |
| 相手のビルド | 先に済ませておく。CLI は自動でビルドしない | 失敗した場所と、かかった時間が分かりにくくなる |
| 相手の前提 | 読まない。直接使うものは、自分でも書く | 起動するときは、ローダーが相手の前提も調べる |
| 任意の前提 | 作らない | 使う MOD が無い |

### 生成するもの

| 生成物 | 足すもの |
| --- | --- |
| 共通コードのビルド | 相手の `.crossforge/common/build/classes/java/main` のうち、`exports` の分をコンパイルに使う。下げるときは、相手の下げた組（`classes/java8` など）を、参照の検査に使う |
| 1.12.2 の `@Mod` | `dependencies` に `;required-after:base@[0.1.0,0.2.0)` |
| `mods.toml`、`neoforge.mods.toml` | `[[dependencies.addon]]`。必須で、`ordering = "AFTER"`、両側。必須の書き方は、CrossForge への依存と同じく、版で `mandatory` と `type` に分かれる |
| ターゲットのビルド | `runClient` などで動かすときの、相手の JAR |
| レシピ | 名前空間が相手の ID なら、対応表を引かずに、そのまま書く |

相手の JAR は、名前を変換するターゲットでも、そのまま開発環境で使える。Minecraft の名前を含まないため。`forge-1.17.1` と `neoforge-26.2` の `runServer` で確かめた。`runClient` と、ほかのターゲットは試していない。

相手のクラスは、自分の JAR には入れない。同じパッケージが 2 つの JAR にあると、Forge と NeoForge のモジュールの仕組みでは起動しないはず（推測。試していない）。

### 誤り

| 誤り | 診断 | いつ |
| --- | --- | --- |
| 書き方の間違い、自分自身、ローダーなどの ID | CF1002 | 読み込むとき |
| 相手の `crossforge.toml` が無いか読めない、ID が違う、版が範囲の外 | CF1008 | 読み込むとき |
| 相手の JAR が、そのターゲットの分だけ無い | CF1008。相手をビルドするコマンドも出す | `build` を始めるとき |
| `exports` に無いクラスを使った | CF1501（ほかのコンパイルの誤りと同じ） | `build` |
| 遊ぶ人が、相手を入れていないか、版が違う | ローダーの標準の画面。専用サーバーではログ | 起動のはじめ |

版の比べ方は、JDK の `ModuleDescriptor.Version` を使う。数字と、`1.0-beta` のように `-` で続ける形では、Maven と同じ順になる。

専用サーバーで、相手を入れないときに出た文。版が違うときと、クライアントの画面は、見ていない。MOD の名前は、例の名前に替えてある。

| ターゲット | ログの文 |
| --- | --- |
| `forge-1.12.2` | `MissingModsException: Mod addon (Addon) requires [base@[0.1.0,0.2.0)]` |
| `neoforge-1.21.1`、`neoforge-26.2` | `Mod addon requires base 0.1.0 or above, and below 0.2.0` と `Currently, base is not installed` |

`forge-1.12.2` と `neoforge-1.21.1` は、止まってもプロセスの終了コードが 0 になる。起動の失敗は、ログで見分ける。

### クラスを直接呼べること

別の MOD の JAR にある record、interface、enum、例外、ラムダを受け取るメソッドを、小さい MOD 2 つで直接使った。`forge-1.12.2`（Java 8 に下げたもの）、`forge-1.17.1`（Java 16 に下げたもの）、`neoforge-1.21.1`、`neoforge-26.2` のどれでも、値が正しく、例外も無かった。どれも、2 つの MOD を同じクラスローダーが読んでいた。下げた record も、補助クラスを前提MOD が 1 組だけ持つので、そのまま使える。

だから、クラスを共有せず、データの ID と形だけを約束する案は使わない。

### 読み込みの順番

相手の `onInitialize` が、自分のより先に終わっているとは限らない。

小さい MOD 2 つで調べた。相手の `onInitialize` は 3 秒待ってから値を書き、使う側はその値を読む。

| ターゲット | 相手の値 | 順番 |
| --- | --- | --- |
| `forge-1.12.2` | 読めた | 1 つずつ、前提の順 |
| `forge-1.17.1` | 2 回のうち 1 回は読めなかった | 決まっていない |
| `neoforge-1.21.1` | 読めた | 並べて動かすが、前提が終わるのを待つ |
| `neoforge-26.2` | 読めた | 同じ |

NeoForge が待つことは、FML 11 のソースでも確かめた（`ModLoader` の `dispatchParallelTask`）。1.13.2 から後の Forge はどれも待たないと推測しているが、動かしたのは 1.17.1 だけ。

だから、相手の API が登録の結果を使うなら、呼ぶのはゲームが始まってからにする。定数は、いつでも使える。

## 検査

ふだんの `tck` は、検査用の MOD（Showyard）と、それを前提にする `testkit/crossforge2-tck/annex` を一緒に入れ、初期化のときにクラスを直接呼べたことを見る（[16 章](16-testing.md) の「ほかの MOD を前提にする MOD」）。

検査する MOD に `crossforge.toml` の `dependencies` があれば、`-Pmod=<MOD ID>` の `tck` と `tckNetwork` は、その JAR も一緒に入れる（[16 章](16-testing.md) の「`-Pmod` のしくみ」）。`-PwithoutDependencies=true` を付けて `tck` を動かすと、前提の MOD だけを抜くので、専用サーバーが止まるときのログを読める。

## 省いたもの

配布された JAR だけを相手にしてビルドすること。
