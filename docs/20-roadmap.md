# 20. 段階的ロードマップ

> **実装の状況**
>
> - Phase 0 のゲートは通過した。Phase 1 は実装が終わり、CI での TCK の安定が残っている。
> - Phase 2 は実装が終わり、ゲートも満たしている。ブロックを含む TCK が両ターゲットで一致する。状態を持つブロックは範囲に含めていない。
> - Phase 3 は、API 1.0 を `1.0.0` として出して終えた。候補版 `1.0.0-rc.1` で API を記録し、互換性の検査、Capability Matrix、MOD 作者向けの文書、配布物をそろえた。`1.0.0-rc.2`、`1.0.0-rc.3`、`1.0.0`、`1.0.1` は、それぞれ前の版のコードレビューで見つけた不具合を直したもので、API は変えていない。
> - Phase 3 のゲート（外部試用で core の破壊的変更要求が出ない）は確かめていない。外部の試用を待たずに出すと決めた（2026-12-18）。試用で破壊的な変更が要ると分かったときは、1.0 を変えずに API 2.0 として扱う。
> - Phase 4 は、Phase 3 の試用を待たずに始めた。networking、modern の最初の機能（プレイヤーの Data Attachment）、xref を実装し、実際のクライアントを使った networking の TCK が両ターゲットで一致している。`modern.datapack-registry` は未実装。
> - Phase 0 のうち、IntelliJ IDEA への読み込みは未確認。チェックリストは [README.md](README.md) にある。

各段階には次へ進む条件(ゲート)を置き、満たせなければその段階で止めて判断し直す。

| 段階 | 内容 | 次へ進む条件 |
| --- | --- | --- |
| Phase 0 技術検証 | 生成した2つの Gradle ビルドを CLI から起動し、空の MOD を両ターゲットで起動する。複合ビルドの IDE インポートを試す。xref 連鎖の 26.2 到達率を測る | 両ターゲットで空 MOD が dedicated server に読み込まれる。1.12.2 のビルドがクリーン環境から再現できる |
| Phase 1 MVP | [19章](19-mvp.md)の全項目 | 受け入れ条件9項目がすべて通り、TCK が CI で安定する |
| Phase 2 ブロックとイベント | 単純ブロック、blockstate、block interaction、content-db の拡充、診断の整備 | ブロックを含むテストMODで TCK が一致する |
| Phase 3 API 1.0 | API の凍結、文書、Capability Matrix の公開、外部の MOD 作者による試用 | 外部試用で core の破壊的変更要求が出ない |
| Phase 4 API 1.1 | `crossforge-networking`、`crossforge-modern` の初期機能、xref の公開 | networking の TCK が両ターゲットで一致する |
| Phase 5 第三ターゲット | 中間世代を1つ追加する。候補は Forge 1.20.1(ModDevGradle の legacyforge プラグインが 1.17 から 1.20.1 を扱う) | 追加に要した SPI 変更が既存 backend を壊さない |
| Phase 6 API 2 の設計 | 1.12.2 を外した core の再設計、API 1 の LTS 期限の確定 | API 1 から API 2 への移行手順が書ける |

Phase 0 が最も重要である。ここで確かめるのは3点で、いずれも机上では確定できない。1.12.2 のツールチェーンが今日クリーンな環境で動くか。2つのプラグインを1つの IDE プロジェクトに同居させられるか。mapping 連鎖が実用的な到達率を持つか。
