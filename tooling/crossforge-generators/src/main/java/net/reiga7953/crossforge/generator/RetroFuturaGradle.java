package net.reiga7953.crossforge.generator;

import java.util.List;

/**
 * RetroFuturaGradle（1.7.10 と 1.12.2 に対応）。Forge の版はプラグインが Minecraft のバージョンごとに固定している。
 * その版はバージョンカタログに、ターゲット名から記号を除いた別名（forge1122）で書く。crossforge.toml の値がこれと違えばエラーにする。
 */
record RetroFuturaGradle() implements PlatformBuild.Toolchain {
    @Override
    public List<String> settings() {
        return List.of("forge", "mcp", "toolchain");
    }

    @Override
    public String pluginRepository() {
        return "maven(\"https://nexus.gtnewhorizons.com/repository/public/\") "
                + "{ content { includeGroupByRegex(\"com\\\\.gtnewhorizons(\\\\..+)?\") } }";
    }

    @Override
    public String plugin(ToolVersions versions) {
        return "id(\"com.gtnewhorizons.retrofuturagradle\") version \"" + versions.get("retrofuturagradle") + "\"";
    }

    @Override
    public String configuration(Generation gen) {
        String toolchain = gen.settings().getOrDefault("toolchain", "retrofuturagradle");
        if (!toolchain.equals("retrofuturagradle")) {
            throw PlatformBuild.invalid(gen, "toolchain '" + toolchain + "' には対応していません", "使える値: retrofuturagradle");
        }
        String forgeVersion = gen.versions().get(gen.target().replaceAll("[-.]", ""));
        if (!PlatformBuild.required(gen, "forge").equals(forgeVersion)) {
            throw PlatformBuild.invalid(gen, "forge " + gen.settings().get("forge") + " は使えません",
                    "RetroFuturaGradle が対応する版は " + forgeVersion + " だけです",
                    "これはビルドに使う版です。できた JAR は、より新しい Forge " + gen.minecraftVersion() + " にも入れられます");
        }
        String mcp = PlatformBuild.required(gen, "mcp");
        int separator = mcp.indexOf('_');
        if (separator < 0) {
            throw PlatformBuild.invalid(gen, "mcp の値が不正です: " + mcp, "例: stable_39");
        }
        return Templates.fill("""
                minecraft {
                    mcVersion.set("{{minecraft}}")
                    mcpMappingChannel.set("{{channel}}")
                    mcpMappingVersion.set("{{mapping}}")
                }
                """,
                "minecraft", gen.minecraftVersion(),
                "channel", mcp.substring(0, separator),
                "mapping", mcp.substring(separator + 1));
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
