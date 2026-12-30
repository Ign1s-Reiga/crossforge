# 5. モジュール構成

> **実装の状況**
>
> - `crossforge-legacy` はまだ無い。`crossforge-modern` にあるのは、プレイヤーの Data Attachment だけ。
> - `crossforge.toml` の読み込みと診断は、生成器と検査器の両方が使うため `tooling/crossforge-project` に分けた。
> - テストMODは `testkit/crossforge-testmod` ではなく `examples/example-mod` にある。
> - `crossforge-content` は空のまま。中立形式は JSON ファイルだけで書けるので、Java の型はまだ要らない。
> - `CrossWorld` などのワールドとプレイヤーの型は `crossforge-core` に置いている（理由は [README.md](../README.md)）。
> - `EventBus` は未作成。ブロックの右クリックは `BlockInteractEvent` ではなく、`BlockDef.onUse` に渡す `BlockUseHandler` で受ける。MOD 側のラッパースクリプト `crossforge` / `crossforge.bat` は未作成。

SDK は「MOD が依存するもの」「ランタイムMODになるもの」「ビルド時だけ動くもの」の3群に分ける。

```text
crossforge/
├─ api/                          MOD が compile 依存する。Java 8、Minecraft 依存なし
│  ├─ crossforge-core            Id, ModInitializer, ModContext, Side, Capability, 診断
│  ├─ crossforge-registry        ItemDef, BlockDef, Handle<T>, Registrar
│  ├─ crossforge-events          ItemUseEvent, BlockInteractEvent, EventBus
│  ├─ crossforge-item-data       DataKey<T>, CrossItemStack
│  ├─ crossforge-content         中立コンテンツ定義モデル(lang, model, blockstate, recipe)
│  ├─ crossforge-networking      (API 1.1 以降) 型付きメッセージ
│  ├─ crossforge-modern          現代版にしか無い機能。1.12.2 backend は実装しない
│  └─ crossforge-legacy          旧版にしか無い機能(メタデータ、鉱石辞書の直接操作)
├─ spi/
│  └─ crossforge-spi             backend が実装する契約。API と同じく Minecraft 依存なし
├─ runtime/                      ターゲット別の前提MOD
│  ├─ crossforge-runtime-common  全 backend 共通のロジック(イベント配送、キー管理)。Java 8
│  ├─ crossforge-runtime-forge-1.12.2
│  ├─ crossforge-runtime-neoforge-1.21.1  Phase 5 で追加
│  └─ crossforge-runtime-neoforge-26.2
├─ tooling/                      ビルド時のみ
│  ├─ crossforge-cli             ./crossforge。オーケストレーター
│  ├─ crossforge-generators      source / resource / metadata 生成器
│  ├─ crossforge-capability-db   Capability Matrix の機械可読データ
│  ├─ crossforge-content-db      コンテンツID対応表(アイテム、音声、鉱石辞書とタグ)
│  ├─ crossforge-xref            mapping 連鎖による対応候補の検索(backend 開発者向け)
│  └─ crossforge-verifier        共通コード検査、固有コード検査、成果物検査
└─ testkit/
   ├─ crossforge-tck             backend 適合性テスト
   └─ crossforge-testmod         MVP の examplemod
```

当初構想にあった `crossforge-rendering` と `crossforge-worldgen` は API 1 のモジュール一覧に入れない。両者は共通化できる範囲が狭く、入れた時点で core の互換性約束に引きずられる。必要になった段階で `crossforge-modern` の下位モジュールとして追加する。

MOD 側の構成は次のとおり。

```text
example-mod/
├─ crossforge.toml               ターゲット、API バージョン、MOD メタデータ
├─ crossforge / crossforge.bat   ラッパースクリプト(CLI を取得して起動)
├─ src/common/java/
├─ src/common/resources/crossforge/   lang/, models/, recipes/, textures/
├─ src/forge1122/java/           任意
├─ src/neoforge262/java/         任意
└─ .crossforge/                  生成物。VCS 対象外
   ├─ targets/forge-1.12.2/      生成された Gradle ビルド一式
   └─ targets/neoforge-26.2/
```
