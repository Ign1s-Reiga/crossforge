# 16. テスト戦略

> **実装の状況**
>
> - 単体、ゴールデン、TCK（保存と再起動を含む）がある。CI は未整備。
> - 26.2 も GameTest ではなく dedicated server と偽プレイヤーで動かす。1.12.2 と同じ手順を使え、再起動後の確認もできるため。
> - 通信は `tckNetwork` で確かめる。dedicated server に実際のクライアントを接続させ、すべての型の往復、壊れたデータ、処理中の例外を全ターゲットで比べる。1 tick の間にゲームの通信と MOD の通信を交互に送り、両方の向きで、送った順に処理されることも調べる。ウィンドウが開くので、ふだんの `tck` とは分けてある。
> - 手元の MOD は、同じしくみに `-Pmod=<MOD ID>` を付けて検査する（下の「`-Pmod` のしくみ」）。
> - 一部のターゲットだけが提供する機能（`crossforge-modern`）の結果は別のファイルに書き、提供するビルドだけが比べる。
> - 期待値は `testkit/crossforge2-tck/expected` の JSON。全ターゲットをこれと 1 文字ずつ比べる。液体、`keptOnItem()`、ボタン、見本の枠の分は `fluids.json`、`fluids-after-restart.json`、`network-fluids.json` に分けてある。まだ使えないターゲットでは手順を飛ばし、期待値は `expected/<ターゲット>/` の空のファイルになる。
> - API 1 との混在と、API 1 で保存したデータの引き継ぎは `tckCompat` で確かめる（[24 章](24-api-2.md)）。同じワールドでサーバーを 2 回起動する。1 回目は API 1 と API 2 の前提MODを並べ、検査用の MOD `carryover` の API 1 版で、アイテムのデータとプレイヤーのデータを作る。2 回目は API 2 の前提MODと `carryover` の API 2 版だけにして、その値を読み、続けて増やす。API 1 の前提MODと CLI は、`-Papi1` に渡した API 1 の配布物（`v1.1.x` のタグで作ったもの）から使う。
> - クラフトとかまどのレシピ、タグ、明るさ、レッドストーン、鉱石の塊は `TckContent` で確かめる。鉱石は、石だけの平らなワールド（`crossforge2_tck:ores`）に、固定した種（`level-seed`）で 64 チャンクを作り、置かれた場所がすべて共通部の計算に含まれることと、計算の 8 割以上が置かれていることを見る。残りは、バニラの鉱石や土に先を越された分。
> - ブロックどうしのつながり（形、隣の知らせ、面ごとの信号、`synced`、`onPlaced`、アイテムの無いブロック、複数ブロックの構造）は `TckConnections` で確かめる。`synced` は、`tckNetwork` で、クライアントが読んだ値をサーバーに送り返して比べる。ネザーから戻る前と、手順の最後に、プレイヤーの周りのチャンクがそろうのを待つ。生成の途中のチャンクを残して止めると、1.21.1 のサーバーは `ChunkMap.processUnloads` から抜けず、終了処理が終わらない（2026-12-25 と 31 に、スレッドの様子で確認）。クライアントの手順が進まずに時間切れになったら、そのときの画面が `stuck.png` に残る。
> - MOD の単体テストは、`runtime-common` のテストにある `FakeGame` を使う（手元の `mods/` の中の MOD だけ。配布物には入れていない）。`FakeGame.start(MOD ID, MOD)` が登録まで済ませ、`put(座標, 状態)` で地形を、`place(ブロック, 座標)` でブロックエンティティを置く。読み込まれていない場所は、置いていない場所と同じく空になる。`StructurePattern.check` には `game.world` を渡す。
> - コンテンツID対応表は、全行が実際のゲームにあるかを TCK で調べる。行を足してもテストは変えなくてよい。
> - 配布物 `1.0.0-rc.1` は、公式のインストーラーで入れた Forge 14.23.5.2860 と NeoForge 26.2.0.95 のサーバーでも、同じ期待値に一致した（2026-12-17、手作業）。自動化はしていない。
> - 2 回目の起動は `-Dcrossforge.strict=true` を付け、誤用の検査が入っても動作が変わらないことを確かめる。
> - 独自の生き物は `TckMobs` と `TckClientMobs` で確かめる。結果は `mobs.json`、`mobs-after-restart.json`、`mobs-network.json` で、使えない `forge-1.15` の期待値だけは空のファイル。見た目は `mobs-*.png` を人が見る（[36 章](36-mobs.md)）。
> - 草花と飛んでいく弾は `TckPlants`、`TckProjectiles`、`TckClientProjectiles` で確かめる。結果は `plants*.json` と `projectiles*.json`。草花のすき間が透けていることと弾の絵は、`plants.png` と `projectile.png` を人が見る（[41 章](41-plants-and-projectiles.md)）。

テストは「Minecraft 無しで回せる層」を厚くし、実ゲームを起動する層は backend の適合性確認に絞る。

| 層 | 対象 | 手段 | 実行頻度 |
| --- | --- | --- | --- |
| 単体 | API の値クラス、runtime-common、生成器、検査器 | JUnit。インメモリの偽 backend | コミットごと |
| 生成物のゴールデンテスト | lang、model、recipe、メタデータの出力 | 期待ファイルとの差分 | コミットごと |
| backend 適合性(TCK) | SPI の各操作の観測可能な挙動 | 同じテストMODを各ターゲットの dedicated server で起動し、結果をファイルに出して比較 | PR ごと |
| クライアント起動 | モデルと翻訳の解決、起動時エラーの有無 | ヘッドレス表示で起動し、ログの欠損モデル警告を検査 | 夜間 |
| 共存 | 既存MODとの同時起動 | 各ターゲットで代表的な MOD 群と一緒に起動。1.12.2 は Cleanroom でも起動 | リリース前 |
| 保存互換 | ワールド保存と再読み込み | 保存→停止→再起動→値の照合 | PR ごと |

TCK の要点は3つ。

- **同じ期待値を両ターゲットに当てる。** テストは共通コードで書き、「右クリック3回で `uses` が 3、耐久が 3 減る」といった観測結果を JSON で出す。ターゲット間で JSON が一致することが合格条件である。
- **操作の注入はターゲット固有。** 26.2 は NeoForge が持つ GameTest 基盤を使える。1.12.2 には相当する基盤が無いので、テスト用ランタイム拡張が偽プレイヤーで操作を再現する。
- **`limited` は期待値の差として明記する。** Capability Matrix の `notes` と TCK の期待値差分を1対1に対応させ、記録の無い差は不合格にする。

## ほかの MOD を前提にする MOD

`tck` と `tckNetwork` と `tckSoak` は、テストMOD、検査用の MOD（Showyard）に加えて、Showyard を前提にする小さな MOD（`testkit/crossforge2-tck/annex`、MOD ID は `showyardannex`）を入れる。初期化のときに、Showyard が `exports` で見せているクラスを 1 回呼ぶ。`tck` は、呼んだ名前を `first-run.json` の `guests` で見る。書き方と決まりは [40 章](40-mod-dependencies.md)。Showyard のあとに、CLI でビルドしておく。`-Pmod` と `tckCompat` には入れない。

## 長い運転

`tckSoak` は、1 時間分の 72,000 tick を、待たずに続けて進める。検査用の MOD（Showyard）で組んだ小さな工場を動かし、結果を `soak.json` と比べる。手順は `TckSoak`。

```bash
./gradlew -p runtime -Ptarget=<ターゲット> tckSoak -Peula=true
```

- **合計が合う。** 鉱石と石炭と溶岩を 1,000 tick ごとに決まった数だけ足し、電気炉、粉砕機、混合機、蓄電の箱を動かす。足した直後の動いている途中と、作り終えたあとに、アイテム、液体、エネルギーの合計を、レシピから計算した量と比べる。
- **本当に作っている。** 1,000 tick ごとに、足した材料の分が全部できていなければ、不合格にする。止まった工場でも合計は合うので、合計だけでは分からない。
- **普通の地形の生成。** この世界だけは平らにせず、離れた 400 チャンクを作る。検査用の MOD の鉱石、鉱脈、草花があることと、ログに、連鎖した生成の警告（1.12.2）と、検査用の MOD か前提MODの名前がある警告が無いことを見る。
- **運ぶ。** アイテムは、ホッパーと、管の上で呼ぶ `ItemPort.moveTo` が運ぶ。管は自分では運ばないので、検査の命令 `carry` で毎 tick 動かす。エネルギーと液体も、命令で MOD の API を呼んで送る。

`tck` とは世界の種類が違う。どちらも世界を作り直してから始めるので、同じフォルダで続けて動かしてよい。

## `-Pmod` のしくみ

`tck`、`tckNetwork`、`tckSoak` に `-Pmod=<MOD ID>` を付けると、ランタイムの代わりに、手元の `mods/<MOD ID>` にある MOD を検査する。`mods/` はその PC だけで使うフォルダで、リポジトリには入れない。

```bash
./gradlew :crossforge-cli:run --args="build --project mods/<MOD ID>"
./gradlew -p runtime -Ptarget=<ターゲット> -Pmod=<MOD ID> tck tckNetwork -Peula=true
```

MOD の側に置くのは、`mods/<MOD ID>/<MOD ID>-tck/` の 1 つのモジュールだけ。フォルダがあれば、`settings.gradle.kts` が自動で足す。

- `build.gradle.kts`。`dependencies { implementation(project(":crossforge2-tck")) }` と書く。
- `TckSuite`（`testkit/crossforge2-tck`）を継承したクラス。1 回目の起動、再起動のあと、長い運転、クライアントの手順を書き、観測したことを `seen` に入れる。`META-INF/services/net.reiga7953.crossforge2.tck.TckSuite` に名前を書く。
- `expected/` の `first-run.json`、`after-restart.json`、`network.json`、`soak.json`。

ほかの MOD との出し入れの相手に、検査用の MOD（`testkit/crossforge2-tck/showyard`）も一緒に入れるときは、`<MOD ID>-tck/gradle.properties` に `tck.machines=true` と書く。そのときは、先に両方をビルドしておく。MOD が前提にする MOD（`crossforge.toml` の `dependencies`）も入れる。`-PwithoutDependencies=true` を付けると、それだけを抜き、ローダーが起動を止めることを確かめられる（[40 章](40-mod-dependencies.md)）。

クライアントのログに `<MOD ID>:` を含む警告かエラーがあれば、`tckNetwork` は失敗する。欠けた翻訳は警告が出ないので、アイテムの名前を `TckClient.itemName` で調べる。
