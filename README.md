# CrossForge

単一の共通ソースから、Minecraft のバージョンごとに別々の Forge 系 MOD の JAR を生成するフレームワークです。

初期ターゲットは次の 2 つです。

- Minecraft Forge 1.12.2
- NeoForge 26.2

MOD 作者は CrossForge の API だけで共通コードを書きます。共通コードは Minecraft に依存しない Java 8 のライブラリとして 1 回だけコンパイルされ、同じクラスファイルが両方の JAR に入ります。Minecraft との接点は、ターゲットごとの前提MOD（ランタイム）が持ちます。

## 現在の状態

雛形の段階です。動くものはまだありません。

| 部分 | 状態 |
| --- | --- |
| API（core、item-data、events、registry） | MVP に必要な型の形だけ定義済み |
| SPI | 契約の形だけ定義済み |
| ランタイム（forge-1.12.2、neoforge-26.2） | 未着手。Phase 0 でビルド設定を確定させる |
| CLI（build、sync、ide、xref） | 入口のみ。各コマンドは未実装 |
| 生成器、検査器、適合性テスト | 未着手 |
| Capability Matrix、コンテンツID対応表 | 初期データあり |
| テストMOD（examples/example-mod） | 共通コードと中立リソースあり。テクスチャと音声ファイルは未作成 |

## フォルダ構成

```text
crossforge/
├─ api/                 MOD が依存する API。Java 8、Minecraft 依存なし
│  ├─ crossforge-core
│  ├─ crossforge-item-data
│  ├─ crossforge-events
│  ├─ crossforge-registry
│  └─ crossforge-content
├─ spi/
│  └─ crossforge-spi    backend が実装する契約
├─ runtime/
│  ├─ crossforge-runtime-common
│  ├─ crossforge-runtime-forge-1.12.2     独立した Gradle ビルド（未着手）
│  └─ crossforge-runtime-neoforge-26.2    独立した Gradle ビルド（未着手）
├─ tooling/             ビルド時だけ動くツールとデータ
│  ├─ crossforge-cli
│  ├─ crossforge-generators
│  ├─ crossforge-verifier
│  ├─ crossforge-capability-db
│  └─ crossforge-content-db
├─ testkit/
│  └─ crossforge-tck
├─ examples/
│  └─ example-mod       MVP のテストMOD（copper_hammer）
└─ docs/
```

モジュール間の依存は一方向です。

```text
crossforge-core ← crossforge-item-data ← crossforge-events ← crossforge-registry ← crossforge-spi ← crossforge-runtime-common
```

## ビルド

JDK 17 以上が必要です。ターゲットごとの JDK（8 と 25）は、ランタイムのビルドを追加する段階で Gradle の toolchain から取得します。

```bash
./gradlew build
./gradlew :crossforge-cli:run
```

## 設計

設計の全体は `docs/README.md` から辿れます。
