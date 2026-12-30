# JvmDowngrader

This JAR contains classes from JvmDowngrader ${version}, Copyright (C) 2024 William Gray. JvmDowngrader and its use here are covered by the GNU Lesser General Public License version 2.1. The full text is in `license/LGPLv2.1.md`. The two files in `unicode/` are data files from Unicode, Inc., covered by the Unicode License v3 in `license/Unicode-3.0.txt`.

この JAR には、JvmDowngrader ${version} のクラスが入っています。JvmDowngrader とその利用は、LGPL-2.1（GNU Lesser General Public License version 2.1）の対象です。

- 対象: `net/reiga7953/crossforge2/jvmdg/` の下のすべてのクラスと、`unicode/` の下のファイル。`unicode/` の 2 つは Unicode, Inc. のデータで、Unicode License v3 の対象。ほかのクラスは LGPL-2.1 の対象ではなく、CrossForge のライセンスに従う
- ライセンスの全文: `license/LGPLv2.1.md`、`unicode/` の 2 つは `license/Unicode-3.0.txt`
- 作者の著作権の表示: `LICENSE.md`

## ソースの場所

- 補助クラス: https://repo1.maven.org/maven2/xyz/wagyourtail/jvmdowngrader/jvmdowngrader-java-api/${version}/jvmdowngrader-java-api-${version}-sources.jar
- JvmDowngrader の全体: https://github.com/unimined/JvmDowngrader/tree/${version}

## 変更したこと

2026-12-24 から、元の配布物 `jvmdowngrader-java-api-${version}.jar` を次のように変えています。

1. JvmDowngrader ${version} 自身で、Java 8 か Java 16 のクラスファイルに下げた
2. パッケージを `xyz.wagyourtail.jvmdg` から `net.reiga7953.crossforge2.jvmdg` に移した
3. ライセンスのファイルをこのフォルダに移し、マニフェスト、`META-INF/services/xyz.*`、`META-INF/coverage/`、`license/CLA.md` を除いた

ソースの内容は変えていません。手順は、CrossForge のソースの次のファイルにあります。

- `tooling/crossforge-downgrader/src/main/java/net/reiga7953/crossforge/downgrader/Downgrader.java`: 下げて、パッケージを移す
- `lib/crossforge2-jvmdg/build.gradle.kts`: ファイルを除く
- `gradle/downgrade.gradle.kts`: 上の 2 つをビルドにつなぐ

## 差し替えるには

`gradle/libs.versions.toml` の `jvmdowngrader` を、使いたい版に変えて CrossForge をビルドします。Maven のリポジトリに置けば、自分で変えた JvmDowngrader も使えます。下げる前の CrossForge も、同じソースから作れます。
