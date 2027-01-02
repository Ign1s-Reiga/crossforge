# 12. ランタイム／インストール方式

> **実装の状況**
>
> - 配布物は `./gradlew :crossforge-cli:distZip` で作る。CLI、この版の Maven 成果物、両方のランタイム、見本の MOD、MOD 作者向けの文書、Javadoc が 1 つの ZIP に入る。公開先は GitHub の Releases（2027-01-02 から）。
> - ランタイムには、Capability の表と名前の対応表を、そのターゲットの分だけ properties で入れる（2027-01-02）。2.0.0 までは全ターゲット分を入れていて、JAR 1 つが平均で 0.9 MB 大きかった。
> - 生成する依存範囲の下限は、`crossforge.toml` の `api`。正式版でない CLI（候補版や開発版）で作った MOD だけは、CLI 自身の版にする。1.0.0 以降の正式版で作った MOD は `[1.0,2.0)`、2.0.0 以降なら `[2.0,3.0)` を受け付ける。
> - Jar-in-Jar での同梱は未対応。

ランタイムは各 MOD に埋め込まず、ターゲット別の独立した前提MODとして配る。

| 観点 | 独立前提MOD(採用) | 各 MOD へ埋め込み(shade) |
| --- | --- | --- |
| 複数の CrossForge 製 MOD の共存 | ランタイムは1つ。イベント橋とキー表を共有 | MOD ごとに複製され、イベント購読も登録も重複する |
| 不具合修正 | ランタイム差し替えで全 MOD に効く | 全 MOD の再ビルドが必要 |
| 利用者の手間 | JAR が1つ増える | 増えない |
| 版の不整合 | 起動時に検出して明示する | 起きないが、古い実装が残り続ける |

導入後の構成。

```text
.minecraft(1.12.2)/mods/
├─ crossforge-runtime-forge-1.12.2-1.0.0.jar
└─ examplemod-1.0-forge-1.12.2.jar

.minecraft(26.2)/mods/
├─ crossforge-runtime-neoforge-26.2-1.0.0.jar
└─ examplemod-1.0-neoforge-26.2.jar
```

- **依存の宣言。** 生成メタデータに必須依存として書く。1.12.2 は `@Mod(dependencies = "required-after:crossforge@[1.0,2.0)")`、26.2 は `neoforge.mods.toml` の `[[dependencies.examplemod]]`。ランタイムが無ければローダーが標準の不足画面を出す。
- **互換範囲。** MOD は「API 1.x」に対して作られ、ランタイムは「API 1.0 から 1.y まで」を実装すると宣言する。範囲外なら CF2002 で止める。
- **同梱の選択肢。** NeoForge には Jar-in-Jar があり、重複を解決したうえでランタイムを同梱できる。モッドパック外の単体配布向けに、26.2 側のみ任意で有効にできるようにする。1.12.2 側は独立配布のみとする。
- **既存MODとの共存。** ランタイムは coremod を持たず、クラス変換もしない。登録するのは自分の MOD ID と、CrossForge 製 MOD が宣言した内容だけである。

## 配布単位: ターゲットごとに1つの JAR

CrossForge 本体は、ターゲットごとに `mods` へ入れる JAR 1つとして頒布する。[5章](05-modules.md)のモジュール分割はソースと Maven 成果物の単位であり、利用者が入れるファイルの単位ではない。

```text
crossforge-runtime-forge-1.12.2-1.0.0.jar      MOD ID: crossforge
├─ net/reiga7953/crossforge/api/...        API 全モジュール(core, registry, events, item-data, content ...)
├─ net/reiga7953/crossforge/spi/...        SPI
├─ net/reiga7953/crossforge/runtime/...    runtime-common と forge-1.12.2 backend
├─ capability-db / content-db    このターゲット分のデータ
└─ mcmod.info
```

- **ローダーからの見え方。** CrossForge 本体も CrossForge 製 MOD も、Forge / NeoForge から見れば通常の MOD である。専用のインスタンス、プロファイル、起動引数は要らず、CrossForge を使わない MOD と同じ `mods` フォルダに並ぶ。MOD 一覧にも依存関係の表示にも普通に出る。
- **1つに収まる理由。** 中身は interface、値クラス、変換コード、対応表だけで、Minecraft 本体も他のライブラリも含まない。追加の API モジュール(networking など)も同じ JAR に入れるので、CrossForge 製 MOD をいくつ入れても本体は1ファイルのままである。
- **1つにできない範囲。** 1.12.2 用と 26.2 用を同じ JAR にはしない。backend は Java 8 と Java 25 で別々にコンパイルされ、Forge 1.12.2 は JAR 内の全クラスを走査するため、新しいクラスファイル形式を含む JAR は読み込み時の問題になりうる。ファイル名にターゲットを入れて取り違えを防ぎ、誤ったターゲットに入れた場合はローダーの依存エラーで止まるようにする。
- **MOD 作者の配布物。** CrossForge 製 MOD の JAR は本体を含まない。配布ページでは CrossForge を前提MODとして指定するだけでよい。
