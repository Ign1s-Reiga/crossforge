package net.reiga7953.crossforge.generator;

import java.util.List;

/**
 * ModDevGradle の legacyforge プラグイン（NeoForge 1.20.1）。開発時の名前と実行時の名前（SRG）が違うので、
 * 配るのは名前を変換した JAR。開発環境で動かすときは、逆に、ランタイムの名前を開発時のものに戻す（modRuntimeOnly）。
 */
record LegacyForge() implements PlatformBuild.Toolchain {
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
        return "id(\"net.neoforged.moddev.legacyforge\") version \"" + versions.get("moddevgradle") + "\"";
    }

    @Override
    public String configuration(Generation gen) {
        return Templates.fill("""
                legacyForge {
                    enable { neoForgeVersion = "{{minecraft}}-{{neoforge}}" }
                    runs {
                        create("client") { client() }
                        create("server") { server() }
                    }
                    mods {
                        create("{{id}}") { sourceSet(sourceSets.main.get()) }
                    }
                }
                """,
                "minecraft", gen.minecraftVersion(),
                "neoforge", PlatformBuild.required(gen, "neoforge"),
                "id", gen.project().id());
    }

    @Override
    public String productionJar() {
        return "tasks.named<org.gradle.api.tasks.bundling.AbstractArchiveTask>(\"reobfJar\").flatMap { it.archiveFile }";
    }

    @Override
    public String runtimeDependency(String notation) {
        return "\"modRuntimeOnly\"(\"" + notation + "\")";
    }
}
