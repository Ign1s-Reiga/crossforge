# 3. 推奨アーキテクチャ

MOD は「Minecraft を知らない共通コード」と「ターゲットごとの薄い生成グルー」に分かれ、Minecraft との接点はすべてターゲット別ランタイムMODが持つ。

```text
MOD作者のソース
├─ src/common/java        → Java 8、依存は crossforge-api のみ。1回だけコンパイル
├─ src/common/resources   → 中立形式のコンテンツ定義(lang, model, recipe)
├─ src/forge1122/java     → 任意。Forge 1.12.2 + MCP 名で書く固有コード
└─ src/neoforge262/java   → 任意。NeoForge 26.2 + 公式名で書く固有コード

ビルド時(オーケストレーター)
├─ common.jar を生成(Minecraft なし)
├─ 生成器が各ターゲットの @Mod クラス、メタデータ、assets/data を出力
├─ forge-1.12.2 ビルド  : JDK 8  + RetroFuturaGradle → reobf 済み JAR
└─ neoforge-26.2 ビルド : JDK 25 + ModDevGradle     → そのままの JAR

実行時
Forge 1.12.2   + crossforge-runtime-forge-1.12.2.jar   + examplemod-1.0-forge-1.12.2.jar
NeoForge 26.2  + crossforge-runtime-neoforge-26.2.jar  + examplemod-1.0-neoforge-26.2.jar
```

設計判断は6つある。

1. **共通コードのクラスパスに Minecraft を置かない。** 型の漏出防止を規約ではなくコンパイラで強制する。共通コードには remap も reobf も要らない。
2. **API は interface と値オブジェクトだけにする。** 実装はランタイムMODが `ServiceLoader` で供給する。MOD の JAR に実装を焼き込まないので、ランタイムだけ差し替えて不具合を直せる。
3. **コンテンツは宣言、挙動はコールバック。** アイテムやレシピは定義モデルとして宣言し、右クリックなどの挙動だけをコードで書く。宣言はビルド時にターゲット別リソースへ変換する。
4. **機能の有無は Capability として型と診断に現れる。** 使えない機能はビルド時に落とす。実行時まで持ち越さない。
5. **固有コードへの出口を最初から正規の経路にする。** 共通APIで表現できないものを無理に共通化せず、ターゲット別ソースセットに書かせる。
6. **ランタイムは Forge / NeoForge の公開APIだけを使う。** イベント、レジストリ、公式の拡張点で足りる範囲を共通APIの上限とする。
