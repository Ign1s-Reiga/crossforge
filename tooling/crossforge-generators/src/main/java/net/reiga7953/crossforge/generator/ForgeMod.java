package net.reiga7953.crossforge.generator;

import com.google.gson.JsonObject;

import java.io.IOException;

/**
 * Forge 1.19 の @Mod クラス、META-INF/mods.toml、pack.mcmeta。
 *
 * @param loader         FML の版。mods.toml の loaderVersion の下限
 * @param resourceFormat リソースパックの形式の番号
 * @param dataFormat     データパックの形式の番号
 */
record ForgeMod(int loader, int resourceFormat, int dataFormat) implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        String className = gen.entrypointSimpleName() + "Forge" + gen.minecraftVersion().replace(".", "");
        gen.files().write(gen.entrypointSource(className), Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                package {{package}};

                import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
                import net.minecraftforge.fml.common.Mod;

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

        gen.files().write("generated/resources/META-INF/mods.toml", Templates.fill("""
                # crossforge が生成したファイル。手で編集しない
                modLoader = "javafml"
                loaderVersion = "[{{loader}},)"
                license = "{{license}}"

                [[mods]]
                modId = "{{id}}"
                version = "{{version}}"
                displayName = "{{name}}"

                [[dependencies.{{id}}]]
                modId = "crossforge2"
                mandatory = true
                versionRange = "{{range}}"
                ordering = "AFTER"
                side = "BOTH"

                [[dependencies.{{id}}]]
                modId = "minecraft"
                mandatory = true
                versionRange = "{{minecraft}}"
                ordering = "NONE"
                side = "BOTH"
                """,
                "loader", String.valueOf(loader),
                "license", gen.project().license(),
                "id", gen.project().id(),
                "version", gen.project().version(),
                "name", gen.project().name(),
                "range", gen.runtimeRange(),
                "minecraft", NeoForgeMod.sameSeries(gen.minecraftVersion())));

        // Forge 1.19 は、MOD の JAR の pack.mcmeta が無いとリソースを読まない
        JsonObject pack = new JsonObject();
        pack.addProperty("description", gen.project().name());
        pack.addProperty("pack_format", resourceFormat);
        pack.addProperty("forge:resource_pack_format", resourceFormat);
        pack.addProperty("forge:data_pack_format", dataFormat);
        gen.files().write("generated/resources/pack.mcmeta", Json.text(Json.object("pack", pack)));
    }
}
