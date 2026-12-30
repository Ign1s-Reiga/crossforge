package net.reiga7953.crossforge.generator;

import java.util.List;

/** ModDevGradle。開発時の名前がそのまま実行時の名前なので、JAR の変換は無い。 */
record ModDevGradle() implements PlatformBuild.Toolchain {
    @Override
    public List<String> settings() {
        return List.of("neoforge");
    }

    @Override
    public String pluginRepository() {
        return "";
    }

    @Override
    public String plugin(ToolVersions versions) {
        return "id(\"net.neoforged.moddev\") version \"" + versions.get("moddevgradle") + "\"";
    }

    @Override
    public String configuration(Generation gen) {
        return Templates.fill("""
                neoForge {
                    version = "{{neoforge}}"
                    runs {
                        create("client") { client() }
                        create("server") { server() }
                    }
                    mods {
                        create("{{id}}") { sourceSet(sourceSets.main.get()) }
                    }
                }
                """,
                "neoforge", PlatformBuild.required(gen, "neoforge"),
                "id", gen.project().id());
    }

    @Override
    public String productionJar() {
        return "tasks.jar.flatMap { it.archiveFile }";
    }

    @Override
    public String runtimeDependency(String notation) {
        return "runtimeOnly(\"" + notation + "\")";
    }
}
