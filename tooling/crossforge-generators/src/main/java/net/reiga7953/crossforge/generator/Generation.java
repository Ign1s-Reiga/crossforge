package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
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

    /** ターゲットの Minecraft のバージョン。例: 26.2 */
    String minecraftVersion() {
        return target.substring(target.indexOf('-') + 1);
    }

    /** ターゲットのコンパイルに使う JDK。 */
    String javaVersion() {
        return Targets.rule("java", target).toString();
    }

    /** JAR に入れる共通コードの組。 */
    OptionalInt downgraded() {
        return CommonBuild.downgraded(target, versions);
    }

    /** 前提MODとして受け付けるランタイムの範囲。 */
    String runtimeRange() {
        return runtimeRange(versions.get("crossforge"), project.api());
    }

    /** 使う API を実装したランタイムから、次の API 世代の手前まで。正式版でない CLI で作った MOD は、その版より前を受け付けない。 */
    static String runtimeRange(String crossforge, String api) {
        int generation = Integer.parseInt(api.substring(0, api.indexOf('.')));
        return "[" + (crossforge.contains("-") ? crossforge : api) + "," + (generation + 1) + ".0)";
    }

    String assets(String path) {
        return "generated/resources/assets/" + project.id() + "/" + path;
    }

    String data(String path) {
        return "generated/resources/data/" + project.id() + "/" + path;
    }

    /** CrossForge のランタイムが読む一覧。 */
    String metaInf(String path) {
        return "generated/resources/META-INF/crossforge/" + project.id() + "/" + path;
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
