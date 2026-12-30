# 6. 依存関係図

> **実装の状況**
>
> - 図は設計書の図を描き直したもの。設計書の図は API から SPI へ矢印を引いているが、実際の Gradle 依存は SPI から API への向きなので、こちらに合わせた。

依存は上から下への一方向で、共通コードから Minecraft へ届く経路は無い。固有コードだけが API とプラットフォームの両方を参照できる。

```mermaid
flowchart TD
    SF["forge1122 固有コード<br/>任意・MCP 名・Java 8"]
    CC["MOD 共通コード<br/>Java 8・Minecraft 依存なし"]
    SN["neoforge262 固有コード<br/>任意・公式名・Java 25"]
    API["crossforge-api<br/>core・registry・events・item-data・content"]
    SPI["crossforge-spi<br/>backend が実装する契約・Minecraft 依存なし"]
    RF["crossforge-runtime-forge-1.12.2<br/>前提MOD・Forge の公開 API のみ使用"]
    RN["crossforge-runtime-neoforge-26.2<br/>前提MOD・NeoForge の公開 API のみ使用"]
    PF["Forge 1.12.2 + Minecraft<br/>実行時 SRG 名・Java 8"]
    PN["NeoForge 26.2 + Minecraft<br/>難読化なし・Java 25"]

    SF --> API
    CC --> API
    SN --> API
    SPI --> API
    RF -->|実装| SPI
    RN -->|実装| SPI
    RF --> PF
    RN --> PN
    SF -->|直接参照| PF
    SN -->|直接参照| PN
```

矢印は「依存する」向き。ランタイムは SPI を実装し、プラットフォームを呼ぶ。ビルド時ツール(CLI、生成器、検査器)は実行時の依存に現れない。

## Gradle モジュール間の依存

`build.gradle.kts` が宣言している依存は次のとおり。`crossforge-content` はまだ中身が無く、どこからも参照されていない。

```text
crossforge-core ← crossforge-item-data ← crossforge-events ← crossforge-registry ← crossforge-spi ← crossforge-runtime-common
crossforge-core ← crossforge-networking ← crossforge-runtime-common
crossforge-item-data ← crossforge-modern ← crossforge-spi
```

API 2 では、`registry` と `spi` の間に `block-entity` と、その上の `screens` と `recipes` が入る（[26 章](26-machines-api.md)）。
