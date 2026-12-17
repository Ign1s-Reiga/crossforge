package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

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

    /** 共通コードのクラスファイルの出力先。 */
    public static Path commonClasses(ModProject project) {
        return commonBuild(project).resolve(CommonBuild.CLASSES);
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
                        "使えるターゲット: " + TargetProfile.ALL.stream().map(p -> p.target().id()).collect(Collectors.joining(", "))));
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
