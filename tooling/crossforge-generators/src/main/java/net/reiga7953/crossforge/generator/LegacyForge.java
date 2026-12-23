package net.reiga7953.crossforge.generator;

import java.util.List;

/**
 * ModDevGradle の legacyforge プラグイン（Forge 1.17 から 1.20.1）。開発時の名前と実行時の名前（SRG）が違うので、
 * 配るのは名前を変換した JAR。開発環境で動かすときは、ランタイムも開発時の名前の JAR（classifier が dev）を使う。
 */
record LegacyForge() implements PlatformBuild.Toolchain {
    @Override
    public List<String> settings() {
        return List.of("forge");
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
                    version = "{{minecraft}}-{{forge}}"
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
                "forge", PlatformBuild.required(gen, "forge"),
                "id", gen.project().id());
    }

    @Override
    public String productionJar() {
        return "reobfJar";
    }

    @Override
    public String runtimeClassifier() {
        return "dev";
    }
}
