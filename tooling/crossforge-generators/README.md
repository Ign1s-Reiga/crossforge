# crossforge-generators

ターゲットごとの生成物を作ります（設計書 10 章）。現時点では中身はありません。

- ソース生成: `@Mod` クラス、ターゲット固有サービスの表
- リソース生成: 翻訳、アイテムモデル、レシピを中立形式から各ターゲットの形式へ
- メタデータ生成: `mcmod.info`、`META-INF/neoforge.mods.toml`、`pack.mcmeta`
- ビルド設定生成: `.crossforge/targets/<ターゲット>/` の Gradle ビルド一式
