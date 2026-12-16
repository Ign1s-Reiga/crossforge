# 11. IDE統合

> **実装の状況**
>
> - `crossforge ide` が `settings.gradle.kts` と 4 つの実行構成を生成する。共通コードは `include(":common")` ではなく `includeBuild(".crossforge/common")` で読み込む。
> - 2 つのプラグインを同居させた複合ビルドは、Gradle でのコンパイルまで確認した。IntelliJ IDEA への読み込みは未確認。

IntelliJ IDEA には、ターゲット別ビルドを `includeBuild` で束ねた集約ビルドを1つだけ開かせる。

```kotlin
// settings.gradle.kts (crossforge ide が生成)
rootProject.name = "example-mod"
include(":common")                                   // src/common。Java 8、Minecraft なし
includeBuild(".crossforge/targets/forge-1.12.2")
includeBuild(".crossforge/targets/neoforge-26.2")
```

- **モジュールの見え方。** `common`、`forge-1.12.2`、`neoforge-26.2` の3モジュールになる。`common` は API だけを見るので、補完に Minecraft のクラスが出ない。固有モジュールはそれぞれの Minecraft ソースへジャンプできる。
- **JDK。** モジュールごとの言語レベルは toolchain 設定から IDE が決める。Java 25 の完全対応には IntelliJ IDEA 2025.2 以降が要る。
- **実行構成。** ModDevGradle は IDE 用の実行構成を生成する。RetroFuturaGradle 側は `runClient` と `runServer` タスクを実行構成として登録する。`crossforge ide` が4つ(各ターゲットの client と server)を揃える。
- **共通コードのデバッグ。** 共通コードは各ターゲットのクラスパスに `common` モジュールの出力として載せるので、どちらの実行構成でも同じソースにブレークポイントが効く。
- **生成物の更新。** `crossforge.toml` や中立リソースを変えたら `crossforge sync` を実行する。IDE 側は Gradle の再読み込みだけで済む。

複合ビルドで RetroFuturaGradle と ModDevGradle が同時にインポートできるかは未検証で、Phase 0 の確認項目である。できない場合は、ターゲットを1つずつ切り替える方式(`crossforge ide --target`)に落とす。共通モジュールは常に開いたままにできるので、開発体験の中心は保たれる。
