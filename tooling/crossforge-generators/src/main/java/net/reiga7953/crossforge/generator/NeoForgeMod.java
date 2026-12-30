package net.reiga7953.crossforge.generator;

import java.io.IOException;
import java.util.stream.Collectors;
import net.reiga7953.crossforge.project.Targets;

/**
 * NeoForge の @Mod クラスと、MOD のメタデータ。pack.mcmeta は、1.20.4 からは無くてもローダーが読む。
 *
 * @param file META-INF/ の中のファイル名。1.20.4 までは mods.toml、1.20.5 からは neoforge.mods.toml
 * @param required 必須の依存を表す行。1.20.3 までのローダーは mandatory、1.20.4 からは type を読む
 */
record NeoForgeMod(String file, String required) implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        String className = gen.entrypointSimpleName() + "NeoForge" + gen.minecraftVersion().replace(".", "");
        gen.files().write(gen.entrypointSource(className), Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                package {{package}};

                import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
                import net.neoforged.fml.common.Mod;

                @Mod("{{id}}")
                public final class {{class}} {
                    public {{class}}() {
                        CrossForgeRuntime.get().initialize("{{id}}", "{{api}}", new {{entrypoint}}());
                    }
                }
                """,
                "package", gen.entrypointPackage(),
                "id", gen.project().id(),
                "class", className,
                "api", gen.project().api(),
                "entrypoint", gen.project().entrypoint()));

        gen.files().write("generated/resources/META-INF/" + file, Templates.fill("""
                # crossforge が生成したファイル。手で編集しない
                modLoader = "javafml"
                loaderVersion = "[1,)"
                license = "{{license}}"

                [[mods]]
                modId = "{{id}}"
                version = "{{version}}"
                displayName = "{{name}}"

                [[dependencies.{{id}}]]
                modId = "crossforge2"
                {{required}}
                versionRange = "{{range}}"
                ordering = "AFTER"
                side = "BOTH"

                [[dependencies.{{id}}]]
                modId = "minecraft"
                {{required}}
                versionRange = "{{minecraft}}"
                ordering = "NONE"
                side = "BOTH"
                {{dependencies}}""",
                "license", gen.project().license(),
                "id", gen.project().id(),
                "required", required,
                "version", gen.project().version(),
                "name", gen.project().name(),
                "range", gen.runtimeRange(),
                "minecraft", sameSeries(gen.minecraftVersion()),
                "dependencies", dependencies(gen, required)));
    }

    /** 前提にするほかの MOD。mods.toml の形は、Forge と同じ。 */
    static String dependencies(Generation gen, String required) {
        return gen.project().dependencies().entrySet().stream().map(entry -> Templates.fill("""

                [[dependencies.{{id}}]]
                modId = "{{mod}}"
                {{required}}
                versionRange = "{{range}}"
                ordering = "AFTER"
                side = "BOTH"
                """,
                "id", gen.project().id(),
                "mod", entry.getKey(),
                "required", required,
                "range", entry.getValue().range())).collect(Collectors.joining());
    }

    /** 26.2 なら [26.2,26.3)。修正版（26.2.1 など）は受け入れ、次の系列は拒否する。修正版が別のターゲットなら、26.1 は [26.1,26.1.1)。 */
    static String sameSeries(String version) {
        boolean patched = Targets.ids().stream().anyMatch(id -> id.substring(id.indexOf('-') + 1).startsWith(version + "."));
        String full = patched ? version + ".0" : version;
        int dot = full.lastIndexOf('.');
        int next = Integer.parseInt(full.substring(dot + 1)) + 1;
        return "[" + version + "," + full.substring(0, dot + 1) + next + ")";
    }
}
