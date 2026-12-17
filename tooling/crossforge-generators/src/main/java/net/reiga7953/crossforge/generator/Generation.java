package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.ModProject;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1 ターゲット分の生成に渡す入力と出力。
 *
 * @param settings    crossforge.toml の [targets."..."] の内容
 * @param repository  CrossForge の成果物を置いた Maven リポジトリの URL
 * @param diagnostics 生成中に見つけた問題の追加先。エラーがあれば生成全体が失敗する
 */
record Generation(ModProject project, String target, Map<String, String> settings, NeutralResources resources,
                  ContentDb content, ToolVersions versions, String repository, GeneratedFiles files,
                  List<Diagnostic> diagnostics) {

    /** ターゲットの Minecraft のバージョン。例: 1.12.2 */
    String minecraftVersion() {
        return target.substring(target.indexOf('-') + 1);
    }

    /** ターゲットのコンパイルに使う JDK。カタログの別名は、ターゲット名から記号を除いたもの（java-forge1122）。 */
    String javaVersion() {
        return versions.get("java." + target.replaceAll("[-.]", ""));
    }

    /**
     * 前提MODとして受け付けるランタイムの範囲。上限は次の API 世代。
     * shortcut: 下限は CLI 自身の版。API 1.0 を正式に出したら、crossforge.toml の api に置き換える
     */
    String runtimeRange() {
        int generation = Integer.parseInt(project.api().substring(0, project.api().indexOf('.')));
        return "[" + versions.get("crossforge") + "," + (generation + 1) + ".0)";
    }

    String assets(String path) {
        return "generated/resources/assets/" + project.id() + "/" + path;
    }

    String data(String path) {
        return "generated/resources/data/" + project.id() + "/" + path;
    }

    /** 生成する @Mod クラスのパッケージ。 */
    String entrypointPackage() {
        return project.entrypoint().substring(0, project.entrypoint().lastIndexOf('.')) + ".cfgen";
    }

    String entrypointSimpleName() {
        return project.entrypoint().substring(project.entrypoint().lastIndexOf('.') + 1);
    }

    String entrypointSource(String className) {
        return "generated/java/" + entrypointPackage().replace('.', '/') + "/" + className + ".java";
    }

    /** 対応表で解決できない中立ID を報告する。kinds は、その場所に書ける ID の種類。 */
    void reportUnresolved(String id, NeutralResources.Resource resource, Set<ContentDb.Kind> kinds) {
        if (content.knows(id, kinds)) {
            diagnostics.add(Diagnostic.error("CF1301", "'" + id + "' は " + target + " に存在しません", resource.at(id),
                    "全ターゲットにあるものに替えるか、crossforge.toml から " + target + " を外します"));
        } else {
            diagnostics.add(Diagnostic.error("CF1301", "'" + id + "' は対応表にありません", resource.at(id),
                    content.suggest(id, kinds).map(near -> "もしかして: " + near)
                            .orElse("全ターゲットにあるバニラの要素を、現代版の ID の \"minecraft:\" を \"cf:\" に替えて指定します（例: cf:stick）")));
        }
    }
}
