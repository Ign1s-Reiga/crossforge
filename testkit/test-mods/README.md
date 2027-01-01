# 検査用の MOD

適合性テストが使う MOD です。CrossForge の CLI でビルドします。

| フォルダ | 中身 | 使うもの |
| --- | --- | --- |
| `showyard` | CrossForge の全機能を使う、オリジナルの MOD（[45 章](../../docs/design/45-showyard.md)） | `tck`、`tckNetwork`、`tckSoak`、ルートの `build`（`AllFeaturesTest`） |
| `annex` | Showyard を前提にする小さな MOD（[40 章](../../docs/design/40-mod-dependencies.md)）。Showyard のあとにビルドする | `tck`、`tckNetwork`、`tckSoak` |
| `carryover-v1` | API 1 でデータを保存する MOD。API 1 の配布物の CLI でビルドする | `tckCompat` |
| `carryover-v2` | 上のデータを API 2 で引き継ぐ MOD | `tckCompat` |

リポジトリのルートで、先に `./gradlew -p runtime -Ptarget=<ターゲット> publish` を済ませてから、次を実行します。JAR は、その MOD の `build/crossforge/` にできます。

```bash
./gradlew :crossforge-cli:run --args="build --project testkit/test-mods/showyard --target <ターゲット>"
```
