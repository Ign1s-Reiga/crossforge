# 設計資料

- 設計書: <https://claude.ai/artifact/KhqVp3hPtTRz8kkv5CAGic>
- 章ごとの説明: [00-overview.md](00-overview.md)

## 設計書からの変更点

### 機能モジュールの入口の取り方

設計書 7 章では `ModContext` が `registrar()` を直接持っていました。この形だと `crossforge-core` が `crossforge-registry` に依存し、`crossforge-registry` も `crossforge-core` に依存するため、モジュールが循環します。

雛形では次の形にしています。

```java
Registrar r = ctx.module(Registrar.class);
```

core は個々の機能モジュールを知らないので、新しいモジュールを足しても core は変わりません。

### ワールドとプレイヤーの型の置き場所

`CrossWorld`、`CrossPlayer`、`CrossSound`、`Position`、`SoundCategory`、`Handle` は `crossforge-core` に置いています。item-data、events、registry のすべてから参照されるためです。

## Phase 0 の確認項目

- [ ] 1.12.2 のビルドがクリーンな環境から再現できる（RetroFuturaGradle の版、Forge のビルド番号、MCP の版の確定）
- [ ] 空の MOD が両ターゲットの dedicated server に読み込まれる
- [ ] 2 つのターゲットのビルドを 1 つの IDE プロジェクトに読み込める
- [ ] mapping 連鎖（1.12.2 から 26.2）の到達率を測る

## 未決定事項

- [ ] MVP のレシピ素材。バニラの銅は 1.12.2 に無い。雛形では仮に鉄インゴットと棒にしている
- [ ] カスタム音声の中立形式（`sounds.json` と音声ファイルの置き場所）
- [ ] クリエイティブタブの対応表
- [ ] Maven のグループID。雛形では仮に `dev.crossforge` としている
- [ ] プロジェクトのライセンス
