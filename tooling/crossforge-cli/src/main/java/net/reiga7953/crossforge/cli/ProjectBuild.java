package net.reiga7953.crossforge.cli;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.reiga7953.crossforge.capability.CapabilityDb;
import net.reiga7953.crossforge.generator.GeneratedFiles;
import net.reiga7953.crossforge.generator.NeutralResources;
import net.reiga7953.crossforge.generator.ProjectGenerator;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;
import net.reiga7953.crossforge.verifier.ArtifactCheck;
import net.reiga7953.crossforge.verifier.CapabilityCheck;
import net.reiga7953.crossforge.verifier.CommonCode;
import net.reiga7953.crossforge.verifier.DowngradeCheck;
import net.reiga7953.crossforge.verifier.EntrypointCheck;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 1 つの MOD に対する各コマンドの手順（設計書 10 章）。どのコマンドも、ビルドを止めない警告を返す。 */
final class ProjectBuild {
    private static final String REPORT = "report.json";

    private final ModProject project;
    private final NeutralResources resources;
    private final ProjectGenerator generator;

    /** JAR を消す範囲。1 つに絞ったときは、ほかのターゲットの JAR を残す。 */
    private final String jarSuffix;

    /** @param target ビルドするターゲット。null なら crossforge.toml にあるものすべて */
    ProjectBuild(Path root, String repository, String target) throws IOException {
        ModProject all = ModProject.load(root);
        this.project = target == null ? all : all.only(target);
        this.jarSuffix = target == null ? ".jar" : "-" + target + ".jar";
        this.resources = new NeutralResources(project);
        this.generator = new ProjectGenerator(repository);
    }

    List<Diagnostic> sync() throws IOException {
        return generator.generate(project, resources);
    }

    List<Diagnostic> ide() throws IOException {
        List<Diagnostic> warnings = sync();
        generator.generateIde(project);
        return warnings;
    }

    List<Diagnostic> build() throws IOException, InterruptedException {
        // 途中で失敗したときに前回の JAR と記録が残っていると、成功したように見える。版やターゲットを変える前の JAR も消す
        GeneratedFiles output = new GeneratedFiles(project.root(), project.root().resolve("build/crossforge"));
        for (String name : output.list()) {
            if (name.endsWith(jarSuffix)) {
                output.delete(name);
            }
        }
        output.delete(REPORT);

        CapabilityDb db = CapabilityDb.load(project.api()).orElseThrow(() -> new DiagnosticException(Diagnostic.error("CF1002",
                "crossforge.api " + project.api() + " には対応していません", project.at("\"" + project.api() + "\""), "例: api = \"2.0\"",
                "API 1（\"1.0\" や \"1.1\"）の MOD は、CrossForge 1.x の CLI でビルドします。API 2 に移す手順は、配布物の文書にあります")));
        stopOnErrors(missingDependencies());
        List<Diagnostic> diagnostics = new ArrayList<>(sync());

        GeneratedFiles logs = new GeneratedFiles(project.root(), project.work().resolve("logs"));
        // Gradle はビルドのフォルダの中に自由に書くので、起動する前にリンクが無いことを確かめる
        new GeneratedFiles(project.root(), ProjectGenerator.commonBuild(project)).rejectLinksInside();
        GradleRunner.run(project, ProjectGenerator.commonBuild(project), "classes", "", logs.file("common.log"), project.at("[crossforge]"));
        Path classes = ProjectGenerator.commonClasses(project);
        diagnostics.addAll(EntrypointCheck.check(classes, project.entrypoint(), project.at(project.entrypoint())));
        CommonCode code = CommonCode.scan(classes, "src/common/java");
        Map<String, String> required = requiredCapabilities(code);
        diagnostics.addAll(code.diagnostics());
        diagnostics.addAll(generator.checkGroups(project, resources, code.tags()));
        diagnostics.addAll(CapabilityCheck.check(db, project.targets().keySet(), required, code.guarded()));
        stopOnErrors(diagnostics);
        for (String task : generator.downgradeTasks(project)) {
            GradleRunner.run(project, ProjectGenerator.commonBuild(project), task, "", logs.file("common-" + task + ".log"), project.at("[crossforge]"));
        }

        for (String target : project.targets().keySet()) {
            Path build = project.targetBuild(target);
            new GeneratedFiles(project.root(), build).rejectLinksInside();
            try {
                GradleRunner.run(project, build, "build", Targets.rule("java-tool-options", target).toString(), logs.file(target + ".log"), project.at("\"" + target + "\""));
            } catch (DiagnosticException e) {
                diagnostics.addAll(e.diagnostics());
                continue;
            }
            Path jar = ProjectGenerator.modJar(project, target);
            List<Diagnostic> defects = new ArrayList<>(ArtifactCheck.check(jar, generator.commonClasses(project, target), build.resolve("generated/resources")));
            defects.addAll(DowngradeCheck.checkVersions(jar, Math.toIntExact((Long) Targets.rule("java", target))));
            diagnostics.addAll(defects);
            if (defects.isEmpty()) {
                output.write(project.artifact(target), Files.readAllBytes(jar));
                System.out.println("生成しました: " + output.file(project.artifact(target)));
            }
        }
        output.write(REPORT, report(db, required, diagnostics));
        stopOnErrors(diagnostics);
        return diagnostics;
    }

    /** 前提の MOD は、先にビルドしておく。コンパイルに使うクラスも、JAR と一緒にできる。 */
    private List<Diagnostic> missingDependencies() {
        List<Diagnostic> missing = new ArrayList<>();
        project.dependencies().forEach((id, dependency) -> {
            for (String target : project.targets().keySet()) {
                Path jar = project.root().resolve(dependency.jar(target)).normalize();
                if (!Files.isRegularFile(jar)) {
                    missing.add(Diagnostic.error("CF1008", "前提の MOD '" + id + "' の、" + target + " の JAR がありません", project.at("[dependencies." + id + "]"),
                            "先にビルドします: crossforge build --project " + project.root().resolve(dependency.path()).normalize() + " --target " + target,
                            "その MOD が " + target + " に対応していないなら、crossforge.toml から " + target + " を外します", "無いファイル: " + jar));
                }
            }
        });
        return missing;
    }

    /** 共通コードの呼び出しと、使っている中立リソースの種類から求める。 */
    private Map<String, String> requiredCapabilities(CommonCode code) throws IOException {
        Map<String, String> required = new TreeMap<>(code.required());
        resources.requiredCapabilities(project.id()).forEach(required::putIfAbsent);
        return required;
    }

    private static void stopOnErrors(List<Diagnostic> diagnostics) {
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) {
            throw new DiagnosticException(diagnostics);
        }
    }

    /** Capability の判定と診断の記録。 */
    private String report(CapabilityDb db, Map<String, String> required, List<Diagnostic> diagnostics) {
        JsonObject capabilities = new JsonObject();
        required.forEach((capability, location) -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("usedAt", location);
            project.targets().keySet().forEach(target -> entry.addProperty(target, CapabilityCheck.name(db, capability, target)));
            capabilities.add(capability, entry);
        });
        JsonArray messages = new JsonArray();
        diagnostics.forEach(d -> messages.add(d.toString()));
        JsonObject report = new JsonObject();
        report.addProperty("mod", project.id());
        report.addProperty("version", project.version());
        report.addProperty("api", project.api());
        report.add("capabilities", capabilities);
        report.add("diagnostics", messages);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(report) + "\n";
    }
}
