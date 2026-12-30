package net.reiga7953.crossforge.capability;

import net.reiga7953.crossforge.project.Targets;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** 公開用の Capability Matrix（docs/guide/capability-matrix.md）。ビルド時の検査と実行時の問い合わせと、同じ表から作る。 */
final class CapabilityDocument {
    private static final String HEADER = """
            # Capability Matrix（API %s）

            CrossForge の機能が、各ターゲットでどう実現されているかの一覧です。このファイルは `tooling/crossforge-capability-db` の表から生成しています。

            | 状態 | 意味 | ビルド時の扱い |
            | --- | --- | --- |
            | `native` | プラットフォームに同じ概念がある | 通過 |
            | `adapted` | 別の仕組みに写すが、観測できる挙動は同じ | 通過 |
            | `emulated` | ランタイムが自前で再現する | 通過 |
            | `limited` | 動くが既知の差がある | CF1202 の警告 |
            | `unsupported` | 使えない | CF1201 のエラー |

            共通コードからは `ctx.capabilities().status("item.use")` のように、左端の名前で問い合わせられます。この表に無い名前は `unsupported` になります。

            """;

    private CapabilityDocument() {
    }

    static String write(String apiVersion, CapabilityDb db) {
        List<String> targets = Targets.ids();
        StringBuilder text = new StringBuilder(HEADER.formatted(apiVersion));
        text.append("| Capability | 機能 | API | ").append(String.join(" | ", targets)).append(" |\n");
        text.append("| --- | --- | --- |").append(" --- |".repeat(targets.size())).append('\n');
        StringBuilder differences = new StringBuilder();
        for (String capability : db.capabilities()) {
            text.append("| `").append(capability).append("` | ").append(db.description(capability)).append(" | ").append(db.since(capability)).append(" | ")
                    .append(targets.stream().map(target -> CapabilityDb.name(db.find(capability, target).status())).collect(Collectors.joining(" | ")))
                    .append(" |\n");
            for (String target : targets) {
                for (String note : db.find(capability, target).notes()) {
                    differences.append("- `").append(capability).append("`、").append(target).append(": ").append(note).append('\n');
                }
            }
        }
        return text.append("\n## 既知の差\n\n").append(differences).toString();
    }

    /** 引数: API バージョン、出力先のファイル */
    public static void main(String[] args) throws IOException {
        Files.writeString(Path.of(args[1]), write(args[0], CapabilityDb.load(args[0]).orElseThrow()));
    }
}
