package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** crossforge.toml と中立リソースから、.crossforge/ 以下のビルド一式を生成する。 */
public final class ProjectGenerator {
    private static final List<String> WRAPPER = List.of("gradlew", "gradlew.bat", "gradle/gradle-daemon-jvm.properties",
            "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties");

    private final ToolVersions versions = new ToolVersions();
    private final ContentDb content = new ContentDb();
    private final String repository;

    /** @param repository CrossForge の成果物を置いた Maven リポジトリの URL */
    public ProjectGenerator(String repository) {
        this.repository = repository;
    }

    /** 共通コードのビルドのフォルダ。 */
    public static Path commonBuild(ModProject project) {
        return project.work().resolve("common");
    }

    /** 共通コードをコンパイルしたままのクラスファイルの出力先。 */
    public static Path commonClasses(ModProject project) {
        return commonBuild(project).resolve(CommonBuild.classes(OptionalInt.empty()));
    }

    /** ターゲットの JAR に入れる共通コードの出力先。古い Java で動くターゲットでは、下げた組になる。 */
    public Path commonClasses(ModProject project, String target) {
        return commonBuild(project).resolve(CommonBuild.classes(CommonBuild.downgraded(target, versions)));
    }

    /** 共通コードのビルドのうち、ターゲットに要る下げた組を作るタスク。下げなくてよければ空。 */
    public List<String> downgradeTasks(ModProject project) {
        return project.targets().keySet().stream().map(target -> CommonBuild.downgraded(target, versions))
                .filter(OptionalInt::isPresent).distinct().map(CommonBuild::task).toList();
    }

    /** ターゲットのビルドが作る、配布用の JAR。 */
    public static Path modJar(ModProject project, String target) {
        return project.targetBuild(target).resolve("build").resolve(PlatformBuild.MOD_JAR_FOLDER)
                .resolve(project.id() + "-" + project.version() + ".jar");
    }

    /**
     * 生成し直す。
     *
     * @return ビルドを止めない警告
     * @throws DiagnosticException 設定かリソースに誤りがある場合。全ターゲットの問題をまとめて報告する
     */
    public List<Diagnostic> generate(ModProject project, NeutralResources resources) throws IOException {
        List<Diagnostic> diagnostics = new ArrayList<>();
        GeneratedFiles common = new GeneratedFiles(project.root(), commonBuild(project));
        CommonBuild.generate(project, versions, repository, common);
        writeWrapper(common);

        for (String target : project.targets().keySet()) {
            Optional<TargetProfile> profile = TargetProfile.find(target);
            if (profile.isEmpty()) {
                diagnostics.add(Diagnostic.error("CF1001", "ターゲット '" + target + "' には対応していません", project.at("\"" + target + "\""),
                        "使えるターゲット: " + String.join(", ", Targets.ids())));
                continue;
            }
            GeneratedFiles files = new GeneratedFiles(project.root(), project.targetBuild(target));
            Generation gen = new Generation(project, target, project.targets().get(target), resources, content, versions,
                    repository, files, diagnostics);
            for (Generator generator : profile.get().generators()) {
                try {
                    generator.generate(gen);
                } catch (DiagnosticException e) {
                    diagnostics.addAll(e.diagnostics());
                }
            }
            writeWrapper(files);
            files.deleteStale();
        }
        List<Diagnostic> distinct = diagnostics.stream().distinct().toList();
        if (distinct.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) {
            throw new DiagnosticException(distinct);
        }
        return distinct;
    }

    /**
     * 総称を、共通コードが付けたタグと照らす。共通コードをコンパイルしたあとで呼ぶ。
     *
     * <p>レシピの素材のうち、バニラに中身が無く、この MOD も付けていない総称は CF1305 の警告にする。ほかの MOD が付けていれば使えるので、止めない。
     * コードに書いた総称が使えない名前なら、起動するまで分からないので、CF1301 で止める。
     *
     * @param tags 共通コードの {@code tags} に渡している文字列と、その場所。U+0001 は、文字列の連結で入る分からない部分
     */
    public List<Diagnostic> checkGroups(ModProject project, NeutralResources resources, Map<String, String> tags) throws IOException {
        List<Diagnostic> diagnostics = new ArrayList<>();
        tags.forEach((tag, location) -> {
            // 同じメソッドに書いた、ブロックや効果の名前も届く。それを tags に渡した誤りは、起動時に止まる
            if (content.knows(tag, EnumSet.complementOf(EnumSet.of(ContentDb.Kind.GROUP)))) {
                return;
            }
            for (String target : project.targets().keySet()) {
                if (tag.indexOf('\u0001') < 0 && content.group(tag, target).isEmpty()) {
                    diagnostics.add(Diagnostic.error("CF1301", "総称 '" + tag + "' は " + target + " で使えません", location,
                            content.suggest(tag, Set.of(ContentDb.Kind.GROUP)).filter(near -> !near.equals(tag)).map(near -> "もしかして: " + near)
                                    .orElse("レシピの素材に使える総称と同じ名前にします。例: cf:ingots/tin")));
                }
            }
        });
        Predicate<String> tagged = tags.keySet().stream()
                .map(tag -> Pattern.compile(Stream.of(tag.split("\u0001", -1)).map(Pattern::quote).collect(Collectors.joining(".+"))).asMatchPredicate())
                .reduce(tag -> false, Predicate::or);
        for (NeutralResources.Resource recipe : resources.all(NeutralResources.Kind.RECIPE)) {
            Set<List<String>> written = new LinkedHashSet<>();
            collectIngredients(recipe.json(), written);
            for (List<String> ids : written) {
                for (String target : project.targets().keySet()) {
                    // 候補のどれかが使えれば、レシピも使える
                    if (ids.stream().anyMatch(id -> project.isModContent(id) || content.item(id, target).isPresent()
                            || content.group(id, target).filter(found -> found.vanilla() || tagged.test(id)).isPresent())) {
                        continue;
                    }
                    ids.forEach(id -> content.group(id, target).ifPresent(found -> diagnostics.add(
                            Diagnostic.warning("CF1305", "'" + id + "' に当たるバニラのアイテムは " + target + " にありません。ほかの MOD が '" + found.tag()
                                            + "' を登録していないと、このレシピは使えません", recipe.at(id),
                                    "この MOD のアイテムなら、ItemDef.tags か BlockDef.tags で '" + id + "' を付けます",
                                    "そうでなければ、全ターゲットのバニラにある素材に替えるか、素材を足す MOD が必要なことを利用者に知らせます"))));
                }
            }
        }
        return diagnostics;
    }

    /** 素材を、候補ごとにまとめて集める。素材でない文字列も入るが、対応表に無いので害は無い。形が違うものは、生成のときに知らせてある。 */
    private static void collectIngredients(JsonElement json, Set<List<String>> ingredients) {
        if (json instanceof JsonObject object) {
            object.asMap().forEach((name, value) -> {
                // 不定形の素材の並びは、候補ではなく、全部が要る
                if (name.equals("ingredients") && value instanceof JsonArray array) {
                    array.forEach(one -> collectIngredients(one, ingredients));
                } else {
                    collectIngredients(value, ingredients);
                }
            });
        } else if (json instanceof JsonArray array) {
            if (array.asList().stream().allMatch(value -> value instanceof JsonPrimitive)) {
                ingredients.add(array.asList().stream().map(JsonElement::getAsString).toList());
            } else {
                array.forEach(value -> collectIngredients(value, ingredients));
            }
        } else if (json instanceof JsonPrimitive value && value.isString()) {
            ingredients.add(List.of(value.getAsString()));
        }
    }

    /** {@link #generate} の結果を 1 つにまとめて IDE で開くためのファイルを、MOD のフォルダに書く。 */
    public void generateIde(ModProject project) throws IOException {
        GeneratedFiles files = new GeneratedFiles(project.root(), project.root());
        IdeProject.generate(project, files);
        if (!Files.exists(project.root().resolve("gradlew"))) {
            writeWrapper(files);
        }
    }

    private static void writeWrapper(GeneratedFiles files) throws IOException {
        for (String name : WRAPPER) {
            try (InputStream in = ProjectGenerator.class.getResourceAsStream("/crossforge/generators/wrapper/" + name)) {
                files.write(name, in.readAllBytes());
            }
        }
    }
}
