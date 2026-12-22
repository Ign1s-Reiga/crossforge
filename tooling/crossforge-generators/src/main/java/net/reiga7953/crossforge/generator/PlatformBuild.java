package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;

import java.io.IOException;
import java.util.List;

/**
 * ターゲットの Gradle ビルド。骨組みは全ターゲットで同じで、Minecraft を用意するプラグインの部分だけが違う。
 * 新しいツールチェーンは {@link Toolchain} を実装して足す。
 */
record PlatformBuild(Toolchain toolchain) implements Generator {
    static final String MOD_JAR_FOLDER = "mod";

    /** Minecraft の開発環境を用意する Gradle プラグイン。 */
    interface Toolchain {
        /** crossforge.toml の [targets."..."] に書けるキー。 */
        List<String> settings();

        /** pluginManagement に足すリポジトリ。要らなければ空文字。 */
        String pluginRepository();

        /** plugins ブロックの中身。 */
        String plugin(ToolVersions versions);

        /** プラグインの設定。設定値が使えなければ {@link DiagnosticException} を投げる。 */
        String configuration(Generation gen);

        /** 実行時の名前空間になった JAR を作るタスク。 */
        String productionJar();

        /** ランタイムの JAR のうち、開発環境の名前空間に合うものの classifier。無ければ空文字。 */
        String runtimeClassifier();
    }

    /** 必須の設定値。無ければ CF1002 で止める。 */
    static String required(Generation gen, String key) {
        String value = gen.settings().get(key);
        if (value == null) {
            throw invalid(gen, key + " がありません", "例は examples/example-mod/crossforge.toml にあります");
        }
        return value;
    }

    static DiagnosticException invalid(Generation gen, String message, String help, String... moreHelp) {
        return new DiagnosticException(Diagnostic.error("CF1002",
                "[targets.\"" + gen.target() + "\"] " + message, gen.project().at("\"" + gen.target() + "\""), help, moreHelp));
    }

    @Override
    public void generate(Generation gen) throws IOException {
        for (String key : gen.settings().keySet()) {
            if (!toolchain.settings().contains(key)) {
                throw invalid(gen, key + " という設定はありません", "使える設定: " + String.join(", ", toolchain.settings()));
            }
        }
        String classifier = toolchain.runtimeClassifier();
        gen.files().write("settings.gradle.kts", Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                pluginManagement {
                    repositories {
                        {{pluginRepository}}
                        gradlePluginPortal()
                    }
                }

                plugins {
                    id("org.gradle.toolchains.foojay-resolver-convention") version "{{foojay}}"
                }

                rootProject.name = "{{target}}"

                includeBuild("../../common")
                """,
                "pluginRepository", toolchain.pluginRepository(),
                "foojay", gen.versions().get("foojay"),
                "target", gen.target()));
        gen.files().write("build.gradle.kts", Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                plugins {
                    {{plugin}}
                }

                version = "{{version}}"
                base.archivesName.set("{{id}}")

                java {
                    toolchain.languageVersion.set(JavaLanguageVersion.of({{java}}))
                }

                repositories {
                    maven("{{repository}}") {
                        content { includeGroup("net.reiga7953") }
                    }
                }

                {{configuration}}
                // 共通コードは common のビルドが作ったクラスファイルをそのまま使う。ここでは再コンパイルも変換もしない
                val commonClasses = files("../../common/{{commonClasses}}") {
                    builtBy(gradle.includedBuild("common").task(":classes"))
                }

                sourceSets.main {
                    java.setSrcDirs(listOf("generated/java"))
                    resources.setSrcDirs(listOf("generated/resources"))
                    output.dir(mapOf("builtBy" to commonClasses), "../../common/{{commonClasses}}")
                }

                dependencies {
                    compileOnly(commonClasses)
                    compileOnly("net.reiga7953:crossforge2-runtime-common:{{crossforge}}")
                    runtimeOnly("net.reiga7953:crossforge2-runtime-{{target}}:{{crossforge}}{{classifier}}")
                }

                // 配布する JAR。{{productionJar}} が共通コードまで書き換えても、ここで元のクラスファイルに戻す
                val modJar = tasks.register<Jar>("modJar") {
                    destinationDirectory.set(layout.buildDirectory.dir("{{modJarFolder}}"))
                    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
                    from(commonClasses)
                    from(zipTree(tasks.named<org.gradle.jvm.tasks.Jar>("{{productionJar}}").flatMap { it.archiveFile }))
                }

                tasks.assemble {
                    dependsOn(modJar)
                }

                // ./gradlew runClient -Dcrossforge.strict=true を、起動するゲームに伝える
                tasks.withType<JavaExec>().matching { it.name.startsWith("run") }.configureEach {
                    systemProperty("crossforge.strict", System.getProperty("crossforge.strict", "false"))
                }

                tasks.withType<JavaCompile>().configureEach {
                    options.encoding = "UTF-8"
                }

                tasks.withType<Jar>().configureEach {
                    isPreserveFileTimestamps = false
                    isReproducibleFileOrder = true
                }
                """,
                "plugin", toolchain.plugin(gen.versions()),
                "version", gen.project().version(),
                "id", gen.project().id(),
                "java", gen.javaVersion(),
                "repository", Templates.kotlin(gen.repository()),
                "configuration", toolchain.configuration(gen),
                "commonClasses", CommonBuild.CLASSES,
                "crossforge", gen.versions().get("crossforge"),
                "target", gen.target(),
                "productionJar", toolchain.productionJar(),
                "modJarFolder", MOD_JAR_FOLDER,
                "classifier", classifier.isEmpty() ? "" : ":" + classifier));
    }
}
