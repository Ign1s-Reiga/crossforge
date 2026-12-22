package net.reiga7953.crossforge.generator;

import java.io.IOException;

/** NeoForge の @Mod クラスと META-INF/neoforge.mods.toml。pack.mcmeta はローダーが補う。 */
record NeoForgeMod() implements Generator {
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

        gen.files().write("generated/resources/META-INF/neoforge.mods.toml", Templates.fill("""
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
                type = "required"
                versionRange = "{{range}}"
                ordering = "AFTER"
                side = "BOTH"

                [[dependencies.{{id}}]]
                modId = "minecraft"
                type = "required"
                versionRange = "{{minecraft}}"
                ordering = "NONE"
                side = "BOTH"
                """,
                "license", gen.project().license(),
                "id", gen.project().id(),
                "version", gen.project().version(),
                "name", gen.project().name(),
                "range", gen.runtimeRange(),
                "minecraft", sameSeries(gen.minecraftVersion())));
    }

    /** 26.2 なら [26.2,26.3)。修正版（26.2.1 など）は受け入れ、次の系列は拒否する。 */
    static String sameSeries(String version) {
        int dot = version.lastIndexOf('.');
        int next = Integer.parseInt(version.substring(dot + 1)) + 1;
        return "[" + version + "," + version.substring(0, dot + 1) + next + ")";
    }
}
