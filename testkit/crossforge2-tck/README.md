# crossforge2-tck

backend の適合性テストです（設計書 16 章）。

- 手順と期待値はこのモジュールに 1 つだけ置き、全ターゲットで共有する。Capability で説明できる差があるときだけ、`expected/<ターゲット>/` に同じ名前のファイルを置く。`tckCompat` の `forge-1.12.2` にあるのは、API 1 の `forge-1.12.2` には Data Attachment が無く（API 1 の `modern.data-attachment` が `unsupported`）、引き継ぐプレイヤーのデータが無いため。
- 操作の注入（右クリック、クラフト、保存）だけを `TckHost` としてターゲットごとに実装する。実装は各ランタイムの `src/tck` にある。
- dedicated server を 2 回起動し、観測結果を JSON に書き出して `expected/` の期待値と比べる。1 回目は挙動、2 回目は再起動後に値が残るかを見る。
- 2 回目は `-Dcrossforge.strict=true` で起動し、ラッパーの保持を検出できること（CF2203）と、検査が入っても挙動が変わらないことを見る。
- 状態を持つブロックの検査には、ほかの MOD 作者と同じく共通コードだけで書いた MOD（Showyard。[`testkit/test-mods/showyard`](../test-mods/README.md)）を使う。先に CLI でビルドしておく。手順は `TckMachines`（状態）と `TckBlockEntities`（データとインベントリ）と `TckEnergy`（エネルギー）と `TckRecipes`（機械のレシピ）にあり、出し入れはローダーの本物の口（`TckPort`、`TckEnergyPort`）を通す。何 tick もかかるので `TckSteps` で順に進める。結果は `machines.json` に分ける。この MOD の 16 × 16 の画像のうち粘土と箱のものは、`testkit/test-mods/showyard/Textures.java` の文字の絵から作る。そのフォルダで `java Textures.java` と打つ。
- ほかの MOD を前提にする MOD の検査には、`testkit/test-mods/annex`（MOD ID は `showyardannex`）を使う。初期化のときに、Showyard が `exports` で見せているクラス（`com.example.showyard.api.Guests`）を 1 回呼ぶだけの MOD で、機能は無い。Showyard のあとに CLI でビルドする。呼んだ名前は、検査の命令 `guests` で読む（`first-run.json` の `guests`）。ターゲットの一覧は Showyard と同じにする。
- 生き物、プレイヤーの操作、液体、骨粉、説明、持ち主ごとのデータの手順は `TckLiving`（サーバーだけ。`living.json` と `living-after-restart.json`）と `TckClientLiving`（クライアントが要るもの。`living-network.json`）にある。傷つけた生き物（`attacker`）は、ワールドにいない偽のプレイヤーでは見つからない版があるので、`TckClientLiving` で見る。操作の注入を作っていないターゲットは、`TckWorld.checksLiving()` と `TckClient.checksLiving()` を false のままにし、空の期待値を置く。`forge-1.12.2` の `living.json` は別に置く。流れている液体が別のブロックで、水を含むブロックが無く、ブロックの名前と状態も違うため。
- クラフトで傷む道具、スタックを作ること、独自の液体、鉱脈、空と時刻、ブロックを壊すこと、回復と効果、プレイヤーの定期の処理、光線、MOD 自身の情報、使用の結果と Data Attachment（粘土）の手順は `TckNature`（`nature.json` と `nature-after-restart.json`）と `TckClientNature`（`nature-network.json`）にある。ランタイムの実装が済んだ機能の手順だけを、Capability を見て動かす。期待値は、実装した機能の分だけを足していく。まだの機能に要る実装は、下の「TckNature に要る実装」。
- 性能がデータで決まる道具の手順は `TckGear`（`gear.json` と `gear-after-restart.json`）と `TckClientGear`（`gear-network.json`）にある。色、耐久の棒、説明の攻撃力は、写真（`gear-hand.png`、`gear-tooltip-*.png`）で見る。
- どの装備にも効く力、戦いの通知、エンチャント、チェストの戦利品の手順は `TckEquipment`（`equipment.json`、`enchantments.json`、それぞれの `-after-restart.json`、`loot.json`）と `TckClientEquipment`（`equipment-network.json`）にある。説明の見た目は、写真（`equipment-tooltip.png`、`equipment-book.png`）で見る。
- 全機能の目録（`catalogue`）と、全アイテムの受け取り口（`counter`）の手順は `TckClientCatalogue`（`network.json`）にある。目録の値は、10 行の状態（0 は使える、1 は一部だけ、2 は使えない、- は空の行）、出している文、ページの順。独自の生き物のページだけは、使えないかどうかだけを `mobs-network.json` に入れる。受け取り口では 38 個を全部受け取り、サバイバルの人に渡さないことを見る。断る文は `TckLiving` の `message.counter`。文字のはみ出しは、写真（`catalogue*.png`、`counter*.png`）で見る。
- Showyard のアイテムかブロックを足したら、`Counter.ITEMS`、`recipes/counter/<名前>.json`、`en_us.json` と `ja_jp.json` の名前と `about.showyard.<名前>`、`TckClientCatalogue.SAMPLES` を足す。Capability を足したら、下の「Capability を足したとき」に従う。
- `tck` のあとに `-PtckRemoved=true` を付けてもう一度 `tck` を動かすと、同じワールドを、検査用の MOD だけを外して 1 回開く（`removed.json`）。1.21 からのエンチャントはデータで足すので、MOD を外したワールドが開けることを見る。元のワールドは残らないので、もう一度見るときは、`tck` からやり直す。
- 長い運転は `tckSoak` で別に調べる。手順は `TckSoak`（`soak.json`）にあり、普通の地形のワールドで、検査用の MOD の鉱石と草花の生成を見てから、小さな工場を 72,000 tick 動かし、アイテムと液体とエネルギーの合計を 1,000 tick ごとに確かめる。`forge-1.12.2`、`neoforge-1.21.1`、`neoforge-26.2` で動かす。
- 通信は `tckNetwork` で別に調べる。実際のクライアントを接続させ、観測結果をサーバーに集める。手順は `TckNetwork` にある。クライアントのログに、検査用の MOD の見た目についての警告があれば失敗にする。
- `crossforge2-modern` の結果は `modern.json` に分け、提供するターゲットだけが比べる。
- コンテンツID対応表の全行が、実際のゲームにあるかを調べる。アイテムは、`Registrar.vanillaItem` からスタックを作り、ID が合うかも見る。一覧は `crossforge-content-db` からビルド時に書き出す。

実行方法は [ルートの README](../../README.md) の「ビルド」を参照してください。

## Capability を足したとき

全部の Capability を Showyard が使い、その結果を手順が見る。足し忘れは、ルートの `./gradlew build` で動く `AllFeaturesTest`（`tooling/crossforge-cli`）が、まとめて知らせる。

1. `tooling/crossforge-capability-db` の `api-2.0.toml` に行を足し、API のメンバーに `@Requires` を付ける。
2. Showyard（`testkit/test-mods/showyard/src/common`）のコードかリソースで使う。
3. 手順（`src/main/java`）で結果を見て、`expected/` に期待値を足す。使えないターゲットでは、キーを書かないか、値を `as expected` にする。
4. `features.json` の `mod` に、それを確かめる期待値のキーを `"<名前>": "<ファイル>.json <キー>"` の形で足す。
   - その機能が壊れたら値が変わるキーを、手順を読んで選ぶ。計算しただけの値や、壊れても変わらない初めの値（0 や空）は選ばない。意味が合うかまでは、テストには分からない。
   - 1 つのキーは、1 つの機能にだけ使う。
   - `tck` に書くのは、MOD のコードにもリソースにも表れない機能だけ。
   - 見た目の 5 つだけは、`client-log`（クライアントのログに警告が無い）か `screenshot <ファイル>`（人が見る写真）と書ける。名前は `AllFeaturesTest.APPEARANCE` にある。
5. `Catalogue.NAMES` と、`en_us.json` と `ja_jp.json` の `feature.showyard.<名前>`、`.try.1`、`.try.2` を足す。試し方は 1 行を英語で 50 文字、日本語で 33 文字くらいまでにする。API の画面は折り返さない。目録のページの数と最後のページの行の数が変わったら、`TckClientCatalogue` と `network.json` も直す。

見つけられないもの: 既にある Capability に足したメンバーと、既にある種類に足した JSON の形。レビューで見る。

## TckNature に要る実装

次のものは、ターゲットを足すときに要る。

ランタイムの `src/main` に要るもの（SPI）は、`damagedByCrafting` のアイテム、`FluidBackend.registerFluid`、`CrossWorld` の `dayTime`、`canSeeSky`、`isRaining`、`seed`、`breakBlock`、`LivingHost.heal` と `addEffect`、`CrossForgeRuntime.playerTick` の呼び出し、`BlockEntityCore.beams` の描画と同期。

`src/tck` に要るもの:

| メソッド | 実装 | 版による違い |
| --- | --- | --- |
| `TckPlayer.tickBody` | 実体の経過 tick を 1 増やし、`doTick` を呼ぶ | 1.12.2 と 1.16.5 は、体の tick のメソッドの名前が違う |
| `TckWorld.gameTime` | ワールドができてから過ぎた tick（`getGameTime`） | 1.12.2 は `getTotalWorldTime` |
| `TckPlayer.effects` | `getActiveEffects` を読む | 1.12.2 は `getActivePotionEffects`。1.20.5 からは効果が `Holder`。強さは保存する値に 1 を足す |
| `TckClient.beams` | そのブロックエンティティの `BlockEntityCore.beams()` の数 | 無し。描画が呼ばれているかは、`beams-*.png` で見る |
| `TckWorld.command` | `time set`、`weather`、`summon` を足す | 1.12.2 の書き直しに `weather rain` と `NoAI` の牛が通るかを確かめる。26.x は時刻の持ち方が変わったので、`time set 18000` の直後に 18,000 が返るかを確かめる |

鉱石のワールド（`dimension/ores.json`）は、高さ 127 まで石にしておく。鉱脈は 70 より上に作るので、石が足りないと 1 つも置かれない。

写真で見るもの: `beams-two.png`（赤と青の 2 本が扇の形。夜でも明るい）、`beams-sixteen.png`、`beams-up.png`（ブロックは画面の下に外れ、光線だけが見える）、`beams-gone.png`（何も残らない）、`brine-tank.png`（タンクが緑で、説明が `Brine`）。
