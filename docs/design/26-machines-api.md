# 26. 機械を作るための API

> **実装の状況**
>
> - 第 1a 段の公開 API、SPI（版 5）、共通部を実装し、偽の backend の単体テストで確かめた（2026-12-24）。
> - 下の「適合性テストに合格」は、71 ターゲットをそろえたあとの、ランタイムの `tck` と `tckNetwork` の結果（2026-12-26。[25 章](25-all-versions.md) の「検査の結果」）。項目の終わりの日付は、作った日。各節の表の「確認」の欄は、作ったときに何で確かめたかの記録で、そのあとに動かしたターゲットは書き足していない。
> - ブロックの状態と向き（1 節の `property`、`facing`、`blockState`、`setBlockState`）は、71 ターゲットすべての backend までできていて、適合性テストに合格している。`shape` と `vanillaBlock` は、下の「ブロックどうしのつながり」のとおり。
> - ブロックエンティティ、インベントリ、出し入れ（2 節と 3 節の 1a の分）も、71 ターゲットすべての backend までできていて、適合性テストに合格している。
> - 画面（5 節の枠、`arrow`、`energyBar`、値の同期）も、71 ターゲットすべての backend までできていて、適合性テストに合格している。
> - 第 2 段のうち、`replaceBlock` は、71 ターゲットすべての backend でできている（2026-12-24）。形を決めた点は「壊したときと、置き換え」に書いた。
> - 1b の段のうち、エネルギー（4 節の `EnergyDef`、`EnergyPort`、`EnergyStorage`）は、71 ターゲットすべての backend までできていて、適合性テストに合格している（2026-12-25）。
> - 第 2 段のうち、水と溶岩のタンク、バケツの出し入れ、`keptOnItem()`、液体のレシピ、画面の `tank`、`text`、`choice`、`button`、`sample`、`tooltip` は、71 ターゲットすべての backend でできていて、適合性テストに合格している（2026-12-25）。forge-1.13.2、1.14.2、1.14.3 は `transfer.fluid` が `limited` で、液体をやり取りできるのは CrossForge で作った MOD どうしだけ。
> - `ItemPort.contents()` と `extractable()`（3 節）、画面の `stock`（5 節）を足した（2026-12-27）。どちらも共通部だけで作り、SPI と backend は変えていない。71 ターゲットで動く。
> - 案から変えた点は次のとおり。残りは「液体」「壊したときと、置き換え」「画面」「JSON の形」に書いた。
>   - 液体の口は、`AmountPort` に種類を足さず、`TankPort` に分けた。
>   - `keptOnItem()` を付けたアイテムどうしも、中身がまったく同じなら重なる。
>   - 説明（tooltip）は、部品ごとの引数ではなく、範囲と翻訳キーを渡す 1 つのメソッドにした。SPI の `ScreenLayout.tooltip` は、文字列ではなく `ScreenText`（翻訳キーと、数を入れた文字）を返す。`energyBar` の説明も同じ形にした。
>   - SPI の `ScreenPainter` は `fill`、`text`、`item` の 3 つだけ。`texture`、`fluid`、`tooltip` は足していない。液体は色で塗り、説明は `ScreenLayout.tooltip` が返すため。
>   - `ScreenLayout.click` と `ScreenBackend.session` を足した。前者はクライアントで左クリックがボタンに当たったかを答え、後者はサーバーで、届いた番号の画面を開いているかを調べる。
>   - `FluidBackend` は、独自の液体を足すときに作った。隣の口は `BlockEntityHost.fluidPort`、手のバケツの入れ替えは `BlockEntityHost.exchange`。どちらも既定のメソッドなので、SPI の版は上げていない。
> - 実装で 4 節のエネルギーの形を決めた点と変えた点は次のとおり。
>   - エネルギーを蓄える所は、1 つのブロックエンティティに 1 つだけ。プラットフォームの口は面ごとに 1 つなので、2 つ以上あると、どれを見せるかを別に決めなければならないため。保存の形は、増やせるように名前を付けたままにした。
>   - `keptOnItem()` を付けなければ、壊すと蓄えた分が消える。
>   - `maxInsert`、`maxExtract`、`connect` に縛られるのは、外からの操作だけ。MOD 自身の `add`、`consume`、`moveTo` は、容量だけを守る（アイテムの `ItemStorage` と同じ）。
>   - `moveTo` の相手が入れるのを断った分は、元に戻す。元がほかの MOD の口で、戻すのも断られたら、その分は消える。アイテムと違って足元に落とせないため。増えることは無い。
>   - `AmountPort` は液体の `kind` を持たない。代わりに `canInsert` と `canExtract` を足した。1.21.8 までの `IEnergyStorage` が、量とは別に、出し入れできる口かを聞くため。
>   - 隣の口の `BlockEntityHost.energyPort` は、空を返す既定のメソッドにした。いまの backend を変えずに済み、SPI の版も上げていない。
>   - `snapshot` と `restore` は、アイテムとエネルギーをまとめて写す。記録がブロックエンティティごとに 1 つという決まりは変わらない。
> - 1b の段の機械のレシピ（6 節）も、公開 API、SPI、共通部、生成器を作った（2026-12-24）。「小さな電気炉」は、画面も含めて、71 ターゲットすべてで動き、適合性テストに合格している（2026-12-25）。
> - 6 節の形から決めた点と変えた点は次のとおり。
>   - `MachineIo` は書き換えられない。`output` でない枠はすべて素材の枠になるので、燃料の枠は別の `SlotsDef` に分ける。
>   - 素材 1 つは、枠 1 つから取る。2 つの枠に 1 個ずつあっても、2 個の素材には合わない。素材の取り方を単純にし、`finish()` が途中で失敗しないようにするため。
>   - 素材は個数だけを減らし、バケツなどの容器は返さない。充填機のような容器の出し入れは、レシピではなく `FluidStorage.emptyContainer` と `fillContainer` でする。
>   - かまどのレシピは、素材の枠を順に調べ、当てはまる最初の枠を使う。
>   - エネルギーと機械のレシピは、forge-1.12.2 でも動き、適合性テストに合格している（2026-12-25）。違いは、ワールドのデータパックで変えられないことだけ（`recipe.machine.datapack` が `unsupported`）。期待値は 1 組のままで、データパックの手順は、使えないターゲットでは行わない。
>   - `recipe.machine` は、1.12.2 でも `emulated` にした。案の `adapted` は読む場所の違いを指していたが、ほかの仕組みに写すのではなく、同じ共通部がすべてを行うため。
>   - レシピを通さずに、MOD が新しいスタックを作る API は足していない。電気炉では要らない。水をくむ機械や石を作る機械は、液体のレシピで書ける。`tck` の `mixer` で確かめた。
> - 第 2 段のうち、`light`、`redstonePower`、`tags`、不定形とかまどのレシピ、鉱石の塊は、71 ターゲットすべてで動き、適合性テストに合格している（2026-12-25）。forge-1.16.5 には、初めの読み込みの前にデータパックを足すイベントが無いので、`tags` があるときは、ワールドを開く前にデータパックを読み直す。
> - 燃料は、`Recipes.burnTime` だけで足りる。枠を燃料に限るために、ID で調べる `burnTime(Id)` を足した（2026-12-25）。MOD のアイテムを燃料にすることは、使う MOD が無いので作っていない。
> - 1 節と 7 節の形から決めた点と変えた点は次のとおり。
>   - `ChunkWriter` に `minY` と `maxY` は無い。JSON の高さが 0 から 127 に限られ、どの版のオーバーワールドにも収まるため。
>   - 塊の位置は、周りの 3x3 のチャンクで生まれる塊をすべて計算し直して決める。塊は中心から縦と横に 7 ブロックまでしか伸びないので、これで足りる。乱数も自分で持つ。ゲームや Java の乱数を使うと、版によって位置が変わるため。
>   - この計算と、鉱石の名前と値は、これから作るチャンクの見た目を決める。変えると、既にあるチャンクとの境目で塊が切れる。
>   - 生成物は、どのターゲットでも `META-INF/crossforge/<MOD ID>/ores.properties`（`名前=ブロック 大きさ 回数 下限 上限`）。地物は、前提MODがすべての MOD の分で 1 つだけ登録する。
>   - 1.12.2 のかまどは、`META-INF/crossforge/<MOD ID>/smelting.properties`（`名前=素材 作るアイテム 経験値`）を読んで登録する。
>   - かまどのレシピに、焼く時間と作る個数は書けない。1.12.2 は時間を変えられず、1.20.4 までは個数を書けないため。
>   - `tags` の名前は `cf:ingots/tin` の形だけ。登録のときに、前提MODに入れた対応表（`crossforge2/groups/<ターゲット>.properties`）でそのターゲットの名前に直す。
>   - どの MOD も付けていない総称の警告は、CF1202 ではなく CF1305 にした。素材の総称の警告に、同じ番号が既にあるため。
>   - `redstonePower` は、6 つの隣から届く強さの最大。隣か、その向こうのチャンクが読み込まれていなければ、その面は 0 とする。
>   - 明るさの範囲の誤りは、登録のときに CF2106 で止める。
> - 第 3 段のうち、7 節の `placeFluid`、`removeFluid`、`grow`、`WorldData` と、`ItemDef.tooltip` を作った（2026-12-25）。71 ターゲットすべての適合性テストに合格している。生き物とプレイヤーは [28 章](28-entities-and-rendering.md)。
> - `grow` と `ItemDef.tooltip` は、「未決定のもの」の推奨案で入れた**仮の決定**。形を変えるなら、2.0.0 を出す前に決める。
> - 7 節の形から決めた点と変えた点は次のとおり。
>   - `placeFluid` は、置き換えてよいかと、水を含められるかの判断を、バニラのバケツの処理に任せる。バケツは、もう源がある場所と、水が蒸発する次元でも「置けた」と答えるので、この 2 つは先に調べて false にする。1.12.2 には、水を含むブロックが無い。置いた直後のブロックは `minecraft:flowing_water` か `minecraft:flowing_lava` で、流れが落ち着くと `minecraft:water` か `minecraft:lava` になる。どちらのブロックでも、源なら同じに扱う。
>   - `grow` は、周り 15 ブロックのチャンクがすべて読み込まれているときだけ動く。木と花が隣のチャンクにはみ出すため。ローダーの骨粉のイベントは出さない。骨粉を使ったことを知りたいほかの MOD には、伝わらない。
>   - `tooltip` は、`args` が null を返したら、その行を出さない。値のあるときだけ出す行（持ち主の名前など）に要る。同じ翻訳キーを 2 回書くと例外にする。
>   - `WorldData` を違うスレッドかクライアント側で使ったときの番号は、CF2205。
>   - `WorldData` の SPI は、保存の読み書き（`WorldDataCore` の `load` と `save`）と、サーバーのスレッドにいるときだけそれを返す `WorldDataBackend.find` の 2 つの型にした。
> - 第 3 段のうち、ブロックどうしのつながり（1 節の `shape`、`withoutItem`、`vanillaBlock`、面を選ぶ `redstonePower`、2 節の `redstoneOutput`、`onPlaced`、`synced`、8 節の構造）を作った。71 ターゲットすべてで動き、適合性テストに合格している（2026-12-25）。
> - 第 4 段のうち、独自の液体の登録（4 節の `Fluids`）は、71 ターゲットすべての backend まで作り、適合性テストに合格している。forge-1.13.2、1.14.2、1.14.3 は `registry.fluid` が `limited` で、作った液体は CrossForge で作った MOD どうしでだけ使える。
> - 第 4 段のうち、鉱脈（7 節の `crossforge:vein`）は、鉱石の塊と同じ口を使うので、backend に足すものは無かった。71 ターゲットすべての適合性テストに合格している（2026-12-26）。
> - 第 4 段のうち、ワールドの情報（7 節の `dayTime`、`canSeeSky`、`seed`、`isRaining`、`breakBlock`）は、71 ターゲットすべての適合性テストに合格している（2026-12-26）。
> - 第 4 段のうち、クラフトで傷む道具（7 節の `damagedByCrafting`）は、71 ターゲットすべてで動く。Forge 1.20.6 以降では、前提MODがバニラの修理のレシピ（`minecraft:repair_item`）を同じ名前で差し替える。データパックで同じレシピを書き換えたワールドでは、修理で道具が増える。
> - MOD がアイテムのスタックを作る API（3 節の「スタックを作る」）を足した（2026-12-27）。適合性テストを通したのは、forge-1.12.2、1.16.5、1.19.2、26.4.1、neoforge-1.21.1、26.2。ほかのターゲットではまだ動かしていない。
> - つながりの形から決めた点と変えた点は次のとおり。
>   - レッドストーンの出力は `BlockDef.redstoneOutput(状態 -> 強さ)` ではなく、`BlockEntityDef.redstoneOutput(SideLevel)` にした。面で分けられないと、信号を入れる面にも信号が出て、自分の信号で自分が点いたままになる。強さを状態に入れると、強さ 16 通りと接続 64 通りだけで、状態の上限の 1,024 通りを使い切る。
>   - `SideLevel` に渡る窓口で使えるのは、`PortRule` と同じく、状態、データ、位置を読むことだけ。共通部が 6 面の強さを覚え、状態か、処理の中で読んだデータが変わったときだけ計算し直す。変わった面があれば、隣に 1 回知らせる。周りの信号を読めないようにしたのは、自分の出した信号をたどって止まらなくなるのを防ぐため。
>   - 出すのは、隣への弱い信号だけ。ブロックを通して伝わる強い信号は出さない。
>   - 6 面の接続には、専用の API を足していない。`onLoad` と `onNeighborChanged` で 6 面をまとめて求め、`setBlockState` で 1 回だけ変える。自分の状態を変えても、自分の `onNeighborChanged` は呼ばれない。隣には 1 回届く。
>   - 1 本の変化で計算し直すのは、その隣だけ。400 本を並べた単体テストで、1 本を壊すと、4 回で止まる（両隣と、その隣）。
>   - `synced` の値は、変わるたびにゲームに「このブロックが変わった」と伝えるだけにした。同じ tick の変化を 1 回にまとめるのは、どの版でもゲームが行う。tick を持たないブロックでも送れる。
>   - 届いた値は、共通部が `validIf` まで調べる。読めない値は既定値にし、CF2301 の警告を出す。`synced` でない値と、宣言に無い名前は、届いても捨てる。
>   - `CrossBlock.matches(CrossBlockState)` を足した。1.12.2 の石レンガのように、種類を状態の項目で分けるブロックは、その項目まで比べる。`BlockMatch.block` もこれを使う。
>   - 対応表に無い名前の `vanillaBlock` は CF2107、形の誤りは CF2106 で起動を止める。
>   - `StructurePattern.create()` は `Builder` を返し、`controller` で完成する。途中の形を `check` に渡せないようにするため。`repeat` は 1 つの形に 1 回だけ。
>   - `any()` の場所は、読み込まれていなくても合い、`positions` に入らない。高さの上限より上と下限より下は、読めないので `UNKNOWN` になる。
> - 実装で 1a の形を変えた点は次のとおり。下のコード例は案のまま残してある。
>   - `SlotsDef` と `DataField` は書き換えられない。`output` などの設定は新しい定義を返すので、定数は設定を終えたものを入れる。
>   - `PortRule` に渡る窓口で使えるのは、状態、データ、位置を読むことだけ。結果は初めに調べられたときに計算し、状態かデータが変わったら計算し直す。
>   - `BlockEntityBackend.find` を足した。`CrossBlockEntityType.at` に要る。
>   - `BlockEntityFactory.ticks()` を足した。false でも、置くか読み込んだあとの最初の tick で `serverTick` を 1 回は呼ぶ。`onLoad` と、入りきらないアイテムを落とすために要る。
>   - `BlockEntityHost` に `drop` と `give`、`BlockEntityCore` に `stateChanged` を足した。
>   - `SaveReader.names` と `SaveWriter.copy` を足した。定義に無い枠を見つけることと、知らない版をそのまま保存し直すことに要る。
>   - `ScreenBackend` に `world` と `isSpectator`、`ScreenSession` に `write` を足した。`write` は、`output` の枠から一部だけを取ったあとの書き戻しに使う。
>   - `snapshot` と `restore` は、口ではなく `BlockEntityCore` に置いた。理由は「出し入れの仕組み」に書いた。
>   - 画面の背景、枠、矢印、棒は `fill` だけで描く。`texture` は、画像の要る部品と一緒に足す。
>   - `energyBar` の棒は、縁の内側が 16 × 60 で、下から塗る。x と y は、枠と同じく縁の内側の左上を指す。満ちるまでは、上の 1 ドットを残す。
>   - 棒にマウスを重ねると、`2,500 / 10,000 FE` のように、蓄えた量と蓄えられる量を出す。3 桁ごとにコンマで区切り、K や M には縮めない。縮めると、少しずつ減っているのが見えないため。どの言語でも同じ表記にする。
>   - 棒のために送るのは、蓄えた量だけ。蓄えられる量は `EnergyDef` で決まり、クライアントも同じ定義を持つ。
>   - 説明は、`ScreenPainter.tooltip` ではなく `ScreenLayout.tooltip` が文字列で返し、backend がすべてを描いたあとに出す。`paint` は枠のアイテムより先に呼ばれるので、そこで出すとアイテムの下に隠れる。翻訳キーを受け取る形は、`text` と一緒に決める。
>   - `ScreenSession.serverTick` は、送る相手のプレイヤーと画面の番号を受け取る。窓口を保持しないため。`closed` は、`replaceBlock` が開いている人を数えるために足した。backend は、どの閉じ方でも必ず呼ぶ。呼ばないと、一度開いたブロックは替えられなくなる。
>   - `ScreenBackend.values` と `ScreenLayout.values` を足した。届いた値は、クライアントの開いている画面が持つ。番号が合うかは、`values` が空を返すことで分かる。
>   - 入りきらずに次の tick に落とすアイテムは、その前に保存されると `items` の `-overflow` に書く。
> - 下の公開 API と SPI の型は、いまの `api/` に足した形で JDK 25 の `javac --release 17` に通した。電気炉の例も、同じ型に対してコンパイルが通る。中身は空なので、動作は確かめていない。
> - 各版の API は、手元にある 1.12.2（Forge 14.23.5.2847）、1.19.2（Forge 43.5.2）、1.19.4（Forge 45.4.5）、1.21.1（NeoForge 21.1.268）、26.2（NeoForge 26.2.0.95）のソースかクラスファイルで確かめた。ほかの版は、公式の文書で確かめたものだけ出典を書き、それ以外は「未確認」と書く。「クラスで確認」は、全 71 ターゲットの Forge と NeoForge の配布 JAR で、そのクラスがあるかを調べたもの（2026-12-24）。動作までは確かめていない。

工業系の MOD に要る機能を、6 つの新しいモジュールと、既存のモジュールへの追加で用意する。在庫の計算、レシピ、画面の部品、同期、鉱石の配置、複数ブロックの判定はすべて共通部に置く。backend には、プラットフォームとの受け渡しだけを書く。71 のターゲットで同じ結果にするには、版ごとに書くコードを減らすのがいちばん確実なため。

## 決めたこと

| 論点 | 決定 | 理由 |
| --- | --- | --- |
| 長く生きるものの持ち主 | ブロックエンティティの実体はランタイムが持つ。MOD が持つのは、`static final` に置ける定義（キー）だけ | ラッパーを保持しない決まりを、例外なしで守れる。チャンクを外したあとに、古い参照が残らない |
| 在庫、エネルギー、タンクの中身 | 共通部が持つ。backend は、それをプラットフォームの型に見せる窓口だけを書く | 増殖や消失の不具合を、1 か所の単体テストで防げる |
| 外からの出し入れ | 共通部は「試しに入れる」と「写しを取って元に戻す」の両方に応じる | 1.21.8 までは前者、1.21.9 からは後者（トランザクション）が要る |
| 画面 | MOD は部品を並べるだけ。描画は、共通部が四角と文字の 2 つの命令に直して backend に渡す | 描画の API は版ごとに違うが、この 2 つならどの版にもある |
| 画面の値の同期 | 自前の通信（`MessageTable`）で送る | バニラの仕組みは 16 ビットずつしか送れず、液体の種類も送れない |
| 機械のレシピ | バニラのレシピの型を使わず、共通部が JSON を読む | バニラの型は、1.19.2、1.19.4、1.21.1、26.2 のすべてで形が違う |
| 鉱石の生成 | 配置の計算を共通部で行い、backend はチャンクへの書き込みだけを渡す | 版ごとの JSON を作らずに済み、混ざった鉱脈も同じ仕組みで作れる |
| 毎 tick の全体のイベント | 入れない | 導管の網は、網の代表か、入口になるブロックエンティティの tick で動かせる |

## モジュールの一覧

| モジュール | 入口 | 内容 | 上に置くもの |
| --- | --- | --- | --- |
| `registry`（既存に追加） | `Registrar` | 状態、向き、明るさ、形、タグ | `events` |
| `block-entity` | `BlockEntities` | データ、tick、インベントリ、エネルギー、タンク、隣との接続 | `registry` |
| `screens` | `Screens` | 設定画面 | `block-entity` |
| `recipes` | `Recipes` | 独自のレシピの種類、バニラのかまど、燃料 | `block-entity` |
| `fluids` | `Fluids` | 独自の液体の登録 | `core` |
| `structures` | なし（型だけ） | 複数ブロックの判定 | `registry` |
| `world-data` | `WorldData` | 持ち主ごとと、チャンクごと（[42 章](42-values-and-chunk-data.md)）の永続データ | `item-data` |
| `values` | `Values` | アイテムと生き物に数を割り当てた表（[42 章](42-values-and-chunk-data.md)） | `core` |
| `entities` | `Entities` | 生き物、落ちたアイテム（[28 章](28-entities-and-rendering.md)） | `block-entity` |
| `mobs` | `Mobs` | 独自の生き物（[36 章](36-mobs.md)） | `entities` |
| `gear` | `Gear` | 性能がデータで決まる道具と武器（[38 章](38-gear.md)） | `entities` |
| `projectiles` | `Projectiles` | まっすぐ飛ぶ弾（[41 章](41-plants-and-projectiles.md)） | `block-entity` |

- パッケージは `net.reiga7953.crossforge2.api` の下の `blockentity`、`screen`、`recipe`、`fluid`、`structure`、`worlddata`。
- 依存は一方向のままにする。`core` に足すのは、ブロックの状態と座標の語彙だけで、上のモジュールの名前は出さない。
- 状態を `registry` に足すのは、すべてのターゲットで `native` か `adapted` にできるため（[17 章](17-compatibility-policy.md) の条件）。
- 既存の MOD は書き換えなくてよい。どれもメソッドの追加で、`BlockDef` などの意味は変えない。
- MOD が実装してよいインターフェースに、`BlockEntityHandler`、`PortRule`、`ButtonHandler`、`SampleHandler`、`StockHandler`、`PlacedHandler`（案）を足す。どれも関数 1 つで、ラムダ式で書く。
- 共通コードの Java を 8 に下げる場合も、メソッドの形は変わらない。この章で公開 API に足す record は `StructureResult` だけなので、同じ名前のメソッドを持つ final なクラスにすればよい。

## 1. 状態を持つブロック

### 公開 API

```java
// core（net.reiga7953.crossforge2.api.world）
public enum Direction {
    DOWN, UP, NORTH, SOUTH, WEST, EAST;
    public Direction opposite();
    public Direction clockwise();          // 上から見て時計回り。上と下はそのまま
    public boolean isHorizontal();
}

public final class BlockProperty<T> {      // 定数に置いてよい
    public static BlockProperty<Boolean> bool(String name);
    public static BlockProperty<Integer> integer(String name, int min, int max);
    public static BlockProperty<Direction> horizontal(String name);   // 4 方向
    public static BlockProperty<Direction> direction(String name);    // 6 方向
    public String name();
    public List<T> values();
}

/** ブロックと、その状態の値。ラッパーではなく値なので、保持してよい。 */
public interface CrossBlockState {
    Id block();
    <T> T get(BlockProperty<T> property);                 // 持っていなければ例外
    <T> CrossBlockState with(BlockProperty<T> property, T value);
    Optional<String> value(String property);              // ほかの MOD とバニラの状態を読む
}

public interface CrossWorld {              // 追加分
    Optional<CrossBlockState> blockState(BlockPosition pos);          // 読み込まれていなければ空
    boolean setBlockState(BlockPosition pos, CrossBlockState state);  // サーバー側だけ
    int redstonePower(BlockPosition pos, Direction side);             // side 側の隣から受けている強さ
}

// registry
public final class BlockDef {              // 追加分
    public BlockDef property(BlockProperty<?> property);
    public BlockDef facing(BlockProperty<Direction> property, Placement placement);
    public BlockDef light(ToIntFunction<CrossBlockState> level);          // 0 から 15
    public BlockDef shape(BlockShape shape);
    public BlockDef withoutItem();         // アイテムを登録せず、壊しても自分を落とさない。中身は落ちる
}
public enum Placement { TOWARD_PLAYER, CLICKED_FACE }

public final class BlockShape {            // 座標は 0 から 16
    public static BlockShape box(int x0, int y0, int z0, int x1, int y1, int z1);
    public BlockShape and(BlockProperty<Boolean> when, int x0, int y0, int z0, int x1, int y1, int z1);
}

public interface CrossBlock {              // 追加分
    CrossBlockState defaultState();
    boolean matches(CrossBlockState state);   // 種類を分ける項目まで比べる
}
public interface Registrar {               // 追加分
    /** バニラのブロック。例: vanillaBlock("cf:glowstone")。表に無い ID は起動時に止める。 */
    Handle<CrossBlock> vanillaBlock(String cfId);
}
```

- 初めの値は、真偽値が false、整数が最小値、向きが北。
- `vanillaBlock` は、複数ブロックの構造に使うバニラのブロック（石レンガ、ネザーレンガ、金ブロックなど）を調べるのに要る。1.12.2 の石レンガは、苔むしたものとひびの入ったものも登録名が同じなので、`variant` まで比べる。水と溶岩には使わない（7 節の `placeFluid`）。
- `blockState` は、読み込まれていないチャンクを読みに行かない。空の結果で「分からない」を表す。
- `BlockPosition` に `offset(Direction)` を足す。
- `vanillaBlock` のために、コンテンツID対応表に `blocks.toml` を足す。1.12.2 の列には、花崗岩のように種類を表す属性も書き、`BlockMatch.block` はその属性まで比べる。

### 1.12.2 での表し方

1.12.2 のブロックは、保存できる値がメタデータの 4 ビット（16 通り）しかない。

1. 宣言した順に、組み合わせが 16 通りに収まる間はメタデータに割り当てる。向き 4 と動作中なら 8 通りで収まる。
2. 残りは、ブロックエンティティに保存し、`getActualState` で補う。導管の 6 面の接続（64 通り）がこれに当たる。
3. 16 通りを超えるのにブロックエンティティを持たないブロックは、**どのターゲットでも**起動時に止める。1.12.2 だけで失敗する MOD を作らせないため。

2 の状態が変わると、チャンクの更新では送られない。backend がブロックエンティティの更新を送り、受け取った側で描き直す。明るさはメタデータの分しか正しく保存されないので、`light` が見る状態は先に宣言する。組み合わせの上限は、どのターゲットでも 1 つのブロックにつき 1024 通りとする。現代版は、すべての組み合わせを起動時に作るため。

1.12.2 では、MOD のブロックエンティティは**状態が変わるだけで作り直される**。`TileEntity#shouldRefresh` の既定の処理が、バニラ以外では状態の一致まで見るため（クラスファイルで確認）。backend は、ブロックが同じなら残すように上書きする。忘れると、炉が動き始めた瞬間に中身が消える。

### 見た目の中立形式

> **実装の状況**
>
> - 生成器（`BlockStates` と `Models`）は、いまの 4 ターゲット向けにできている。生成したものを実際のクライアントが警告なしに読めることを、`tckNetwork` で確かめている。
> - 初めの案から変えた点は 1 つ。`"rotate": "facing"` を、4 方向か 6 方向かを書く形にした。4 方向の状態に `"up"` の条件を書くと、ゲームがブロック全体の見た目を欠けたものにする。6 方向の状態に上下の条件が無ければ、上下を向けたときに見えなくなる。どちらの状態かは Java にしか無く、生成器には分からない。
> - 1.12.2 では、モデルの参照に `block/` を付けず、状態の無いブロックの名前を `""` ではなく `"normal"` と書く。`targets.toml` の `rules.flattened-blockstates` で切り替える。

`crossforge/blockstates/<名前>.json` に書く。上から順に、`when` に合うものをすべて重ねる。

```json
{
  "rotate": { "horizontal": "facing" },
  "models": [
    { "when": { "active": "false" }, "model": "mymod:electric_furnace" },
    { "when": { "active": "true" }, "model": "mymod:electric_furnace_on" }
  ]
}
```

- 生成器は、すべてのターゲットで `multipart` の形に変換する。`variants` の形は、1.12.2 ではすべての組み合わせを書く必要があり、Java に書いた状態の一覧を生成器が知らなければ作れない。`multipart` なら要らない。
- ファイル名はブロックの登録名。`models` の `when` は省ける。省いたモデルは、いつも出る。1 つの `when` に状態を 2 つ以上書くと、すべてに合うときだけ出る。
- `when` の値は、JSON に書かれる形のまま、引用符で囲んで書く。`"true"`、`"false"`、`"3"` のような整数、`"north"` のような向き。「または」と「以外」（ゲームの `|` と `!`）は書けない。
- `rotate` を書くと、北向きに作ったモデルを、状態の向きに回したものに展開する。`BlockProperty.horizontal` の状態は `{ "horizontal": "名前" }`、`BlockProperty.direction` の状態は `{ "direction": "名前" }`。`models` のすべてが回る。`rotate` に使う状態は `when` に書けない。回す角度は、バニラのかまど（水平）とオブザーバー（上下）と同じで、東が y 90、南が y 180、西が y 270、下が x 90、上が x 270。画像もモデルと一緒に回る（`uvlock` は付けない）。
- モデルの参照は、1.12.2 では `block/` を自動で補い、現代版では書く必要がある。1.12.2 はクラスファイルで確認した。生成器が差を埋める。
- `models/block/` の種類に、面ごとに画像を指定する `crossforge:cube` と、箱を並べる `crossforge:boxes` を足す。
- 状態を持たないブロックは、いままでどおり blockstate を書かなくてよい。
- 手に持つアイテムの見た目は、いままでどおり、ブロックと同じ名前の `models/item/` か `models/block/` で決まる。どちらも無ければ CF1306 で止める。
- `electric_furnace_on` のような部品だけのモデルにも、blockstate とアイテムのモデルができる。同じ名前のブロックが無ければ、ゲームは使わない。どのモデルがブロックなのかは生成器に分からないので、作り分けない。

2 種類のモデルは、面を次のように指定する。`textures` に書いた面はその画像、残りの面は `texture` の画像になる。6 面がそろわなければ止める。壊したときの粒子には北の面（`boxes` では最初の箱の北の面）の画像を使う。

```json
{
  "type": "crossforge:cube",
  "texture": "mymod:furnace_side",
  "textures": { "north": "mymod:furnace_front", "up": "mymod:furnace_top", "down": "mymod:furnace_top" }
}
```

```json
{
  "type": "crossforge:boxes",
  "boxes": [
    { "from": [5, 0, 5], "to": [11, 16, 11], "texture": "mymod:pole" }
  ]
}
```

- 箱の座標は 0 から 16 で、小数も書ける。どの軸も `from` を `to` より小さくする。`BlockShape` と同じ範囲。画像は、面の位置と大きさに合う部分が使われる。箱を斜めに回すことと、画像の範囲の指定はできない。
- ブロックの端に接する面は、隣のブロックに隠れたら描かない（`cullface`）。生成器が付ける。

ビルドで見つける間違いは次のとおり。

- CF1306: blockstate の知らない項目、`rotate` の書き方、無いモデル、`when` の値の形、同じ状態の値に真偽値と整数などが混ざること、アイテムの見た目が決まらない名前。
- CF1303: モデルの知らない項目、足りない面、箱の座標。
- CF1304（警告）: 画像のファイルが無い。ほかのモデルと同じ扱い。

**`when` と `rotate` に書いた状態の名前が、ブロックにあるかは調べられない。** 状態の一覧は Java にしか無く、生成器は知らないため。値の範囲（整数の最大値など）と、`horizontal` と `direction` の取り違えも分からない。名前か値が違うとブロック全体が紫と黒の模様になり、ゲームのログに `Unknown property` か `Unknown value` と出る。どの `when` にも合わない状態があると、そのときは何も見えない。

### SPI、世代、保存

`RegistryBackend.registerBlock` が受け取る `BlockDef` に項目が増えるだけで、SPI の新しいメソッドは要らない。backend は、状態の相互変換の表を起動時に 1 度だけ作る。

| 世代 | 実現 | `block.state` |
| --- | --- | --- |
| 1.12.2 | `BlockStateContainer` とメタデータ、`getActualState` | adapted |
| 1.13 以降 | 状態の定義をそのまま使う | native |

保存されるのは、属性の名前と値の文字列（1.12.2 はメタデータの番号）。リリースしたあとは、属性の名前、値、宣言の順を変えない。順を変えると、1.12.2 のメタデータの割り当てがずれる。

### 検査と TCK

- 範囲の外の値、宣言していない属性、別のブロックの属性を `with` に渡すと例外にする。
- `shape` の座標は 0 から 16、`light` は 0 から 15 に収まらなければ例外にする。
- TCK: 4 方向から置いて向きが合う。全部の組み合わせを置いて、再起動後も同じ値で読める。状態を変えてもブロックエンティティの中身が残る。64 通りの接続を持つブロックが 1.12.2 でも保存される。`tckNetwork` で、欠けたモデルの警告がログに無い。

## 2. ブロックエンティティ

### 公開 API

```java
public interface BlockEntities {                         // ctx.module(BlockEntities.class)
    /** 登録名はブロックと同じになる。1 つのブロックに 1 回だけ。 */
    Handle<CrossBlockEntityType> attach(Handle<CrossBlock> block, BlockEntityDef def);
}
public interface CrossBlockEntityType {
    Id id();
    Optional<CrossBlockEntity> at(CrossWorld world, BlockPosition pos);   // 読み込まれていなければ空
}

public final class BlockEntityDef {
    public static BlockEntityDef create();
    public BlockEntityDef copy();
    public BlockEntityDef data(DataField<?>... fields);
    public BlockEntityDef items(SlotsDef slots);
    public BlockEntityDef energy(EnergyDef energy);
    public BlockEntityDef tank(TankDef tank);
    public BlockEntityDef onServerTick(BlockEntityHandler handler);
    public BlockEntityDef onLoad(BlockEntityHandler handler);
    public BlockEntityDef onUnload(BlockEntityHandler handler);
    public BlockEntityDef onNeighborChanged(BlockEntityHandler handler);
    public BlockEntityDef onPlaced(PlacedHandler handler);   // プレイヤーが置いた
    public BlockEntityDef redstoneOutput(SideLevel level);   // 面ごとに出す強さ。0 から 15
}
@FunctionalInterface
public interface BlockEntityHandler { void handle(CrossBlockEntity be); }
@FunctionalInterface
public interface PlacedHandler { void handle(CrossBlockEntity be, CrossPlayer placer); }
/** side は、このブロックから見て信号を出す向き。 */
@FunctionalInterface
public interface SideLevel { int level(CrossBlockEntity be, Direction side); }

public final class DataField<T> {                        // 定数に置いてよい
    public static <T> DataField<T> of(String name, DataType<T> type, T defaultValue);
    public DataField<T> validIf(Predicate<T> check);     // 読み込んだ値が合わなければ既定値にする
    public DataField<T> synced();                        // 近くのクライアントにも送る
    public DataField<T> keptOnItem();                    // 壊したとき、落ちたアイテムに写す
}
/** 保存しない計算結果。ブロックエンティティごとに 1 つ作られ、外れると捨てられる。 */
public final class CacheKey<T> {
    public static <T> CacheKey<T> of(Supplier<T> initial);
}

/** ブロックエンティティへの窓口。処理 1 回の範囲でだけ有効で、保持してはいけない。 */
public interface CrossBlockEntity {
    CrossWorld world();
    BlockPosition position();
    CrossBlockState state();
    <V> void setState(BlockProperty<V> property, V value);
    <T> T get(DataField<T> field);
    <T> void set(DataField<T> field, T value);
    <T> T cache(CacheKey<T> key);
    ItemStorage items(SlotsDef slots);
    EnergyStorage energy(EnergyDef energy);
    FluidStorage tank(TankDef tank);
    Optional<ItemPort> itemPort(Direction side);         // その方向の隣にある、ほかのブロックの口
    Optional<EnergyPort> energyPort(Direction side);
    Optional<FluidPort> fluidPort(Direction side);
    /** 中身と、名前が同じデータを保ったまま、別のブロックに替える。 */
    boolean replaceBlock(CrossBlockState state);
}

// item-data
public final class DataType<T> { public static final DataType<Long> LONG; }   // 追加分
```

### 寿命の扱い

- **MOD はブロックエンティティのクラスを書かない。** 進み具合などは `DataField` に入れる。フィールドを持てないので、保存し忘れや、別のワールドの値との取り違えが起きない。
- **`synced()` の値は、サーバーから送るだけ。** 変わった tick の終わりに 1 回だけ、そのチャンクを見ているクライアントに送る。クライアントから書き換える道は無い。
- **隣や網の情報は `CacheKey` に入れる。** 値を作り直せるものだけにする。中に `CrossBlockEntity` や `CrossWorld` を入れると、CF2203 の対象になる。入れてよいのは座標や数など。
- **別のブロックエンティティは座標で覚える。** 使うたびに `at` で取り直す。空なら、壊れたか読み込まれていない。

### 呼ばれる時期

| 処理 | 時期 | 中でしてよいこと |
| --- | --- | --- |
| `onLoad` | 置いたか、チャンクが読み込まれたあとの、最初のサーバーの tick。`onServerTick` より先 | 何でも |
| `onPlaced` | プレイヤーが置いた直後。`onLoad` より先。`keptOnItem()` の値を戻したあと。ほかの MOD の機械が、プレイヤーとして置いたときも呼ばれる。ディスペンサー、コマンド、`setBlockState`、`replaceBlock` で置いたときは呼ばれない | `set` と、置いたプレイヤーの `uuid()`。ブロックの持ち主を決めるのに使う。無い間は、初めに使った人を持ち主にするしかなく、置いてから使うまでの間に、ほかの人が取れてしまう |
| `onServerTick` | サーバーの毎 tick。チャンクが tick の対象の間だけ | 何でも |
| `onNeighborChanged` | 隣のブロックが変わったあとの、次の tick に 1 回。同じ tick の通知はまとめる | 何でも |
| `onUnload` | 壊れたか、チャンクが外れたとき | `get`、`cache`、`position` だけ。ワールドと隣の口は使えない |

読み込みの途中では MOD を呼ばない。現代版では、読み込みの途中で隣のブロックを読むと、チャンクの読み込みが進まなくなるおそれがあるため（各版の動作は未確認）。tick や隣の通知を使わないブロックには、backend で tick を登録しない。

MOD の処理が例外を投げたら、プラットフォームに渡す。バニラと同じく、位置を書いたクラッシュレポートになる。黙って止めると、機械が動かない理由が分からなくなるため。

### SPI

```java
public interface BlockEntityBackend {                    // CrossForgeBackend.blockEntities()
    void registerBlockEntity(Id block, BlockEntityFactory factory);
}
/** 共通部が実装する。 */
public interface BlockEntityFactory { BlockEntityCore create(BlockEntityHost host); }

/** backend のブロックエンティティが実装する。 */
public interface BlockEntityHost {
    CrossWorld world();
    BlockPosition position();
    CrossBlockState state();
    void markChanged();
    void sendToClients();
    void portsChanged();                                 // 口が増減した。接続の覚え書きを捨てさせる
    Optional<SlotPort> itemPort(Direction side);
    Optional<AmountPort> energyPort(Direction side);
    Optional<AmountPort> fluidPort(Direction side);
}

/** 共通部が実装する。backend は、対応するプラットフォームのメソッドから呼ぶ。 */
public interface BlockEntityCore {
    void load(SaveReader in);
    void save(SaveWriter out);
    void loadSynced(SaveReader in);
    void saveSynced(SaveWriter out);
    void serverTick();
    void neighborChanged();
    void unloaded();
    List<CrossItemStack> removed();                      // 壊れた。落とすものを返す。2 回目からは空
    Optional<SlotPort> itemPort(Direction side);
    Optional<AmountPort> energyPort(Direction side);
    Optional<AmountPort> fluidPort(Direction side);
}

public interface SaveWriter {
    void putLong(String name, long value);
    void putString(String name, String value);
    void putStack(String name, CrossItemStack stack);
    SaveWriter child(String name);
}
public interface SaveReader {
    OptionalLong getLong(String name);
    Optional<String> getString(String name);
    Optional<CrossItemStack> getStack(String name);
    Optional<SaveReader> child(String name);
}

public interface StackBackend {                          // 追加分。wrap と unwrap は変えない
    Optional<CrossItemStack> create(Id item, int count);
    CrossItemStack copy(CrossItemStack stack, int count);
    boolean sameItemAndData(CrossItemStack a, CrossItemStack b);
    int maxStackSize(CrossItemStack stack);
    boolean isInTag(CrossItemStack stack, Id tag);       // 1.12.2 では鉱石辞書
}
```

`CrossItemStack` を保持しない決まりは、MOD に対するもの。共通部は、`copy` で作った自分専用の写しを在庫として持つ。これにより、`Object` でプラットフォームの型を渡すのは `wrap` と `unwrap` だけのままになる。

### 世代ごとの実現

| 世代 | 作り方と tick | 壊れたとき | 保存 | 確認 |
| --- | --- | --- | --- | --- |
| 1.12.2 | `TileEntity`。クラス 1 つに登録名 1 つで、引数の無いコンストラクタで作られる。前提MODが `crossforge2:block_entity` を 1 つだけ登録し、どの定義かを NBT に書く | `breakBlock`。チャンクが外れるのは `onChunkUnload` | `readFromNBT` / `writeToNBT` | 済み |
| 1.13 から 1.16 | 種類ごとに登録名を持つ。引数の無いコンストラクタで作られ、座標はあとから入る。tick は `ITickableTileEntity` を実装したクラスだけに来る | `onRemove`。1.17 からと同じ。チャンクが外れるときは `onChunkUnloaded` で、`setRemoved` は呼ばれない | `load` / `save` | 1.16.5 で済み。ほかは未確認 |
| 1.17 から 1.20.4 | 座標と状態を渡して作る。tick はブロック側の `getTicker` | `onRemove`。**状態が変わっただけでも呼ばれる**ので、ブロックが替わったときだけ落とす | `load` / `saveAdditional`。1.17.1 だけは `load` / `save` | 1.17.1 から 1.20.1 と 1.20.4 で済み |
| 1.20.5 から 1.21.4 | 同じ | `onRemove` | レジストリの参照が引数に増える | 1.21.1（Forge と NeoForge）で済み。始まりの版は未確認 |
| 1.21.5 | 同じ | `BlockEntity#preRemoveSideEffects`。`onRemove` は `affectNeighborsAfterRemoval` に分かれた（[NeoForge の移行資料](https://docs.neoforged.net/primer/docs/1.21.5)） | NBT | 文書だけ |
| 1.21.6 以降 | 同じ | 同じ | `ValueInput` / `ValueOutput`（[NeoForge の移行資料](https://docs.neoforged.net/primer/docs/1.21.6)） | 1.21.11、26.2、26.4.1 で済み |

状態の名前は、`blockentity.data` と `blockentity.tick` が全ターゲットで `native`（1.12.2 は `adapted`）、`blockentity.sync` が `native`。

### 保存の形

```text
crossforge2: {
  version: 1,
  type:   "mymod:electric_furnace",          1.12.2 だけ
  states: { north: "true", ... }             1.12.2 で、メタデータに入らない状態だけ
  data:   { progress: 12, recipe: "..." },
  items:  { slots: { "0": <その版の ItemStack の形>, ... } },
  energy: { energy: 5000 },
  fluids: { tank: { id: "minecraft:water", amount: 1000 } }
}
```

- 空のタンクは書かない。

- 数は 64 ビットの整数、真偽値は 0 と 1、文字列は文字列で書く。どのターゲットでも同じにする。
- 名前（`progress`、`slots`、`energy`）は、保存に使われるので、リリースしたあとは変えない。使えるのは小文字、数字、アンダースコア。
- ItemStack の中身はその版の形で書く。1.12.2 から新しい版へのワールドの移行は、未決定なので、ここでは決めない。
- `synced` の値も、保存の形はほかの値と同じ。クライアントには、保存する形とは別に、`crossforge2_synced: { 名前: 値, ... }` だけを送る。送るのは、変わった tick の終わりと、チャンクを送るとき。
- 枠を 1 つずつ別に書く。読めないアイテムが 1 つあっても、ほかの枠を失わないため。

### 壊したときと、置き換え

- 壊すと、インベントリの中身をすべて落とす。クリエイティブモードでも、爆発でも、ほかの MOD が壊しても同じ。`/setblock`、`/fill`、`/clone` で替えたときだけは、バニラのチェストと同じく、落とさずに消す（`destroy` を付けた `/setblock` と `/fill` は落とす）。1.21.4 までは、替える前に `Clearable`（1.12.2 は `IInventory#clear`）で中身を空にし、1.21.5 からは `preRemoveSideEffects` を呼ばない。ここで落とすと、`/clone ... move` で中身が 2 倍になる。落とすのは `removed()` の 1 か所だけで、2 回呼ばれても空が返る。
- `keptOnItem()` を付けたデータ、エネルギー、タンクは、落ちるアイテムのデータに `crossforge2` の下の同じ形で写し、置いたときに戻す。`Block#getDrops` を上書きして写すので、データパックで変えたドロップにも効く。`getDrops` は、確かめた 5 つの版のすべてにある。
  - アイテムに書くのは `version`、`data`、`energy`、`fluids` のうち、印を付けたもので、いまの値が初めの値と違うものだけ。全部が初めの値なら、何も書かない。使っていない機械は、新品と重なる。
  - 置く場所は、1.20.4 までは ItemStack の NBT の `crossforge2`、1.20.5 からは `minecraft:custom_data` の中の `crossforge2`。`DataKey` は 1.20.4 までは同じ `crossforge2` に書くが、名前に必ず `:` が入るので重ならない。1.12.2 の `DataKey` だけは、API 1 と同じ `crossforge` に書く。
  - **1 回壊して写すのは、アイテム 1 個だけ。** 落ちるものの中の、そのブロックのアイテムの、初めの 1 個に写す。ドロップの表が 2 個落とすなら、残りは空になる。全部に写すと、中身が増えるため。
  - **重なっても増えない。** 初めの案の「値を持つアイテムどうしは重ならない」はやめた。中身がまったく同じアイテムだけが重なり、どの 1 個も自分の中身を持つ。1 個置けば 1 個分だけが戻るので、重ねるのを禁じる理由が無い。
  - クラフトの素材にすると、中身は消える。完成品はレシピの結果から作られ、素材のデータは写らない。
  - クリエイティブモードで壊すと、ほかのブロックと同じく何も落ちず、中身も消える。バニラのシュルカーボックスのような特別扱いはしない。クリエイティブモードで置いたときは、手のアイテムが減らないので、置くたびに同じ中身になる。
  - 爆発では、ドロップの表が落とすと決めたときだけ、中身ごと落ちる。1.12.2 のゲームは、どのブロックも、爆発の大きさ分の 1（TNT なら 4 分の 1）の確率でしか落とさない。合わない道具で壊して何も落ちないときは、中身も消える。
  - `/setblock` や `/clone` は、アイテムを落とさないので写さない（`destroy` を付けたものは写す）。
  - `replaceBlock` は、アイテムを通さずに直接渡すので、印には関係なく引き継ぐ。
  - 置いたときに読むのは、印を付けたものだけ。アイテムのデータはクリエイティブモードの人が自由に書けるので、`items` が書いてあっても読まず、値の検査は保存の読み込みと同じ。
- `replaceBlock` は、共通部だけで行う。落とすのを止めてからブロックを替え、中身を新しいブロックエンティティに直接渡す。保存と読み込みは通さない。backend が変わるのは、画面が閉じたことを知らせる `ScreenSession.closed` だけ。中身を残したまま、上の段階のブロックに替えるのに使う。
  - 引き継ぐのは、名前が同じインベントリ、名前と型が同じデータ、名前が同じエネルギーとタンク、次の tick に落とすのを待っているもの。替える先に無いデータは消える。
  - 失うものがあるときは、何もせずに false を返す。同じ名前のインベントリが無い、枠が少ない、枠の上限を超える、エネルギーか液体が入りきらない、のどれか。
  - 画面を開いている人がいるとき、替える先が同じ MOD のブロックエンティティを持つブロックでないとき、ゲームが断ったときも false を返す。
  - 替えるのと同時にほかの MOD が入れたものは、次の tick に落とす。さらに別のブロックに替えられたときは、中身を落とす。どちらも、消えも増えもしない。

`getDrops` を上書きするクラス（`KeepingBlock`）と、アイテムのデータを読み書きするクラス（`KeptData`）は、次の境目で分けた。

| 変わるもの | 境目 | 確認 |
| --- | --- | --- |
| `getDrops` の引数が `LootContext.Builder` から `LootParams.Builder` へ | 1.20 | 1.19.4 と 1.20.1 のクラスで確認。1.20 の側に入ることは推測 |
| アイテムのデータが NBT から `minecraft:custom_data` へ | 1.20.5 | 既存の `DataKey` と同じ境目 |
| 液体の口が `Capabilities.FluidHandler` から `Capabilities.Fluid` へ | NeoForge 1.21.9 | 1.21.1 と 26.2 のクラスで確認。アイテムとエネルギーと同じ境目を使った。1.21.11 と 26.4.1 で動作まで済み。Forge は 26.4.1 でも `IFluidHandler` |

### 検査と TCK

保存された内容は、MOD の版の違い、データパック、`/data` コマンド、クリエイティブモードのアイテムで、どんな値にもなりうる。

| 値 | 扱い |
| --- | --- |
| `validIf` に合わない値、型の違う値 | 既定値にする |
| 上限を超える個数 | 入る分だけ枠に置き、残りを次の tick に落とす |
| 定義に無い枠の番号 | 中身を次の tick に落とす。MOD を更新して枠を減らしたときに、消さないため |
| 負か、容量を超えるエネルギーと液体 | 0 か容量に収める |
| 知らない `version` | 起動を止めず、読み込まずに警告し、元の内容をそのまま保存し直す |

TCK: 値を書いて再起動後に残る。チャンクを外して読み直しても残る。壊すと中身が 1 回だけ落ちる（手、爆発、`/setblock`、ピストン）。状態を変えても落ちない。`onLoad` が `onServerTick` より先に 1 回呼ばれる。`onUnload` のあとに処理が呼ばれない。上の表の壊れた値を読ませる。

## 3. インベントリとほかの MOD との接続

### 公開 API

```java
public final class SlotsDef {                            // 定数に置いてよい
    public static SlotsDef create(String name, int size);          // 1 から 256
    public SlotsDef output(int... slots);                // 取り出すだけの枠
    public SlotsDef accept(int slot, Predicate<Id> items);
    public SlotsDef limit(int slot, int count);
    public SlotsDef connect(PortRule rule);
}
/** 面ごとの扱い。状態と保存した値だけで決める。 */
@FunctionalInterface
public interface PortRule { PortMode mode(CrossBlockEntity be, Direction side); }
public enum PortMode { NONE, INSERT, EXTRACT, BOTH }

public interface ItemPort {
    /** 動かした数を返す。途中で失敗しても、アイテムは増えも減りもしない。 */
    int moveTo(ItemPort target, int max, Predicate<Id> items);
    Map<Id, Long> contents();                            // 種類ごとの数。取り出せないものも含む
    Map<Id, Long> extractable();                         // そのうち、この口から取り出せる枠の分
}
public interface ItemStorage extends ItemPort {
    int size();
    CrossItemStack get(int slot);                        // 写し。変えても枠は変わらない
    void set(int slot, CrossItemStack stack);
    int insert(int slot, CrossItemStack stack);          // 入った数。渡したスタックは減らさない
    int extract(int slot, int count);
    int giveTo(CrossPlayer player, int slot);            // 持ちきれない分は枠に残る
}

public interface CrossItemStack { void shrink(int amount); }       // 追加分
```

- `connect` を書かなければ、どの面からも、普通の枠に入れて、`output` の枠から取り出せる。`output` の枠が 1 つも無ければ、どの枠にも入れて、どの枠からも取り出せる（チェスト）。
- ホッパーなどの外からの操作と、プレイヤーの画面の操作は、`output` と `accept` に従う。`ItemStorage` の `set`、`insert`、`extract` は MOD 自身の操作なので、上限だけを守る。
- `moveTo` で自分の `ItemStorage` を渡したときは、出すのは `output` の枠から、入れるのは普通の枠へになる。
- 面を指定しない問い合わせには、中身を読むだけの口を返す。
- **中身を読むメソッドは、ID と数だけを返す。** スタックを返すと、保持や、データの違いの扱いを MOD に任せることになる。`moveTo` も ID だけで選ぶので、数え方と動かし方がそろう。枠の番号は渡さない。
- `extractable` は、1 個を試しに取り出せる枠の中身を、すべて数える。`IItemHandler` は 1 回に 1 スタックまでしか出さないので、試した数を足すと、大きな枠を持つ箱を少なく数える。相手が決まりを変えれば、実際に取り出せる数は、これより少なくなる。
- 読むたびに、すべての枠を見る。覚えておくのは MOD の仕事にした。中身が変わったことを知らせる仕組みは、ほかの MOD の箱には無いため。

### スタックを作る

```java
// registry
public interface CrossItem {               // 追加分
    CrossItemStack stack(int count);       // 新しいスタック
}
public interface Registrar {               // 追加分
    /** バニラのアイテム。例: vanillaItem("cf:birch_planks") */
    Handle<CrossItem> vanillaItem(String cfId);
}
```

- **置き場所は `registry`。** 作る元のアイテムは登録の入口で得るため。全ターゲットで `native` なので、既存のモジュールに足せる（[17 章](17-compatibility-policy.md)）。Capability は、2 つとも `item.create`。
- **`cf:` の名前は起動時に調べる。** 1 節の `vanillaBlock` と同じ形。表は、レシピと同じ `items.toml` を使う。ランタイムには、ターゲットごとの ID に直したものを同梱する。1.12.2 の白樺の板は `minecraft:planks/2` で、`CrossItemStack.itemId()` と同じ書き方になる。
- **そのターゲットに無いアイテムは、起動を止める（CF2107）。** 使えない総称を `tags` に書いたときと同じ扱い。いま当たるのは `cf:copper_ingot`（1.17 から）だけ。
- **個数は 0 から、1 つの枠に重ねられる数まで。** 0 は空のスタックにする。計算した個数が 0 になることは普通にあるため。負の数と上限を超える数は例外にする。黙って切り詰めると、アイテムが減ったことに気付けない。
- **起動時の登録が終わるまでは作れない。** バニラのアイテムは、版によっては起動中でも作れるが、どのターゲットでも例外にする。
- **有効なのは、作ったイベントの間だけ。** 窓口を受け取らずに作るので、`EventScope` が、いまのスレッドで処理中の範囲を覚えておき、それに結び付ける。保持は CF2203 で見つかる。
- ブロックを置くためのアイテムのスタックは、まだ作れない。`CrossBlock` からアイテムを得る口が無いため。使う MOD が決まったら足す。

### 出し入れの仕組み

プラットフォームの側には、3 つの形がある。

| 世代 | 形 | 確認 |
| --- | --- | --- |
| Forge の全版、NeoForge の 1.20.1 と 1.20.2 | `IItemHandler` を Capability で渡す。1.12.2 は `hasCapability` と `getCapability`、1.13.2 以降は `LazyOptional`（[Forge の文書](https://docs.minecraftforge.net/en/latest/datastorage/capabilities/)） | 1.12.2、1.16.5、1.17.1 から 1.20.1（1.20.1 は NeoForge も）、1.21.1、26.4.1 で済み。ほかは 26.4.1 までクラスで確認 |
| NeoForge 20.3（1.20.3）から 1.21.8 | 同じ `IItemHandler` を、`RegisterCapabilitiesEvent` で登録した `BlockCapability` で渡す（[NeoForge の記事](https://neoforged.net/news/20.3capability-rework/)） | 1.20.4 と 1.21.1 で済み |
| NeoForge 21.9（1.21.9）以降 | `ResourceHandler<ItemResource>`。操作はトランザクションの中で行い、確定しなければ元に戻る（[NeoForge の記事](https://neoforged.net/news/21.9-transfer-rework/)） | 1.21.11、26.2、26.4.1 で済み |

NeoForge が独自の Capability に変えたのは 1.20.3 からで、1.20.2 ではない。古い `IItemHandler` は NeoForge 26.2 まで残り、26.3 で無くなった（クラスで確認）。Forge には 26.4.1 にも残っている。古い形から新しい形への変換は、NeoForge も用意していない。そこで、共通部を新しい形に合わせて作る。

```java
/** 共通部の口。Id と数だけの AmountPort も同じ形で、エネルギーと液体に使う。 */
public interface SlotPort {
    int size();
    CrossItemStack get(int slot);
    int limit(int slot, CrossItemStack stack);
    int insert(int slot, CrossItemStack stack, boolean simulate);
    int extract(int slot, int count, boolean simulate);
    void committed();                                    // 確定した。保存の印を付ける
}
public interface AmountPort {
    Optional<Id> kind();                                 // エネルギーなら常に空
    long amount();
    long capacity();
    long insert(Id kind, long amount, boolean simulate);
    long extract(long amount, boolean simulate);
    void committed();
}
```

- **`IItemHandler` の世代。** 窓口は `insert` と `extract` をそのまま呼び、`simulate` が false なら続けて `committed()` を呼ぶ。
- **`ResourceHandler` の世代。** `SnapshotJournal` は、面ごとではなく、ブロックエンティティごとに 1 つ持つ。NeoForge は、取り消しを使い始めた順に戻す（26.2 のソースで確認）。面ごとに持つと、あとから使った面の途中の状態で上書きし、アイテムが増える。変える前に `updateSnapshots` を呼び、`createSnapshot` は `BlockEntityCore.snapshot()`、`revertToSnapshot` は `restore()`、`onRootCommit` は `BlockEntityHost.markChanged()` に写す。
- **枠の中のスタックは書き換えない。** 変えるときは新しい写しと差し替える。写しは配列の複製だけで済み、元に戻したときに中身が混ざらない。
- **出し入れの途中で MOD を呼ばない。** 確定していない変化に反応すると、取り消されたときに辻褄が合わなくなる。呼ぶのは `accept` の判定だけで、引数は ID しか渡さない。「入ったら動く」処理は、次の tick に中身を見て行う。
- **`PortRule` は先に計算しておく。** 状態か保存した値が変わったときに、共通部が全部の面を計算し直して覚える。結果が変わったら `portsChanged()` を呼ぶ。NeoForge の新しい Capability は、口が増えたか減ったことを知らせないと、相手が古い答えを使い続けるため。
- **隣へ送る側。** `moveTo` は、古い世代では「試しに出す、試しに入れる、入る分だけ出す、入れる」の順で行い、入れ残しが出たら元の枠に戻す。戻せなければ足元に落とす。新しい世代では、根のトランザクションの中で行う。すでに別のトランザクションが開いていると例外になる（26.2 のソースで確認）ので、そのときは何も動かさずに 0 を返す。

画面の枠にも同じ問題がある。バニラは、枠から受け取ったスタックを直接書き換え、あとで変更を知らせる。NeoForge の `StackCopySlot` と同じく、枠には写しを渡し、知らせが来たら書き戻す。

| Capability | Forge の全版、NeoForge 1.21.8 まで | NeoForge 1.21.9 以降 |
| --- | --- | --- |
| `blockentity.items`（保存と画面） | native | native |
| `transfer.items`（ほかの MOD とホッパー） | native | adapted |

ホッパーは、どの世代でもこの口を使う。1.12.2 は `VanillaInventoryCodeHooks` を通ることをクラスファイルで、1.19.2 と 26.2 はソースで確かめた。

### 検査と TCK

- 外から渡される数は、負、0、上限超えのどれでもありうる。負は 0 として扱い、枠の番号が範囲外なら何もしない。
- TCK: ホッパーで入れて出す。満杯で入らない分がホッパーに残る。`output` の枠に入らない。向きで閉じた面から出し入れできない。`PortRule` の結果を変えると、同じ相手からの次の操作に効く。取り消したトランザクションのあとで中身が変わらない（1.21.9 以降）。データの違う同じアイテムが重ならない。10,000 回の乱数の操作の前後で、アイテムの合計が同じ。最後の 1 つは、backend を使わない単体テストでも行う。

## 4. エネルギーと液体

### 公開 API

```java
public final class EnergyDef {
    public static EnergyDef create(String name, long capacity);
    public EnergyDef maxInsert(long perCall);            // 外からの 1 回の上限。指定しなければ容量
    public EnergyDef maxExtract(long perCall);
    public EnergyDef connect(PortRule rule);
    public EnergyDef keptOnItem();
}
public interface EnergyPort {
    long stored();
    long capacity();
    long moveTo(EnergyPort target, long max);
}
public interface EnergyStorage extends EnergyPort {
    boolean consume(long amount);                        // 足りなければ何も減らさず false
    long add(long amount);                               // 入った量
}

public final class TankDef {
    public static TankDef create(String name, int capacity);       // 単位は mB。バケツ 1 杯が 1000
    public TankDef output();
    public TankDef accept(Predicate<Id> fluids);
    public TankDef connect(PortRule rule);
    public TankDef keptOnItem();
}
public interface FluidPort { int moveTo(FluidPort target, int max, Predicate<Id> fluids); }
public interface FluidStorage extends FluidPort {
    Optional<Id> fluid();
    int amount();
    int capacity();
    int fill(Id fluid, int amount);
    int drain(int amount);
    /** 手に持ったバケツとの間で、1 杯分を移す。移したら true。 */
    boolean useContainer(BlockUseContext use);
    /** 枠の中の、中身の入ったバケツをこのタンクに空け、空のバケツを別の枠に置く。できなければ何も変えずに false。 */
    boolean emptyContainer(SlotsDef from, int fromSlot, SlotsDef to, int toSlot);
    /** 枠の中の空のバケツを満たし、別の枠に置く。できなければ何も変えずに false。 */
    boolean fillContainer(SlotsDef from, int fromSlot, SlotsDef to, int toSlot);
}

public interface Fluids {                                // ctx.module(Fluids.class)
    Handle<CrossFluid> fluid(String path, FluidDef def);
}
public interface CrossFluid { Id id(); }
public final class FluidDef {
    public static FluidDef create();
    public FluidDef color(int rgb);                      // 画面のタンクと、ほかの MOD の画面での色。指定しなければ白
}
```

### エネルギー

単位は Forge Energy（FE）と同じ。`IEnergyStorage` は、1.12.2 と 1.21.1 で同じ 6 つのメソッドを持つ。NeoForge 1.21.9 からは `EnergyHandler` で、蓄えた量だけが `long` になり、1 回の出し入れは `int` のまま。

- API は `long` で持ち、窓口で `int` に切り詰める。21 億を超える量は、古い版のほかの MOD からは上限の値に見える。中身は失われない。
- 電圧とアンペアは API に入れない。使う MOD が限られる概念なので、`CrossBlockEntityType.at` で同じ MOD の隣を取り、共通コードで計算する。
- 導管の網は、つながった座標の一覧を `CacheKey` に持つ。まとめて分けるのは、代表を 1 つ置くか、入口になるノードがそれぞれ自分の tick に配る。1.14 からは、読み込まれていても tick の来ないチャンクがある。代表がそこにあると網の全体が止まるので、止まって困る網では、入口が自分で配る。隣が変わるか、ノードが外れたら作り直す。

### 液体

独自の液体をワールドに流さない。登録するのは、タンクと画面とレシピで使う種類だけにする。流れる液体のブロックを省くと、版ごとの差がいちばん大きい部分が要らなくなる。

初めの案にあった `gas()`（画面で上から描く）、`temperature()`、`bucket()` は作らない。使う MOD が無い。

**共通部がすること。** `Fluids` の登録、使える液体の一覧（`FluidTable`）、タンク、保存、画面、レシピ。使えるのは、水と溶岩と、CrossForge の MOD が登録したもの。ID は、どのターゲットでも `minecraft:water`、`minecraft:lava`、`<MOD ID>:<名前>`。ほかの MOD の液体は、管からも `fill` からも 0 しか入らない。

- 画面に送る液体の番号は、ID から計算する。登録の順番は、サーバーとクライアントで同じとは限らないため。クライアントが知らない番号は、空に見せる。
- タンクの説明には液体の名前が入る。翻訳キーは `fluid.<MOD ID>.<名前>`（`/` は `.`）で、MOD が `lang/` に書く。`crossforge2.tank.fluid` の 1 つ目の `%s` に、この名前を訳して入れる。
- バケツで出し入れできるのは、水と溶岩だけ。

**backend がすること。** `CrossForgeBackend.fluids()` を返し、`FluidBackend.registerFluid(Id, FluidDef)` でローダーに登録する。ほかの MOD の管につなぐためだけの登録なので、タンクどうしの動きは、登録しなくても変わらないように見える。TCK では、ローダーの口（`IFluidHandler` など）から入れて確かめる。

| 世代 | 登録するもの | 名前と色 | 確認 |
| --- | --- | --- | --- |
| 1.12.2 | `new Fluid("<MOD ID>.<名前>", still, flowing, 0xFF000000 \| 色)` を `FluidRegistry.registerFluid` へ。名前に名前空間が無いので付ける。ID との対応は backend が表で持ち、`minecraft:water` は `water`、`minecraft:lava` は `lava` に写す。`addBucketForFluid` は呼ばない | `setUnlocalizedName("<MOD ID>.<名前>")` で、訳は `fluid.<MOD ID>.<名前>` になる。画像は `minecraft:blocks/concrete_white`（この版の水の画像は青い） | ソース |
| 1.13.2、1.14.2、1.14.3 | 無い。`FluidRegistry` は残っているが、登録のメソッドがすべて消えている。`registerFluid` を空にする | 要らない | クラス |
| 1.14.4 から 1.18.2 | 下の `Fluid` を、`RegistryEvent.Register<Fluid>`（1.18.2 では `DeferredRegister` も可）で登録 | `createAttributes()` を上書きし、`FluidAttributes.builder(still, flowing).color(argb).translationKey(...)` を返す | 1.16.5 はソース |
| Forge 1.19 から、NeoForge 26.3 まで | 下の `Fluid` と、同じ ID の `FluidType`。`FluidType` は `ForgeRegistries.Keys.FLUID_TYPES` か `NeoForgeRegistries.Keys.FLUID_TYPES` へ | `FluidType.Properties.create().descriptionId(...)`。色と画像は次の表 | 1.19.2、1.20.1、1.20.4、1.21.1、1.21.11、26.2 と Forge 26.4 はソース |
| Forge 26.4 | 上と同じく `FluidType` も要る。`Fluid` のコンストラクターが `Fluid.Properties` を受け取り、`getBucket()` は `ResourceKey<Item>` を返す | 上と同じ | ソース |
| NeoForge 26.4 以降 | `FluidType` が無くなった。`Fluid` だけ | 何も書かなければ `fluid.<MOD ID>.<名前>` になる | ソース |

`Fluid` は、`FlowingFluid` や `ForgeFlowingFluid` ではなく、バニラの `EmptyFluid` と同じ形で `Fluid` を直接継承する。流れる側の液体（`<名前>_flowing`）が要らず、登録は 1 つで済む。`EmptyFluid` との違いは、`isEmpty()` を上書きしないこと（false のまま）、`isSource` を true、`getAmount` を 8 にすること。`createLegacyBlock` は空気、`getBucket` は空気のアイテムを返す。1.19 以降は `getFluidType()` も上書きする。上書きしないと、Forge と NeoForge はバニラの液体でないと言って例外にする。

| クライアントの見た目 | 境目 |
| --- | --- |
| `FluidType.initializeClient(Consumer<IClientFluidTypeExtensions>)` を上書き | Forge は 1.19 から 26.4 まで。NeoForge は 1.21.1 まで（1.21.2 から無い） |
| `RegisterClientExtensionsEvent.registerFluidType(IClientFluidTypeExtensions, FluidType...)` | NeoForge 1.21.1 から 1.21.11 まで。26.2 の `IClientFluidTypeExtensions` には、画像と色のメソッドが無い |
| `RegisterFluidModelsEvent.register(FluidModel.Unbaked, Fluid)` | NeoForge 26.1 から 26.3 まで |
| `RegisterFluidModelsEvent.register(Fluid, FluidModel.Unbaked)`。引数の順が逆になった | NeoForge 26.4 以降 |

画像はどれも、バニラの灰色の `minecraft:block/water_still` に `getTintColor` で色を掛ける。前提MODに画像は要らない。CrossForge の画面は `FluidDef.color` から直接塗るので、この登録に頼らない。

画面の `ScreenText` に `isFirstAKey` を足した。true なら、`args` の 1 つ目も翻訳キーなので、backend は `Component.translatable(args.get(0))`（1.12.2 は `I18n.translateToLocal`）にしてから入れる。1.19 からは `Texts.of`、1.16.5 までは `CrossForgeScreen` にある。

- 1 杯は 1000 mB。1.12.2、1.19.2、1.21.1、26.2 で同じことを確かめた。
- 液体に付いたデータ（NBT や Data Component）は運ばず、データの付いた液体は受け取らない。5 つの MOD に、データで区別する液体が無いため。黙ってデータを捨てることもしない。

**タンクの決まり。**

- 1 つのブロックエンティティに、名前の違うタンクをいくつでも置ける。成岩機には、水と溶岩の 2 つが要るため。口は面ごとに 1 つで、面の扱いはタンクごとに決まる。
- `output()` のタンクには、外から入れられない。1 つでも `output()` があれば、外から取り出せるのはそのタンクだけになる。アイテムの枠と同じ。
- `accept` と `output` と `connect` に縛られるのは外からの操作と、バケツの出し入れだけ。MOD 自身の `fill`、`drain`、`moveTo` は、容量と、種類を混ぜないことだけを守る。
- ほかの MOD が種類だけを指定して入れると、同じ液体の入ったタンク、空のタンクの順に入る。
- `moveTo` は、1 回に 1 種類だけを移す。元のタンクを順に調べ、1 mB でも移せた種類で止まる。
- 量は `int`。1.21.9 からの口は量を `long` で返すので、隣のタンクの量は `int` の上限で頭打ちに見せる。動かす量はどの版でも `int` なので、捨てる分は無い。

**口の形。** `AmountPort` に種類を足すのではなく、`TankPort` を別に作った。タンクが 2 つ以上あることと、種類を渡すことの両方がエネルギーと違うため。

**容器の出し入れは、バケツだけ。** 扱うのは `minecraft:bucket`、`minecraft:water_bucket`、`minecraft:lava_bucket` の 3 つで、1 杯（1000 mB）が丸ごと移るときだけ動く。登録名は 1.12.2 から 26.x まで同じなので、共通部だけで書ける。ほかの MOD の容器（液体を持つアイテム）は、版ごとに口が違うので扱わない。充填機と、手に持ったバケツでの出し入れには、これで足りる。

- 枠の間では、元の枠から 1 個取り、結果を置く枠に入るときだけ動く。両方の枠と液体を、まとめて変えるか、まとめて変えないかのどちらかになる。
- 手に持ったバケツは、バニラの大釜と同じ決まりで入れ替える（`ItemUtils.createFilledResult`）。1 個だけ持っていれば手の中で替わり、重ねて持っていれば持ち物に入り、持ちきれなければ足元に落ちる。クリエイティブモードでは、手のものは減らない。

| Capability | 1.12.2 | 1.13.2 から 1.14.3 | 1.14.4 以降の Forge、NeoForge 1.21.8 まで | NeoForge 1.21.9 以降 |
| --- | --- | --- | --- | --- |
| `transfer.energy` | native | native | native | adapted |
| `transfer.fluid` | native | limited | native | adapted |
| `registry.fluid` | native | limited | native | native |

1.13.2、1.14.2、1.14.3 では、液体の種類を共通部が ID で覚え、ID と量だけで運ぶ。水と溶岩はバニラのバケツと行き来できる。CrossForge の MOD どうしではほかの版と同じように動き、CrossForge を使わない MOD のタンクや管とはつながらない。Forge が当時、液体の登録を外していて、`FluidStack` が種類を持てないためで、ランタイムでは補えない。MOD を作る人と遊ぶ人に、対応表と起動時の一覧で知らせる。

### SPI、検査、TCK

`CrossForgeBackend.fluids()` は `Optional` で、既定は空。空のターゲットでは、`Fluids` モジュールを取得できない（CF2004）。

- 読み込んだ液体の ID が使えないものなら、中身を保ったまま使えない状態にし、警告する。その間は空に見え、何も入らない。MOD や CrossForge の版を戻せば、また使える。
- 足し算は容量との差で行い、桁あふれを起こさない。
- TCK: 上限を超えて入れる。足りないときの `consume` が何も減らさない。水と溶岩のバケツで入れて、戻す。種類の違う液体が混ざらない。データの付いた液体が入らない。独自の液体を、ローダーの口から入れて、同じ ID で読み、取り出す。2 つの面から、確定と取り消しを混ぜて 3,000 回出し入れし、毎回の合計が合う。1.21.9 からは、アイテムと液体を混ぜた入れ子の取り引きの、内側と外側の取り消しも調べる。64 台の機械と導管を並べる検査は、導管を作る段で足す。

## 5. 画面

### 公開 API

```java
public interface Screens {                               // ctx.module(Screens.class)
    Handle<CrossScreen> screen(Handle<CrossBlockEntityType> owner, ScreenDef def);
}
public interface CrossScreen {
    Id id();
    boolean open(CrossPlayer player, BlockPosition pos); // サーバー側だけ。開けなければ false
}
public final class ScreenDef {
    public static ScreenDef create(int width, int height);         // 320 × 288 まで
    public ScreenDef slot(SlotsDef slots, int index, int x, int y);
    public ScreenDef slots(SlotsDef slots, int first, int columns, int rows, int x, int y);
    public ScreenDef playerInventory(int x, int y);
    public ScreenDef arrow(int x, int y, ToLongFunction<CrossBlockEntity> value, ToLongFunction<CrossBlockEntity> max);
    public ScreenDef energyBar(int x, int y, EnergyDef energy);
    public ScreenDef tank(int x, int y, TankDef tank);
    public ScreenDef text(int x, int y, String key, List<ToLongFunction<CrossBlockEntity>> args);
    public ScreenDef choice(int x, int y, List<String> keys, ToLongFunction<CrossBlockEntity> index);
    public ScreenDef button(int x, int y, int width, int height, List<String> keys,
                            ToLongFunction<CrossBlockEntity> index, ButtonHandler handler);
    /** 見本の枠。アイテムは入らず、種類だけを見せる。 */
    public ScreenDef sample(int x, int y, Function<CrossBlockEntity, Optional<Id>> shown, SampleHandler handler);
    /** 在庫の一覧。物を選び、数を決めて、頼む。1 つの画面に 1 つだけ。 */
    public ScreenDef stock(int x, int y, int columns, int rows, Function<CrossBlockEntity, Map<Id, Long>> stock, StockHandler handler);
    /** この範囲にマウスを重ねると出す説明。 */
    public ScreenDef tooltip(int x, int y, int width, int height, String key, List<ToLongFunction<CrossBlockEntity>> args);
}
@FunctionalInterface
public interface ButtonHandler { void press(CrossBlockEntity be, CrossPlayer player); }
@FunctionalInterface
public interface SampleHandler { void set(CrossBlockEntity be, CrossPlayer player, Optional<Id> item); }
@FunctionalInterface
public interface StockHandler { void order(CrossBlockEntity be, CrossPlayer player, Id item, int count); }
```

- 値を読む関数とボタンの処理は、サーバーでだけ呼ばれる。クライアントに届くのは、計算した数だけ。クライアントに同じ計算を書かせないので、表示が食い違わない。
- `choice` と `button` の `keys` は翻訳キーの一覧で、`index` の番号のものを表示する。「電圧が高すぎます」のような理由や、面の設定の切り替えに使う。
- 矢印は、最大値が 0 なら空のまま描く。
- 背景、枠、矢印、棒は前提MODが描く。MOD が画像を用意しなくても画面ができる。
- 題名は、ブロックの名前を使う。
- **文字は、翻訳キーと数で受け取る。** `text`、`choice`、`button`、`tooltip` のどれも同じ。翻訳の中の `%s` に、サーバーで計算した数が順に入る。数は、エネルギーの棒と同じく 3 桁ごとにコンマで区切る。文字列そのものをサーバーから送ることはしない。クライアントの言語で出せなくなるため。
- 説明（tooltip）は、範囲と文字を渡す 1 つのメソッドにした。部品ごとに説明の引数を足すと、`button` や `choice` の引数が倍に増える。`energyBar` と `tank` の説明は、いままでどおり自動で出る。その文字は前提MODの翻訳（`crossforge2.*`）に置き、英語と日本語を持つ。
- `tank` の大きさは `energyBar` と同じ 16 × 60。液体は色で塗る（水は青、溶岩はだいだい）。ゲームの液体の画像は、読み方と動かし方が版ごとに違い、使えるのが水と溶岩だけの間は、色で見分けられるため。独自の液体を足すときに見直す。
- `index` が範囲の外なら、文字を出さない。ボタンは押せる。
- **見本の枠は、ゲームの枠（`Slot`）にしない。** 描くことと、クリックを受けることだけを共通部がする。`Slot` として足すと、シフトクリック、数字キー、ドラッグ、ダブルクリックと、持ち物を整理する MOD の対象になり、1 つずつ断らなければならない。
  - 押せる範囲は、ゲームの枠と同じく、縁を含む 18 × 18。マウスを重ねると、枠と同じく明るくなり、カーソルに何も持っていなければアイテムの説明を出す。押すと、ボタンと同じ音が鳴る。
  - `handler` に渡すのは、通信が届いたときの、サーバーのカーソルのスタックの ID。枠のクリックと同じ順に処理されるので、直前に持ち替えても食い違わない。個数とデータは渡さない。
  - 右クリックでは何もしない。
  - ボタンと合わせて置ける数に、上限は設けていない。部品の多い画面として、32 個の画面を単体テストで調べている。
- **在庫の一覧は、見ているものを、画面を開いている人ごとに分ける。** ページ、選んだ物、頼む数は、サーバーの `ScreenSession` が持ち、閉じると消える。ほかの部品の値は、開いている全員に同じものを送るが、この部品の値だけは 1 人ずつ違う。
  - クライアントが送るのは、ボタンと同じ通信の番号だけ。物の ID と数は送らない。枠を押したときは、その人に最後に送ったページの並びから物を決める。頼むボタンを押したときは、選んだ物がいまの一覧にあるかを調べ直してから、処理を呼ぶ。数は 1 から 9,999 に収める。
  - 届く前に並びが変わると、違う物を選ぶことがある。選んだ物は、頼む前に、絵と正しい数で見せる。頼む物が、見せたものと違うことは無い。
  - 数は、枠の幅に収まる 3 文字に縮め、アイテムの上ではなく下に出す。アイテムと文字の前後が、版によって違うため。
  - 文字での検索は入れない。文字の入力欄が要る。
- 高さが 240 を超える画面は、小さなウィンドウでは上下がはみ出す。108 枠の画面は 276 ほどになるので、上限は 288 にした。
- 文字の入力欄と自由な描画は入れない。点と点を結ぶ操作は、点をボタンにして 2 つ続けて押せば作れる。線を引く部品が要るかは、その段で決める。

### SPI

```java
public interface ScreenBackend {                         // CrossForgeBackend.screens()
    void registerScreen(Id id, ScreenLayout layout);
    /** 開いた画面の番号。開けなければ空。 */
    OptionalInt open(CrossPlayer player, BlockPosition pos, Id screen, ScreenSession session);
    /** サーバーで、その番号の画面を開いていれば、open に渡したもの。 */
    Optional<ScreenSession> session(CrossPlayer player, int number);
    /** サーバーで、カーソルに持っているもの。 */
    CrossItemStack carried(CrossPlayer player);
    /** アイテムの種類の、ゲームの通信と同じ番号。空なら 0。 */
    int itemNumber(CrossItemStack stack);
}
public record SlotPlace(String storage, int index, int x, int y) {}
/** 共通部が実装する。画面の配置と、描き方。 */
public interface ScreenLayout {
    int width();
    int height();
    List<SlotPlace> slots();
    void paint(ScreenPainter painter, ScreenView view);  // ScreenView は届いた値とマウスの位置
    Optional<ScreenText> tooltip(ScreenView view);
    /** マウスの位置にある見本の、アイテムの番号。無ければ 0。 */
    int hoveredItem(ScreenView view);
    /** ボタンか見本の枠の上なら、サーバーに知らせて true。 */
    boolean click(int number, ScreenView view);
}
/** 共通部が実装する。開いている 1 人分。 */
public interface ScreenSession {
    SlotPort storage(String name);
    boolean canStay(CrossPlayer player);
    void serverTick(CrossPlayer player, int number);
    void closed();
}
/** backend が実装する。描画の命令は 3 つだけ。 */
public interface ScreenPainter {
    void fill(int x, int y, int width, int height, int argb);
    void text(ScreenText text, int x, int y, int argb, boolean centered);
    void item(int number, int x, int y);
}
/** クライアントの言語で出す文字。 */
public record ScreenText(String key, List<String> args) {}
```

- **枠はプラットフォームに任せる。** クリック、ドラッグ、シフトクリック、枠の同期は、バニラのメニューの仕組みを使う。自前で作ると、増殖の不具合を招きやすい。
- **値は自前の通信で送る。** `crossforge2:screen_values` で、画面の番号と、変わった値だけを送る。初めの 1 回は、開いた次の tick にすべて送る。バニラの仕組みは値が 16 ビットで、1.12.2 から 26.2 まで変わっていない（確認済み）。
- **ボタンも自前の通信で送る。** `crossforge2:screen_button` に、画面の番号とボタンの番号を載せる。バニラのボタンの通信は、1.12.2、1.19.2、1.19.4 ではボタンの番号が 1 バイトしかない。
- **見本の枠は、ボタンと同じ通信を使う。** 番号は、ボタンのあとに続ける。見せるアイテムは、画面の値の 1 つとして、ゲームのアイテムの番号（`Item.getId`）で送る。ID の文字列を送る形にしなかったのは、枠のアイテムの同期も同じ番号を使い、つないだときに両側でそろうことをゲームとローダーが保証しているため。値の通信の形は変わらず、長さの検査も増えない。サーバーに登録の無い ID は 0（空）として送り、クライアントに無い番号は空として描く。番号は保存しない。
- **クライアントにはブロックエンティティが要らない。** 画面の配置は定義から作れる。クライアントの側の枠は、同じ数の空の在庫で受ける。

### 世代ごとの実現

| 世代 | 開き方 | 描画 | 確認 |
| --- | --- | --- | --- |
| 1.12.2 | `IGuiHandler` と `Container`（[25 章](25-all-versions.md)の「forge-1.12.2 の実装」） | `GuiContainer`。引数の無い直接の描画 | 済み |
| 1.13.2 | `NetworkHooks.openGui`。画面の種類と題名はデータで送り、クライアントは `ExtensionPoint.GUIFACTORY` で作る | 引数の無い直接の描画 | [25 章](25-all-versions.md)の「1.16.5 より前の Forge の実装」 |
| 1.14.2 から 1.15.2 | `ContainerType` とバニラの `openMenu` | 引数の無い直接の描画 | 同じ |
| 1.16.1 から 1.16.5 | 同じ | `MatrixStack` を受ける `render` | 同じ。補ったところは「forge-1.16.5 の実装」 |
| 1.17.1 から 1.19.4 | `MenuType` とバニラの `openMenu` | `PoseStack` を受ける `render` | 済み |
| 1.20 から 1.21.x | 同じ | `GuiGraphics`。1.21.6 から描画が準備と実行に分かれた（[NeoForge の移行資料](https://docs.neoforged.net/primer/docs/1.21.6)） | 1.20、1.20.1（Forge と NeoForge）、1.20.4、1.21.1（Forge と NeoForge）、1.21.11 で済み |
| 26.x | 同じ | `GuiGraphicsExtractor` を受ける `extractBackground` と `extractLabels`。26.4 で画面の種類がクライアントのレジストリ（`ClientRegistries.MENU_SCREEN`）になり、Forge も NeoForge も `RegisterEvent` で登録する | 26.2 と 26.4.1 で済み |

開くときにクライアントへ渡す追加の情報は無いので、`MenuType` がある版では、`NetworkHooks` などのローダーの方法は使わない。画面ごとに `MenuType` を 1 つ登録し、その ID で配置を選ぶ。

ソースのフォルダの範囲は、次の境目で切った。Minecraft の境目は公式の対応表とクライアントの JAR（1.14.4 から 26.4.1 まで）で、ローダーの境目は配布 JAR で調べた。71 ターゲットすべてで動かして確かめた。1.16.5 まではクラスの名前が違うので、1.17.1 からとは別のフォルダにした。

| 変わるもの | 境目 |
| --- | --- |
| `MenuType` のコンストラクターに `FeatureFlagSet` が付く | 1.19.4 |
| `PoseStack` から `GuiGraphics` へ。プレイヤーの `level` がメソッドになる | 1.20 |
| 画面の背景を `super.render` が描くようになる（`ScreenBackground` が違いを持つ） | 1.20.2 |
| `ItemRenderer.renderAndDecorateItem` に `PoseStack` が付く（`ScreenItems` が違いを持つ） | 1.19.4 |
| `GuiGraphics.drawString` の戻り値が無くなる。`renderTooltip` が `setTooltipForNextFrame` に替わる | 1.21.6 |
| `GuiGraphicsExtractor` へ替わる | 26.1 |
| `mouseClicked` の引数が、座標と番号から `MouseButtonEvent` に替わる | 1.21.9 |
| `Slot` のコンストラクターに枠の区分が付き、`extractBackground` と `extractLabels` からマウスの位置が、画面から `extractTooltip` が無くなる。画面の種類がレジストリになる | 26.4 |
| 画面の種類の登録が、Forge の `FMLClientSetupEvent` から NeoForge の `RegisterMenuScreensEvent` に替わる | NeoForge 1.20.4。Forge は 26.3 まで変わらない |

1.21.6 から 1.21.8 には、画面を描くクラスを置いていない。ターゲットを足すと、コンパイルが止まって気付ける。

`screen.container` は、全ターゲットで `native`。描画の結果の細かい見た目（影や文字の位置）は、版によって 1 ドットほど違うことがある。

### クライアントから届いた内容の検査

ボタンの通信は、次をすべて共通部で調べる。1 つでも合わなければ捨てる。内容が読めないものだけ CF2301 で警告する。画面を閉じた直後に届くものは、正常でも起きるため。

1. 送ったプレイヤーが、いま CrossForge の画面を開いていて、番号が同じ。
2. ブロックエンティティが、開いたときと同じ種類で、まだそこにある。
3. プレイヤーが、同じワールドで、中心から 8 ブロック以内にいる。版によって違うバニラの距離は使わない。
4. 観戦モードではない。
5. ボタンの番号が、その画面の定義の範囲にある。見本の枠と在庫の一覧は、ボタンのあとの番号を使う。

**続けて押せる数は、1 人につき 1 tick に 4 回まで。** 超えた分は捨てる。人が押せる速さ（多くて 1 tick に 1 回）より十分に多く、改造したクライアントが 1 tick に何千回も処理を走らせるのを止められる。数え直すのは `ScreenSession.serverTick`。枠をクリックした通信でも呼ばれる版があるので、クリックを混ぜればその分だけ増えるが、1 つの通信で走る処理は 4 回を超えない。ボタンはマウスでだけ押せる。キーボードでの移動と読み上げには、版ごとに違うウィジェットの仕組みが要るので、対応していない。

送るのは番号だけで、値は送らない。「量を 100 にする」のような操作は、増やすボタンと減らすボタンにする。改造したクライアントができるのは、画面のボタンを押すことだけになる。

TCK: `tck` では、偽の接続を持つプレイヤーで開き、シフトクリックで両方向に移して合計を比べる。`tckNetwork` では、値とボタンが往復することと、次の 6 つが無視されることを調べる。違う画面の番号、範囲外のボタン、離れた位置、壊れたブロック、閉じたあと、観戦モード。見本の枠は、`tckNetwork` で、置く、空にする、知らない番号、カーソルが減らないこと、シフトクリックで入らないこと、ゲームの枠の数が増えないことを調べる。在庫の一覧は、選ぶ、数を変える、ページを送る、頼むことと、選ぶ前に頼めないこと、画面に無い番号と違う画面の番号が無視されることを調べる。

## 6. 機械のレシピ

### 公開 API

```java
public interface Recipes {                               // ctx.module(Recipes.class)
    Handle<RecipeKind> kind(String path, RecipeKindDef def);
    RecipeKind smelting();                               // バニラのかまどのレシピ
    int burnTime(CrossItemStack stack);                  // かまどで燃える tick 数。燃えなければ 0
    int burnTime(Id item);                               // 1 個で、データの無いスタックとして調べる
}
public final class RecipeKindDef {
    public static RecipeKindDef create();
    public RecipeKindDef items(int maxInputs, int maxOutputs);
    public RecipeKindDef fluids(int maxInputs, int maxOutputs);
    public RecipeKindDef integer(String name, int min, int max, int defaultValue);
}
/** レシピがどこから取り、どこに入れるか。output() の付いた枠とタンクが出力になる。 */
public final class MachineIo {                           // 定数に置いてよい
    public static MachineIo of(SlotsDef... slots);
    public MachineIo tanks(TankDef... tanks);
}
public interface RecipeKind {
    Id id();
    Optional<MachineRecipe> find(CrossBlockEntity be, MachineIo io);
}
/** 見つかったレシピ。処理 1 回の範囲でだけ有効。続きは id() を保存して見分ける。 */
public interface MachineRecipe {
    Id id();
    int duration();                                      // tick
    int integer(String name);
    boolean fits();                                      // 完成品が、確率によらず全部入るか
    boolean finish();                                    // 素材を減らし、完成品を入れる。できなければ何も変えず false
}
```

**`burnTime(Id)`。** `SlotsDef.accept` は ID だけを受け取る。燃えないものがホッパーから燃料の枠に入ると、発電機が詰まるので、ID だけで燃料かを調べられるようにする。

```java
SlotsDef.create("fuel", 1).accept(0, item -> recipes.burnTime(item) > 0);
```

- 共通部だけで書いた。`StackBackend.create(item, 1)` で作り、いまの `burnTime(CrossItemStack)` に渡す。知らない ID と空気は 0。SPI は変わらない。
- 答えは覚えておかない。燃料の時間は、データパックの読み直しで変わる版があるため。`accept` は枠に入れるときだけ呼ばれるので、毎 tick は呼ばれない。
- 画面のクリックで `accept` を調べるのは、サーバーだけ。クライアントの側の枠は何でも受けるので（5 節）、燃えないものをシフトクリックすると、サーバーの返事が届くまでの間だけ、入ったように見える。`tckNetwork` で、石が戻り、石炭が残ることを確かめている（電池の燃料の枠）。
- `burnTime` 自身は、クライアントで聞いても答える。`neoforge-26.2` は一覧をサーバーのオブジェクトが持つので、クライアントでは、接続したサーバーから届いた一覧（`Level#fuelValues`）を使う。Forge 1.21.1 は、接続の途中で届いたタグでは燃料の表を作らないので、前提MODが接続したときに作る（`ForgeHooks.updateBurns`）。ほかのターゲットは、クライアントでも同じ呼び方で分かる。専用サーバーにつないだクライアントでの答えを、`tckNetwork` で確かめている。データパックで変えた燃料の時間がクライアントに届くかは、確かめていない。
- `accept` を渡す定義は、`ctx.module(Recipes.class)` のあとで作る。中が呼ばれるのは、アイテムがそろったあとだけ。
- データで燃える時間の変わるアイテムは、データの無いものとして答える。燃やす前には、いまの `burnTime(CrossItemStack)` で調べる。

### JSON の形

`crossforge/recipes/` に、クラフトのレシピと並べて置く。`type` の名前空間が MOD ID なら、機械のレシピになる。

```json
{
  "type": "mymod:crusher",
  "ingredients": [ { "item": "cf:ores/iron", "count": 1 } ],
  "fluid_ingredients": [ { "fluid": "cf:water", "amount": 100 } ],
  "results": [
    { "item": "mymod:iron_dust", "count": 2 },
    { "item": "mymod:nickel_dust", "count": 1, "chance": 0.1 }
  ],
  "fluid_results": [ { "fluid": "cf:lava", "amount": 50 } ],
  "duration": 200,
  "energy": 20
}
```

- 素材には、アイテム、総称、液体と個数を書ける。並ぶ順は問わない。1 つの枠を 2 つの素材に割り当てることはない。
- **素材の候補。** `item` に配列を書くと、どれか 1 つに当てはまればよい。クラフトの `key` の値と、不定形とかまどのレシピの素材でも同じ。
  - 例: `{ "item": ["cf:ores/iron", "cf:raw_materials/iron"], "count": 1 }`。
  - 生成器は、そのターゲットの対応表で `unsupported` の候補を外す。全部外れたら、ビルドを止める（CF1301。外れた候補の一覧を出す）。書き間違いの ID は、候補が残っていても、いままでどおり CF1301 で止める。`unsupported` と取り違えると、レシピが黙って狭くなるため。
  - 候補は 1 つから 8 つ。同じものは 2 回書けない。1 つだけ残ったら、配列でない形と同じものを書き出す。書き出す形は、下の表のとおり。どの候補も使えないレシピだけを、CF1305 で警告する。
  - 選ぶ順の「素材の種類の数」では、候補がいくつあっても 1 つと数える。1 つの枠が、2 つの素材に使われることもない。
  - ターゲットによってレシピごと省く印は作らない。レシピの一覧がターゲットで変わってしまうため。
  - 対応表の `groups.toml` に `cf:raw_materials/iron`、`cf:raw_materials/gold`、`cf:raw_materials/copper` を足し、1.16.5 以前では `unsupported` にした。タグの名前は、NeoForge 26.2.0.95 と 21.1.268 の配布 JAR で `c:raw_materials/iron` と `c:raw_materials/gold`、Forge 1.19.2、1.19.3、1.19.4 の配布 JAR で `forge:raw_materials/iron` と `forge:raw_materials/gold` と確かめた（どれも `data/<c か forge>/tags/item(s)/` のファイル。中身はそれぞれバニラの原石 1 つ）。Forge 1.20.1（47.4.32）、NeoForge 1.20.1（47.1.106）、NeoForge 1.20.4（20.4.253）も `forge:`。Forge 1.21.1（52.1.22）には `c:` と `forge:` の両方があり、`c:` は `forge:` を含むので、`cf:ores/iron` と違って、特別な列は要らない。Forge 1.17.1 と 1.18 には、原石はあるがタグが無いので、前提MODが足す（[25 章](25-all-versions.md)）。
  | 書き出す先 | 2 つ以上残ったときの形 |
  | --- | --- |
  | 機械のレシピ | `{ "any": [{ "tag": "c:ores/iron" }, { "item": "minecraft:stick" }], "count": 1 }`。データパックでも同じ形で書ける |
  | クラフトとかまど、1.12.2 から 1.21.1 | 素材の配列 |
  | クラフトとかまど、1.21.2 以降 | アイテムだけなら ID の配列。配列にタグを書けなくなったので（`HolderSetCodec`）、タグがあれば NeoForge の `{ "neoforge:ingredient_type": "neoforge:compound", "children": [...] }`（1.21.4、26.2、26.4.1 のソースで確認）。Forge では `{ "type": "forge:compound", "children": [...] }`（26.1 と 26.3 と 26.4.1 のソースで確認。26.4.1 の `tck` で動かした） |
  | 1.12.2 のかまど | `smelting.properties` の素材を、コンマで並べる |

- 2 つのレシピに当てはまるときは、素材の種類が多いもの、同じなら ID の順で先のものを選ぶ。どのターゲットでも同じ結果になる。
- `chance` は 0 より大きく 1 以下。副産物に使う。
- `energy` のような項目は、`integer` で宣言した名前だけを書ける。
- 液体の素材に `"consume": false` を付けると、その量が入っていることだけを求め、減らさない。丸石を作る機械の、水と溶岩に使う。省略すると減らす。
- `ingredients`、`results`、`fluid_ingredients`、`fluid_results` は、要らなければ書かなくてよい。完成品は、アイテムか液体が 1 つは要る。素材が 1 つも無いレシピを書けるのは、`items(0, …)` と `fluids(0, …)` で素材を使わないと決めた種類だけ。集水機に使う。ほかの種類では書き忘れとみなし、誤りにする。
- 液体の素材 1 つは、タンク 1 つから取る。同じ液体を 2 回は書けない。選ぶ順の「素材の種類の数」には、液体も数える。
- 液体の完成品は、`output()` のタンクに入れる。`fits()` は液体も調べる。
- 同じ素材から違うものを作る機械（成岩機の丸石、石、黒曜石）は、種類（`Recipes.kind`）を分け、どれを使うかをボタンで選ばせる。1 つの種類に書くと、ID の順でいつも同じものが選ばれる。

### 仕組み

生成器は、`cf:` の名前をそのターゲットの ID かタグに直し、`data/<MOD ID>/crossforge2_recipe/` に置く。共通部が読み、検査し、素材のアイテムの ID で索引を作る。クライアントには送らない。1.21.2 からはバニラもほとんどのレシピを送らなくなった（[NeoForge の移行資料](https://docs.neoforged.net/primer/docs/1.21.2)）ので、送る前提で作らない。

backend がするのは次の 2 つだけ。

- データパックの読み直しのたびに、ファイルの名前と内容の一覧を `CrossForgeRuntime.reloadRecipes` に渡す。MOD の JAR の中のファイルか、データパックのファイルかも伝える。
- SPI の `RecipeBackend` を実装する。

```java
public interface RecipeBackend {
    Optional<Smelting> smelting(CrossWorld world, CrossItemStack input);
    int burnTime(CrossItemStack stack);
    Set<Id> itemsInTag(Id tag);                          // reloadRecipes の中でだけ呼ばれる
    record Smelting(Id id, CrossItemStack result, int duration) {}
}
public record RecipeFile(Id id, boolean fromMod, byte[] content) {}
```

**JSON は共通部が自分で読む**（`JsonText`、約 170 行）。backend が Gson で読んで中立の木に直す案は採らない。Gson の版はゲームごとに違い、コメントや引用符の無い文字列のような緩い書き方も受け付ける。71 のターゲットで同じファイルが同じ結果になり、大きさと深さの検査と、行番号の付いた説明が 1 か所で済むほうを選んだ。共通部に外部のライブラリは足さない。

**総称は、読み直すときにアイテムの ID の集まりに直す**（`itemsInTag`）。タグの中身はデータパックで変わるので、読み直すたびに聞き直す。照合のたびに「このスタックはタグに入っているか」を聞く形にすると、ID での索引を作れず、backend を呼ぶ回数も増える。

**1.12.2 のメタデータと鉱石辞書は、ID の形で書く。** 1.12.2 では、メタデータで種類が分かれているアイテムを、登録名だけでは区別できない。鉱石辞書の名前は大文字を含み、名前空間も無い。次の形に直すと、JSON の形も、共通部の索引も、公開 API も、ほかのターゲットと同じままで済む。

| もの | 書き方 | 例 |
| --- | --- | --- |
| 種類の分かれているアイテム | 登録名のあとに `/` とメタデータ値。0 なら付けない | `minecraft:planks/2`（シラカバの板材）、`minecraft:planks`（オーク） |
| 鉱石辞書の名前 | 名前空間 `ore` と、小文字にした名前。照合では大文字と小文字を区別しない | `ore:oreiron`（`oreIron`） |

- 1.12.2 の `CrossItemStack.itemId()` も同じ形を返す。API 1 は登録名だけを返していた。道具の耐久の減りもメタデータ値なので、種類の分かれていないアイテムには付けない。
- `"data": 2` のような項目を足す案は採らない。公開 API の `Id` を受け取るすべての場所（`accept`、`create`、レシピの索引）にも、1.12.2 だけの値を別に渡すことになり、2.0 で固定したあとに引数は足せない。
- `<登録名>/<数字>` という登録名のアイテムとも取り違えないように、ID からアイテムを探すときは、登録名そのものを先に探す。
- 小文字にすると同じになる鉱石辞書の名前（`oreIron` と `oreiron`）は区別しない。

**`reloadRecipes` を呼ぶ時期**は、タグの中身と、アイテムごとの重ねられる数の両方が、読み込んだばかりのデータパックのものに替わったあと。レシピを読み込む処理（リスナー）の中では、どちらもまだ古い。リスナーではファイルを集めるだけにし、次のイベントで渡す。

| ターゲット | 渡すイベント | 確認 |
| --- | --- | --- |
| 1.13.2 から 1.15.2 | イベントは無い。バニラの処理のあとに足した読み直しの処理の、反映の段で渡す。タグの処理が先に反映を終えている | [25 章](25-all-versions.md)の「1.16.5 より前の Forge の実装」 |
| 1.16.1 から 1.16.5 | `TagsUpdatedEvent`。クライアントにタグが届いたときにも起き、どちらかを答えるメソッドは無い。`AddReloadListenerEvent` で受け取った `DataPackRegistries` のタグと同じ実体かで見分ける | 適合性テストで確認 |
| 1.17.1 から 1.18.1 | `TagsUpdatedEvent`。どちらかを答えるメソッドは無いので、1.16.1 からと同じく、`ServerResources` のタグと同じ実体かで見分ける | 適合性テストで確認 |
| 1.18.2 から 1.20.1、1.20.4（NeoForge）、1.21.1（Forge と NeoForge） | `TagsUpdatedEvent`（サーバーの読み込みのとき） | 適合性テストで確認 |
| 1.12.2 | `FMLLoadCompleteEvent`（ゲームの起動のとき）。鉱石辞書への登録が終わったあと | 適合性テストで確認 |
| 26.2、26.4.1（NeoForge） | `DefaultDataComponentsBoundEvent`（サーバーの読み込みのとき）。`TagsUpdatedEvent` の時点では、重ねられる数がまだ決まっていない | 適合性テストで確認 |
| Forge 26.4.1 | 始まりは `ServerAboutToStartEvent`、`/reload` は相手を決めずに出る `OnDatapackSyncEvent`。Forge はサーバーが読み込んだときに `TagsUpdatedEvent` を出さない（出すのはクライアントだけ） | 配布 JAR のクラスで確認。適合性テストで確認 |

ワールドを開くときは、サーバーが動き出す前に呼ばれる。シングルプレイでは、クライアントのスレッドになる。

**MOD の JAR のレシピが誤っているとき**の扱いは、2 つに分かれる。

- ワールドを開くときは、例外を投げて止める。専用サーバーは、CF2401 と対処をログに出して終わる。1.12.2 では、ゲームの起動のときに止まる。
- `/reload` のときは、エラーをログに出し、前のレシピを使い続ける。ここで例外を投げると、ゲームの読み直しが半分で終わり、新しいタグとバニラのレシピがクライアントに届かない。

**MOD の JAR のファイルか**は、`Resource#sourcePackId` で見分ける。次の境目は、配布 JAR の `ResourcePackLoader` で調べた。

| 版 | MOD の JAR の名前 | ワールドのデータパックの名前 |
| --- | --- | --- |
| Forge 1.13.2 から 1.20.4、NeoForge 1.20.1 | JAR のファイル名（1.16.5 までは `IResource#getSourceName`、1.18.2 までは `Resource#getSourceName`） | .zip かフォルダの名前がもとになる |
| NeoForge 1.20.2 と 1.20.3 | JAR のファイル名 | 未確認 |
| NeoForge 1.20.4 | `mod:<MOD ID>` | `file/` で始まる |
| Forge 1.20.6 以降 | `mod:<MOD ID>` | `file/` で始まる |
| NeoForge 1.20.6 以降 | `mod/` で始まる | `file/` で始まる |

| 世代 | 読み込み | かまどのレシピ | 確認 |
| --- | --- | --- | --- |
| 1.12.2 | 前提MODが、MOD の JAR から起動時に 1 度だけ読む（`FMLLoadCompleteEvent`） | `FurnaceRecipes#getSmeltingResult`。時間は無いので 200 とする。レシピの ID は、結果のアイテムから作る | 済み |
| 1.13.2 から 1.15.2 | `AddReloadListenerEvent` が無い。サーバーの起動時（`FMLServerAboutToStartEvent`）に、読み直しの処理へ直接足す | `RecipeManager#getRecipe` に `IInventory` を渡す | [25 章](25-all-versions.md)の「1.16.5 より前の Forge の実装」 |
| 1.16.1 から 1.16.5 | `AddReloadListenerEvent`。`listResources` の条件にはファイル名だけが渡る | `RecipeManager#getRecipeFor` に `Inventory` を渡す | 1.16.5 で済み。ほかは 25 章 |
| 1.17.1 から 1.18.2 | 1.16.1 からと同じ | `RecipeManager#getRecipeFor` に `Container` を渡す | 済み |
| Forge 1.19 以降、NeoForge 1.21.3 まで | `AddReloadListenerEvent` | `RecipeManager#getRecipeFor`。渡す型は、1.20.6 までは `Container`、1.21 からは `SingleRecipeInput` | 1.19 から 1.20.1、1.20.4（NeoForge）、1.21.1 で済み。ほかはクラスで確認 |
| NeoForge 1.21.4 以降 | `AddServerReloadListenersEvent` | 同じ。レシピは 1.21.2 から `recipeAccess()` で探し、`assemble` の引数は 26.1 で 1 つになる | 1.21.11、26.2、26.4.1 で済み。ほかはクラスで確認 |
| Forge 26.4.1 | `AddReloadListenerEvent` | NeoForge 26.1 以降と同じ | 済み |

| Capability | 1.12.2 | ほか |
| --- | --- | --- |
| `recipe.machine` | emulated | emulated |
| `recipe.machine.datapack`（ワールドのデータパックで変えられる） | unsupported | native |
| `recipe.smelting` | native | native |

代わりに失うものは、バニラのレシピの一覧に出ないこと。レシピを表示する MOD（JEI など）との連携は、相手の MOD の API が版ごとに違うので、ターゲット固有実装（[14 章](14-target-specific-code.md)）ができてから考える。

### 検査と TCK

- ビルド時（CF1303）: 形、個数、確率、知らない ID。種類の名前と上限は Java にあるので、ビルドでは分からない。
- 読み込み時: 種類が登録されているか、素材と完成品の数、`integer` の範囲、完成品が 1 つの枠に収まるか。MOD の JAR の中のレシピなら起動を止める。データパックのレシピなら、そのレシピだけを捨てて警告する。サーバーの管理者の書き間違いで、ワールドを開けなくしないため。
- 1 つのファイルは 64 KiB まで。入れ子の深さは 16 まで。
- 保存した `recipe` の ID が無くなっていれば、進み具合を 0 に戻す。素材は、完成のときまで減らさない。
- TCK: 素材を減らして完成品が入る。出力が満杯なら止まり、空けると続く。総称の素材が合う。優先順位が全ターゲットで同じ。データパックで上書きして読み直すと変わる（1.12.2 を除く）。確率は、決めた乱数の種で同じ列になる。

## 7. 鉱石、タグ、ドロップ、ワールドの情報

### 鉱石の生成

Java の API は作らない。`crossforge/ores/<名前>.json` に書く。

```json
{ "type": "crossforge:blob", "block": "mymod:tin_ore",
  "size": 8, "count": 10, "min_y": 0, "max_y": 63 }
```

```json
{ "type": "crossforge:vein", "spacing": 48, "chance": 0.4, "radius": 12, "thickness": 6,
  "density": 0.3, "min_y": 10, "max_y": 60,
  "blocks": [ { "block": "mymod:tin_ore", "weight": 5 }, { "block": "mymod:zinc_ore", "weight": 2 } ] }
```

- 置き換えるのは、オーバーワールドの石だけ。深層岩の鉱石は作らない。高さは、どの版にも石がある 0 から 127 の範囲で書く。
- **チャンクの外に書かない。** 塊と鉱脈の位置を、ワールドの種と格子の番号から計算し、いま作っているチャンクに重なる部分だけを書く。隣のチャンクを先に作らせる不具合（1.12.2 の連鎖した生成）と、現代版の書き込み範囲の制限の両方を避けられる。大きな鉱脈も、チャンクごとに同じ計算をすれば継ぎ目なくつながる。
- 鉱脈は、1 辺が `spacing` の正方形の区画ごとに、`chance` の割合で 1 つできる。形は、半径 `radius`、厚さ `thickness` の平たい円盤（だ円体）で、中の石を `density` の割合で鉱石に替える。種類は 1 つの石ごとに `weight` で選ぶ。`min_y` と `max_y` からはみ出さない。
- 鉱脈の値の範囲は、`spacing` が 16 から 1,024、`radius` と `thickness` が 1 から 32、`chance` と `density` が 0.000001 から 1、`blocks` が 16 個まで、`weight` が 1 から 1,000。外れるとビルドを止める（CF1303）。小数は生成器が 100 万分のいくつかの整数に直すので、ランタイムは整数だけで計算する。
- 位置の計算は、どのターゲットでも同じになる。石の形はバージョンで違うので、残る鉱石の数までは同じにならない。

```java
/** backend が実装し、CrossForgeRuntime.generateOres(ChunkWriter, 種, チャンクX, チャンクZ) に渡す。 */
public interface ChunkWriter {
    boolean isStone(int x, int y, int z);
    void set(int x, int y, int z, CrossBlockState state);
}
```

鉱脈を足しても、backend がすることは変わらない。塊と同じ `generateOres` の中で書く。

| 世代 | 呼び出し方 | 確認 |
| --- | --- | --- |
| 1.12.2 | `GameRegistry.registerWorldGenerator` | コンパイルまで |
| 1.13.2 から 1.16.1 | 地物を 1 つ作り、`FMLCommonSetupEvent` で、地下の鉱石の段としてすべてのバイオームに直接足す | [25 章](25-all-versions.md)の「1.16.5 より前の Forge の実装」 |
| 1.16.2 | `ChunkEvent.Load` で、でき上がったばかりのチャンクに書く | 同じ節 |
| 1.16.3 から 1.18.2 | 地物を 1 つ登録し、`BiomeLoadingEvent` で足す | 1.16.5 と、1.17.1 から 1.18.2 は動作まで済み。ほかはクラスで確認 |
| 1.19 から 26.2 | 地物を 1 つ登録し、`forge:add_features`、NeoForge では `neoforge:add_features` のバイオームの変更で足す | 1.19 から 1.20、1.21.1、1.21.11、26.2 は動作まで済み |
| 26.3 以降 | 上と同じ。`Feature` がインターフェースになり、登録するのは種類（コーデック）になる。地物の JSON は `worldgen/feature/` に置く | 26.4.1（Forge と NeoForge）は動作まで済み |

`worldgen.ore` は、全ターゲットで `adapted`。バニラの鉱石の仕組みを使わないので、データパックから量を変えられない。変える手段が要るかは「未決定のもの」に置く。

### タグと鉱石辞書

```java
public final class ItemDef  { public ItemDef tags(String... tags); }    // 追加分。例: tags("cf:ingots/tin")
public final class BlockDef { public BlockDef tags(String... tags); }   // 追加分。アイテムにも付く
```

- 名前は、レシピと同じ `cf:` の総称で書く。対応表に無い材料の名前も使えるように、初めの部分（`ingots`、`dusts`、`plates` など）だけを `groups.toml` に載せ、残りは規則で直す。
- `cf:ingots/tin` は、NeoForge 1.21.1 以降で `c:ingots/tin`、Forge 1.19 で `forge:ingots/tin`、1.12.2 の鉱石辞書で `ingotTin` になる。`c:` に変わるのは NeoForge 1.20.5 から。Forge は最新版まで `forge:` を持ち、1.21.1 からは `c:` もある（クラスで確認）。
- 現代版では、いまの `BlockDataPack` がタグのファイルも作る。1.12.2 では `OreDictionary.registerOre` を呼ぶ。`registry.tag` は `adapted`。
- レシピの素材にも、同じ規則で、表に無い材料を書けるようにする。書き間違いを見つけられなくなるので、どの MOD も付けていない総称は警告する（CF1305）。

### クラフトとかまどのレシピ

中立形式に `crossforge:shapeless` と `crossforge:smelting` を足す。1.12.2 のかまどには JSON が無いので、前提MODが一覧を読んで `GameRegistry.addSmelting` を呼ぶ。「使うと耐久が減り、手元に残る道具」のために、`ItemDef.damagedByCrafting()` を足した。

代表の 11 ターゲットのソースを読んで、すべて公開 API だけで作れることを確かめた（2026-12-25）。どのローダーも、スタックを受け取って残り物を返すメソッドを `Item` に足していて、`CrossForgeItem` が上書きするだけで済む。共通部にも SPI にも足すものは無い。backend は `ItemDef.isDamagedByCrafting()` を読む。

| ターゲット | 上書きするもの | 確認 |
| --- | --- | --- |
| Forge 1.12.2 から 1.18.2 | `boolean hasContainerItem(ItemStack)` と `ItemStack getContainerItem(ItemStack)` | 1.12.2、1.16.5、1.17.1、1.18.2 |
| Forge 1.19 から 1.21.1、NeoForge 1.20.1 から 1.21.1 | `boolean hasCraftingRemainingItem(ItemStack)` と `ItemStack getCraftingRemainingItem(ItemStack)` | 1.19、1.19.2、1.20.1、1.20.4、1.20.6、1.21.1 |
| 1.21.2 から 1.21.11 | `ItemStack getCraftingRemainder(ItemStack)`。空なら残らない。`has` の側は無くなった | Forge 1.21.11、NeoForge 1.21.4、1.21.11 |
| Forge 26.1 以降 | `ItemStackTemplate getCraftingRemainder(ItemStack)`。残らなければ null | 26.2、26.4.1 |
| NeoForge 26.1 以降 | `ItemStackTemplate getCraftingRemainder(ItemInstance)`。残らなければ null。渡されるのは `ItemStack` とは限らない | 26.2、26.4.1 |

- 返すのは、耐久の減りを 1 増やした 1 個の写し。減りが最大の耐久に届くなら、空（26.1 からは null）を返す。エンチャントや名前は残す。渡されたスタックは変えない。同じ素材で何度も呼ばれるため。
- 呼ぶのは `Recipe`（1.12.2 は `IRecipe`、1.21.2 からは `CraftingRecipe`）の `getRemainingItems` の既定の実装。クラフト台、持ち物の 2 × 2、1.21 からの自動クラフターと、CrossForge の生成器が作るレシピ（中身はバニラの定形と不定形）のどれもここを通る。`getRemainingItems` を上書きしない、ほかの MOD のレシピでも動く。
- 機械のレシピは、いまのとおり素材を個数だけ減らす。残り物は返さない。
- 1.12.2 のレシピの素材は、減っている道具にも合うように、生成器が `data` に 32767 を書いている。鉱石辞書に登録するときも、耐久のあるアイテムは `OreDictionary.WILDCARD_VALUE` で登録する。
- **2 つを合わせる修理（`RepairItemRecipe`）で増やさない。** このレシピも既定の `getRemainingItems` を使うので、直した 1 個に加えて、合わせた 2 個も残ってしまう。バニラの道具は残り物が無いので、起きない。次のどれかで、修理そのものを止める。

| ターゲット | 修理の止め方 |
| --- | --- |
| Forge 1.12.2 | `Item.setNoRepair()` |
| Forge 1.13.2 から 1.16.1 | `Item.isDamageable()` を上書きし、false を返す。1.13.2 のレシピは `isRepairable` を見ず、1.14.2 の `isRepairable` は引数の形が違う。どの版でも、耐久は `getMaxDamage` で決まるので変わらない |
| Forge 1.16.2 から 1.20.4、NeoForge 1.20.1 から 1.21.1 | `Item.isRepairable(ItemStack)` を上書き。`Item.Properties.setNoRepair()` でも同じ |
| NeoForge 1.21.2 から 1.21.11 | `Item.isCombineRepairable(ItemStack)` を上書き。1.21.3 までの名前は `isRepairable` |
| NeoForge 26.1 以降 | `Item.Properties.setNoCombineRepair()`。26.1 から 26.4.1 の 7 つの版で確認 |
| Forge 1.20.6 以降 | 止める設定が無い（1.20.6、1.21.1、1.21.11、26.1 から 26.4.1 で確認）。`RepairItemRecipe` を継承し、`matches` で、どちらかが `isDamagedByCrafting()` のアイテムなら false を返すレシピを作る。前提MODのデータパックの `data/minecraft/recipe/repair_item.json`（1.20.6 は `recipes/`） で、バニラのものと差し替える。ほかの道具の修理は変わらない |

検査: 耐久 3 の道具を 3 回クラフトに使い、2 回目まで残り、3 回目で無くなる。減りが 1 のものを使える。完成品は毎回できる。同じ道具を 2 つ並べても、何もできない。道具のほかの素材は 1 個ずつ減る。

### ドロップ

- ブロックは、いままでどおり自分を 1 個落とす。ドロップの設定は、使う MOD が無いので足さない。
- ブロックエンティティの中身と `keptOnItem()` は、2 節のとおり。

### ワールドの情報と永続データ

```java
public interface CrossWorld {                            // 追加分
    int redstonePower(BlockPosition pos);                // 受けている強さ。0 から 15
    long gameTime();
    long dayTime();
    boolean canSeeSky(BlockPosition pos);
    long seed();                                         // ワールドの種。サーバー側だけ
    boolean isRaining();                                 // 雨か雷雨。場所によらない
    boolean breakBlock(BlockPosition pos);               // 壊してドロップを出す。壊せなければ false
    boolean placeFluid(BlockPosition pos, Id fluid);     // 水源か溶岩源を置く。置けなければ false
    boolean removeFluid(BlockPosition pos);              // 水か溶岩を取り除く。無ければ false
    boolean grow(BlockPosition pos);                     // 骨粉と同じ効果。効かなければ false
}
public interface WorldData {                             // ctx.module(WorldData.class)
    <T> OwnerData<T> perOwner(String path, DataType<T> type, T defaultValue);
}
public interface OwnerData<T> {
    Id id();
    T get(CrossWorld world, UUID owner);                 // 持ち主がいなくても読める
    void set(CrossWorld world, UUID owner, T value);     // サーバー側だけ
}
```

- 面を指定する `redstonePower` は、面ごとに信号を出し入れする線に要る。6 面の最大では、自分が信号を出している面のダストの強さまで拾う。
- `seed`、`isRaining`、`breakBlock` は、あとから足した。`seed` はクライアント側で呼べば例外にする。`breakBlock` は、鉄のツルハシで壊したのと同じドロップを出し、読み込まれていない所と、空気、液体、岩盤では false。経験値は、出し方が版とローダーで違うので出さない。
- `gameTime` は、[42 章](42-values-and-chunk-data.md) で作った。ほかに、チャンクごとの値 `WorldData.perChunk` もそこで足した。同じ保存に入る。
- `dayTime` は、どの次元でもオーバーワールドの時刻。24,000 では割らないので、日数も分かる。
- `canSeeSky` と `isRaining` は、昼と夜の無い次元（ネザーとエンドなど）では必ず false。決めておかないと、ゲームの答えが版で変わる。1.12.2 のネザーは天井の上で空が見え、1.21.11 からのエンドは空の光を持つ。雨の間に作られたネザーが、雨のままになる版もある。
- これらは `CrossWorld` に既定の実装の無いメソッドとして足した。`CrossWorld` は backend が直接実装するので、共通部には答えようが無い。例外を投げる既定の実装を置くと、書き忘れがコンパイルで見つからない。

| 世代 | 時刻 | 昼と夜のある次元か | 空が見えるか（先に、読み込まれているかを調べる） | 雨 | 種 | 確認 |
| --- | --- | --- | --- | --- | --- | --- |
| 1.12.2 | `World#getWorldTime`（`func_72820_D`） | `WorldProvider#isSurfaceWorld`（`func_76569_d`） | `World#canSeeSky`（`func_175678_i`）。高さの表で答える | `isRaining`（`func_72896_J`） | `getSeed`（`func_72905_C`） | ソース |
| 1.13.2 から 1.15.2 | `World#getDayTime` | `Dimension#isSurfaceWorld` | `World#canSeeSky`。1.14.2 から 1.14.4 は `func_217337_f`。1.14 からは空の光が最大か | 同じ | `World#getSeed` | 1.13.2、1.14.3、1.15.2 はソース、ほかはコンパイル |
| 1.16.1 から 1.16.5 | `World#getDayTime`（`func_72820_D`） | `DimensionType` の空の光（`func_218272_d`）があり、決まった時刻（`func_241514_p_`）が無い | `canSeeSky`（`func_226660_f_`）。空の光が最大か | 同じ | `ServerWorld#getSeed` | 1.16.1 と 1.16.5 はソース |
| 1.17.1 から 1.21.11 | `Level#getDayTime` | `hasSkyLight()` があり、`hasFixedTime()` が無い | `canSeeSky` | `isRaining` | `ServerLevel#getSeed` | 1.20.4、1.21.1、1.21.11 はソース |
| 26.1 以降 | `Level#getOverworldClockTime`。`getDayTime` は無くなった | 同じ | 同じ | 同じ | 同じ | 26.2 と 26.4.1 のソース |

| 世代 | `breakBlock` の落とすもの | 壊す |
| --- | --- | --- |
| 1.12.2 | `ForgeHooks.canHarvestBlock` からプレイヤーを除いた判定に鉄のツルハシを渡し、使えるなら `Block#dropBlockAsItem`（`func_176226_b`、幸運 0） | `World#destroyBlock`（`func_175655_b`）にドロップ無しを渡す |
| 1.13.2 | 材質に道具が要らないか、鉄のツルハシの `canHarvestBlock` が真なら、`IBlockState#dropBlockAsItem`（幸運 0） | 同じ |
| 1.14.2 以降 | `Block.getDrops`（1.14.2 から 1.16.5 は `func_220077_a`、1.17.1 から 1.20.1 の実行時の名前は `m_49874_`）に鉄のツルハシを渡し、1 つずつ `Block.popResource`（`func_180635_a`、`m_49840_`）。`dropResources` は経験値も出す版があるので使わない | `Level#destroyBlock(pos, false)` |

- 道具が足りるかは、`getDrops` の表に無い。1.16.1 以降は、先に `requiresCorrectToolForDrops` と、鉄のツルハシの `isCorrectToolForDrops` を見る。見ないと、鉄のツルハシで黒曜石が落ちる。1.14.2 から 1.15.2 は、材質の `isToolNotRequired` を代わりに見る。1.12.2 で `canToolHarvestBlock` だけを見ると、土のように道具の要らないブロックで false になり、何も落ちない。足りなくても、ブロックは壊れ、`breakBlock` は true を返す。
- 壊した人は渡さない。1.14.4 までの `Block.getDrops` は、壊した人が `null` だと `NullPointerException` で止まる（1.15 からは受け付ける）。1.14.2 から 1.15.2 は、壊した人を入れない `LootContext.Builder` を作って渡す。
- 1.12.2 のネザーの雨は検査していない。`isRaining` は、昼と夜の無い次元で必ず false を返すが、`tck` のネザーでは、この判定が無くても雨にならない。
- 壊せるかは、硬さ（`getDestroySpeed`、1.12.2 は `getBlockHardness`）が 0 以上かで決める。落とすものは、壊す前に求める。ブロックエンティティを読む表があるため。中のアイテムは、ブロックの側が壊れたときに自分で落とす。
- **`placeFluid` と `removeFluid` を別に作る理由。** `setBlockState` と `vanillaBlock` では、次の 4 つが書けない。道具や設備で、水と溶岩を置いたり消したりするのに使う。
  - 1.12.2 には、止まった水（`water`）と流れる水（`flowing_water`）の 2 つのブロックがある。バケツは後者を置く。前者を置くと、隣が変わるまで流れ出さない見込み（実装のときに確かめる）。
  - 水が蒸発する次元では、置かずに false を返す。
  - 1.13 からの、水を含むブロック（フェンスなど）では、ブロックを残したまま、水だけを入れて取り除く。
  - 草や雪のように、置き換えてよいブロックかどうかを、共通コードは知らない。溶岩が草を消すような、バケツと同じ決まりを backend に任せる。
- どちらもサーバー側だけで、読み込まれていない場所では false。使えるのは水と溶岩。`removeFluid` は、源も流れも取り除く。だれが置いたかは知らないので、MOD が先に `CrossPlayer.mayEdit` を調べる。
- `grow` は、仮の決定。サーバー側だけで、骨粉と同じ効果が出たら true を返す。効かない、育ちきった、読み込まれていないときは false で、何も変えない。骨粉のアイテムは要らず、減らず、粒子と音も出さない。伸びる量はバニラの乱数のまま。草の上の花のように、隣に生えるものもバニラのとおり。
- `WorldData` を、サーバーのスレッドの外か、クライアント側から使ったら、例外にする。黙って受けると、同時に引いたときに量が増える。
- `WorldData` は、オーバーワールドに `crossforge2:owners` の 1 つとして保存する。どのターゲットでも `native`。保存の形は次のとおりで、リリースしたあとは変えない。

```text
crossforge2_owners（26.1 からは crossforge2:owners。1 つのワールドに 1 つ）: {
  "mymod:points": { "00000000-0000-0000-0000-000000000001": 1000, ... },
  ...
}
```

  - 値の書き方は、2 節の「保存の形」の `data` と同じ。ゲームが付ける版の番号と `data` の囲みは、上の外側にある。
  - 読めない値は、その 1 つだけを捨て、CF2402 で知らせる。登録していない ID（外した MOD）の中身は、そのまま書き戻す。
  - 1.12.2 から 1.16.5 までは `WorldSavedData`、1.17 からは `SavedData`。
- 生き物、プレイヤーの体力と効果、テレポート、粒子は、この章では扱わない。第 3 段の前に、別の章で決める。
- その章は [28 章](28-entities-and-rendering.md)。光線の描画もそこで決めた。画像の色付けは入れない。色の付いた画像を、MOD の側で用意する。

検査: 鉱石の JSON は、大きさ、回数、間隔、高さ、重さに上限を付け、ビルド時に CF1303 で止める。`spacing` は 16 以上にする。小さいと、1 つのチャンクで計算する鉱脈が増えすぎるため。

TCK: 固定した種で 64 チャンクを作り、塊の数が範囲に入る。鉱脈がチャンクの境目で切れず、中身が決めた鉱石だけで、数が範囲に入る。付けたタグが、ほかの MOD から見える。持ち主のデータが再起動後に残る。

1.12.2 の連鎖した生成は、`tck` では確かめられない。平らな世界で動き、警告が出ないため。普通の地形で動かす `tckSoak`（[16 章](16-testing.md) の「長い運転」）で、警告がログに無いことを見る。

## 8. 複数ブロックの構造

共通コードだけで書ける。backend に要るのは、1 節の `CrossWorld.blockState` だけ。形の回転、部品の数、繰り返し、つながりの判定は、すべて共通部の `structures` に置く。SPI は増えない。

```java
public final class BlockMatch {
    public static BlockMatch block(Handle<CrossBlock> block);      // vanillaBlock の結果も渡せる
    public static BlockMatch air();
    public static BlockMatch any();
    public static BlockMatch where(Predicate<CrossBlockState> test);
    public BlockMatch or(BlockMatch other);
}
public final class StructurePattern {                    // 作ったあとは変わらない
    public static Builder create();
    public StructureResult check(CrossWorld world, BlockPosition controller, Direction front);

    public static final class Builder {
        public Builder layer(String... rows);            // 下の段から。行は正面から奥へ。正面が北なら、列は西から東
        public Builder repeat(int min, int max);         // 直前の段を繰り返す。1 つの形に 1 回
        public Builder where(char symbol, BlockMatch match);
        public Builder count(BlockMatch match, int min, int max);
        public StructurePattern controller(char symbol); // 完成
    }
}
public record StructureResult(Status status, Optional<BlockPosition> mismatch,
                              Map<Character, List<BlockPosition>> positions) {
    public enum Status { FORMED, BROKEN, UNKNOWN }
}
```

- **`UNKNOWN` を分ける。** 一部のチャンクが読み込まれていないと、壊れたとは言えない。前の結果を保って待つ。これを `BROKEN` にすると、端で半分だけ読み込まれた高炉が、入り直すたびに進みを失う。
- **違うブロックが 1 つでもあれば `BROKEN`。** 読み込まれていない所が同時にあっても、組み上がっていないことは決まっているため。順に調べて、先に読み込まれていない所に当たっても、残りを調べ終わるまで `UNKNOWN` にしない。段階のある設備は、これで「段階 4 ではないが 3 ではある」を決められる。
- **段階のある設備は、段階ごとに 1 つずつ作る。** 上の段階の図は、下の段階を含めて書く。数を数えたい部品は、`positions` の座標を `blockState` で読む。段階を扱う API は足さない。
- **MOD の単体テスト。** `runtime-common` のテストの中の `FakeGame` を、手元の `mods/` の MOD のテストから使える。`FakeGame.start(MOD ID, MOD)` で登録まで済ませ、`put` で地形を置き、`world` を `check` に渡す。使い方は [16 章](16-testing.md)。配布物には入れていないので、外の MOD からはまだ使えない。
- **`mismatch` で場所を返す。** 「ここが違う」と画面に出せる。
- **調べる時期。** 使う前と、20 tick ごとに調べる。1 回に調べるのは 4,096 ブロックまで。バニラやほかの MOD のブロックが変わったことは、離れた場所には知らされないため。
- **部品の扱い。** 搬入口は、それぞれ自分のブロックエンティティを持つ。制御ブロックが `positions` の座標から `at` で取り、在庫を使う。1 つの部品を 2 つの設備が使わないよう、部品の `DataField` に制御ブロックの座標を書いておく。
- **見た目。** 完成したら、`setState` で各ブロックの状態を変える。1 つの大きなモデルに替える描画は入れない。

検査: `controller` が無い、2 つある、知らない記号、行の長さの違いは、作ったときに例外にする。リリース前に気付けるため。

TCK: 判定は、偽のワールドで単体テストする。4 方向、鏡写し（合わない）、部品の不足と超過、繰り返しの最小と最大、読み込まれていないチャンク。ターゲットごとの `tck` では、小さな 3 × 3 × 3 を 1 つ組み、1 つ壊して崩れることだけを見る。

## 小さな電気炉

共通コードの全体。`ElectricFurnaceTest` が同じコードを動かしている。このほかに、2 種類のモデル、blockstate、翻訳、レシピの JSON を置く。

```java
public final class ElectricFurnaceMod implements ModInitializer {
    private static final BlockProperty<Direction> FACING = BlockProperty.horizontal("facing");
    private static final BlockProperty<Boolean> ACTIVE = BlockProperty.bool("active");

    /** 枠 0 が素材、枠 1 が完成品。正面からは出し入れできない。 */
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 2)
            .output(1)
            .connect((be, side) -> side == be.state().get(FACING) ? PortMode.NONE : PortMode.BOTH);
    private static final EnergyDef ENERGY = EnergyDef.create("energy", 10_000)
            .maxInsert(200)
            .connect((be, side) -> side == be.state().get(FACING) ? PortMode.NONE : PortMode.INSERT);
    private static final DataField<Integer> PROGRESS = DataField.of("progress", DataType.INT, 0).validIf(n -> n >= 0);
    private static final DataField<Integer> DURATION = DataField.of("duration", DataType.INT, 0).validIf(n -> n >= 0);
    private static final DataField<String> RECIPE = DataField.of("recipe", DataType.STRING, "");
    private static final MachineIo IO = MachineIo.of(SLOTS);
    private static final int VANILLA_COST = 20;

    private Handle<RecipeKind> kind;
    private RecipeKind smelting;
    private Handle<CrossScreen> screen;

    @Override
    public void onInitialize(ModContext ctx) {
        Recipes recipes = ctx.module(Recipes.class);
        kind = recipes.kind("electric_smelting", RecipeKindDef.create().items(1, 1).integer("energy", 1, 1000, VANILLA_COST));
        smelting = recipes.smelting();

        Handle<CrossBlock> block = ctx.module(Registrar.class).block("electric_furnace", BlockDef.create(BlockMaterial.METAL)
                .strength(3.5f, 6.0f)
                .creativeTab(CreativeTab.FUNCTIONAL_BLOCKS)
                .facing(FACING, Placement.TOWARD_PLAYER)
                .property(ACTIVE)
                .onUse(use -> {
                    if (!use.isClientWorld()) screen.get().open(use.player(), use.position());
                    return UseResult.SUCCESS;
                }));

        Handle<CrossBlockEntityType> furnace = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create()
                .items(SLOTS)
                .energy(ENERGY)
                .data(PROGRESS, DURATION, RECIPE)
                .onServerTick(this::tick));

        screen = ctx.module(Screens.class).screen(furnace, ScreenDef.create(176, 166)
                .energyBar(8, 17, ENERGY)
                .slot(SLOTS, 0, 56, 35)
                .arrow(79, 34, be -> be.get(PROGRESS), be -> be.get(DURATION))
                .slot(SLOTS, 1, 116, 35)
                .playerInventory(8, 84));
    }

    private void tick(CrossBlockEntity be) {
        // 先に MOD のレシピ、無ければバニラのかまどのレシピを使う
        MachineRecipe own = kind.get().find(be, IO).orElse(null);
        MachineRecipe recipe = own != null ? own : smelting.find(be, IO).orElse(null);
        if (recipe == null || !recipe.fits()) {
            be.set(PROGRESS, 0);
            be.setState(ACTIVE, false);
            return;
        }
        if (!recipe.id().toString().equals(be.get(RECIPE))) {
            be.set(RECIPE, recipe.id().toString());
            be.set(PROGRESS, 0);
        }
        be.set(DURATION, recipe.duration());
        // 電気が足りない間は、進みを保ったまま止まる
        if (!be.energy(ENERGY).consume(own != null ? own.integer("energy") : VANILLA_COST)) {
            be.setState(ACTIVE, false);
            return;
        }
        be.setState(ACTIVE, true);
        be.set(PROGRESS, be.get(PROGRESS) + 1);
        if (be.get(PROGRESS) >= recipe.duration() && recipe.finish()) {
            be.set(PROGRESS, 0);
        }
    }
}
```

### 足りているかの確認

| 電気炉に要ること | 使った API | 足りるか |
| --- | --- | --- |
| 向きと動作中の状態、置いたときの向き | `BlockProperty`、`facing`、`property` | 足りる。組み合わせは 8 通りで、1.12.2 のメタデータに収まる |
| 中身と進みの保存 | `SlotsDef`、`EnergyDef`、`DataField` | 足りる。保存のコードを MOD は書かない |
| 電線、ホッパー、パイプとの接続 | `connect` | 足りる |
| 画面と同期 | `ScreenDef` | 足りる。素材の枠には、レシピの無いアイテムも入る。止めるなら `accept` を付ける。最大値も値なので、レシピごとに時間が違っても描ける |
| MOD のレシピとバニラのレシピ | `kind` と `smelting` | 足りる。ただし、バニラのレシピに無い `energy` は、MOD の側で決める |
| 壊したときに中身を落とす | 自動 | 足りる |
| かまどの経験値 | 無い | 入れない。5 つの MOD の範囲に無い |

書いてみて変えた点が 3 つある。レシピの完了を `finish()` の 1 つにまとめ、素材を減らしてから入れるまでの間に失敗できないようにした。画面の値を `DataField` ではなく関数で受け、最大値や計算した値も出せるようにした。`fits()` を進める前に調べられるようにし、出力が詰まったまま電気を使い続けないようにした。

同じ型で、導管の網と、3 × 3 × 3 の炉の判定の一部も書き、コンパイルが通ることを確かめた。

## 段階と見積もり

量は、いまの backend の大きさからの見込みで、測ったものではない。NeoForge 26.2 の backend は約 800 行（空行と `import` を含む）で、いまの API のすべてを実装している。「1 系統」は、同じソースで済むターゲットのまとまりを指す。71 のターゲットをいくつの系統に分けるかは 25 章に従う。

| 段 | できるようになるもの | 共通部とツール | 1 系統の backend | 1 系統の TCK |
| --- | --- | --- | --- | --- |
| 1a | 向きのある鉄のチェスト。状態、ブロックエンティティ、インベントリ、ホッパー、枠だけの画面 | 1,800 行 | 700 行 | 120 行 |
| 1b | **電気炉**。エネルギー、矢印と棒、MOD のレシピ、バニラのかまど | 1,300 行 | 300 行 | 60 行 |
| 2 | `replaceBlock`、`keptOnItem`、水と溶岩のタンク、ボタンと文字、燃料、鉱石の塊、タグ、不定形とかまどのレシピ、明るさ、レッドストーンの入力 | 1,800 行 | 450 行 | 100 行 |
| 3 | 複数ブロック、形と接続の状態、隣の通知、`CacheKey`、`synced`、レッドストーンの出力、`WorldData`。生き物とプレイヤーの API は別の章 | 1,200 行 | 300 行 | 80 行 |
| 4 | 独自の液体とバケツ、鉱脈、使うと減る道具、時刻と空。画像の色付けと光線は別の章 | 900 行 | 300 行 | 60 行 |

第 1 段の backend の内訳は、状態の変換 120 行、ブロックエンティティ 200 行、接続の窓口 180 行、メニューと枠 180 行、描画 170 行、レシピとスタックの操作 150 行。

進める順は次のとおり。

1. SPI の版を 5 に上げ、共通部を偽の backend の単体テストで作る。
2. 形の違いが大きい 1.12.2、1.19.2、1.21.1、26.2 の 4 つで、1a と 1b を通す。1.12.2 と 26.2 が通るまで、公開 API を固定しない。
3. 残りの系統に広げる。電気炉がすべてのターゲットの `tck` と `tckNetwork` に通ったら、第 1 段の終わりとする。

## 入れないもの

| 機能 | 理由 |
| --- | --- |
| ワールドに流れる独自の液体 | 使わないと決めた |
| 毎 tick の全体のイベント | 網の代表か、入口のブロックエンティティの tick で足りる。プレイヤーへの効果に要る tick は、生き物とプレイヤーの章で決める |
| 電圧、アンペア、熱 | 使う MOD が限られる計算。共通コードで書ける |
| ブロックエンティティの独自の描画、粒子 | 版ごとの差が大きい。第 1 段の結果を見て、別の章で決める |
| 画面の自由な描画、文字の入力 | どの MOD も、部品とボタンで作れる |
| コンパレーターの出力 | 使う MOD が無い |
| データの付いた液体、幸運やシルクタッチのドロップ | 使う MOD が無い |
| 前の版のワールドからの移行 | 未決定 |

## 診断番号

案。25 章も番号を足すおそれがあるので、実装のときに [15 章](15-diagnostics.md) でまとめて割り当てる。下の表の番号は割り当て済み。

| 番号 | 内容 |
| --- | --- |
| CF1306 | blockstate の JSON の誤り |
| CF2105 | 状態が 16 通りを超えるのに、ブロックエンティティが無い |
| CF2106 | 定義の誤り。同じ名前のデータ、範囲の外の枠、宣言していない `SlotsDef` を画面に置いた、など |
| CF2107 | そのターゲットで使えない総称を `tags` に、対応表に無いブロックを `vanillaBlock` に、対応表に無いか、そのターゲットに無いアイテムを `vanillaItem` に書いた |
| CF2108 | MOD の JAR の鉱石の一覧を読めないか、書かれたブロックが登録されていない |
| CF2204 | 宣言していない `DataField` や `SlotsDef` を使った |
| CF2205 | `OwnerData` を、サーバーのスレッドの外か、クライアント側のワールドで使った |
| CF2301 | 届いた `synced` の値が読めない。その値だけを既定値にする |
| CF2401 | 機械のレシピを読めない。MOD の JAR の中のものなら起動を止め、データパックのものならそれだけを使わずに警告する |
| CF2402 | 保存された内容を直した。上限を超えた個数など |

## 危ない点

1. **確定する前の在庫。** 1.21.9 以降は、出し入れが取り消される。共通部がスタックを直接書き換えたり、途中で MOD を呼んだりすると、アイテムが増えるか消える。写しとの差し替えだけにし、乱数の操作で合計を調べる単体テストを、最初に作る。
2. **壊れたことの通知が 3 通りある。** 1.12.2 の `breakBlock`、1.21.4 までの `onRemove`、1.21.5 からの `preRemoveSideEffects`。状態の変化や置き換えでも呼ばれる版があり、二重に落とすか、落とさない不具合になりやすい。落とす判断を `removed()` の 1 か所に集める。
3. **未確認の版。** 1.13 から 1.18、1.20.x、1.21.2 から 26.1、1.20.1 より後の Forge は、手元にソースが無い。クラスの有無で境目は分かったが、使い方と動作は、その系統を実装するときに確かめる。
4. **遅さ。** 1 台ごとに毎 tick 窓口を通る。窓口は使い回し、レシピは前の結果から調べる。1,000 台で 1 tick に 2 ミリ秒以内を目標とする。画面の無い電気炉 1,000 台を動かして、炉の処理だけの時間を測った（2026-12-27、PC がほぼ空いているとき、3 回）。1 tick ごとの値（ミリ秒）の、3 回の中央は次のとおり。

   | ターゲット | レシピ | 中央値 | 最小値 | 平均 |
   | --- | --- | --- | --- | --- |
   | `forge-1.12.2` | 機械 | 1.97 | 1.54 | 2.61 |
   | `forge-1.12.2` | かまど | 2.17 | 1.65 | 2.39 |
   | `forge-1.19.2` | 機械 | 2.04 | 1.62 | 2.38 |
   | `forge-1.19.2` | かまど | 2.25 | 1.77 | 2.38 |
   | `neoforge-26.2` | 機械 | 1.35 | 1.16 | 1.53 |
   | `neoforge-26.2` | かまど | 1.56 | 1.20 | 1.55 |

   `neoforge-26.2` は、開発用の起動でだけ入る誤用の検査を切った値。入れたままの中央値は、機械が 2.46、かまどが 2.40。中央値で目標に届いているのは、`neoforge-26.2` と、`forge-1.12.2` の機械のレシピ。ほかは 0.04 から 0.25 ミリ秒超える。測るのに使った機械のレシピは 10 tick で終わり、1,000 台が同じ tick に完成品を出すので、その tick は長くなり（forge-1.12.2 で約 5 ミリ秒）、平均は中央値より大きい。

   いちばん大きいのは、保存の印（`markDirty`）を 1 台につき 1 tick に 2 回付けること。1 回にまとめる案があるが、まだ試していない。

## 未決定のもの

| 項目 | 選択肢と推奨 |
| --- | --- |
| 機械のレシピを自前で読むこと | 推奨は、この章の案。レシピを表示する MOD や、レシピを変える MOD からは見えない。modpack で使うときに困るなら、現代版だけバニラのレシピにも登録する |
| アイテムの説明文 | 推奨の形で、**仮に入れた**（2026-12-25）。確かめるのは、この形でよいか。「体力が 2 以下で使うと死ぬ」のような警告を、説明文に書くのに要る。推奨は、5 節の `text` と同じ翻訳キーと値の形で、`ItemDef.tooltip(String key, Function<CrossItemStack, List<Object>> args)`。クライアントで呼ばれるので、読んでよいのはスタックだけ。機械の段階とエネルギーの量、持ち主の名前の表示にも使える |
| 鉱石の量の調整 | 推奨は、初めは入れない。サーバーの管理者が変えられるようにするなら、鉱石の JSON もデータパックから読む |
| `CrossWorld.grow` | 28 章の推奨の形で、**仮に入れた**（2026-12-25）。確かめるのは、この形でよいか。`breakBlock` は第 4 段で決める |
