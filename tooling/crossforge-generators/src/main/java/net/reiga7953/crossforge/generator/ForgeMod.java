package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;

/**
 * Forge（1.13.2 以降）の @Mod クラス、META-INF/mods.toml、pack.mcmeta。
 *
 * @param loader         FML の版。mods.toml の loaderVersion の下限
 * @param resourceFormat リソースパックの形式の番号
 * @param dataFormat     データパックの形式の番号
 */
record ForgeMod(String loader, long resourceFormat, long dataFormat) implements Generator {
    /** Minecraft が pack_format だけの pack.mcmeta を受け付ける、最後のリソースパックの番号（1.21.8）。 */
    private static final int LAST_SINGLE_FORMAT = 64;
    /** データパックの同じ番号（1.21.8）。 */
    private static final int LAST_SINGLE_DATA_FORMAT = 81;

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
                {{dependencies}}""",
                "loader", loader,
                "license", gen.project().license(),
                "id", gen.project().id(),
                "version", gen.project().version(),
                "name", gen.project().name(),
                "range", gen.runtimeRange(),
                "minecraft", NeoForgeMod.sameSeries(gen.minecraftVersion()),
                "dependencies", NeoForgeMod.dependencies(gen, "mandatory = true")));

        // MOD の JAR に pack.mcmeta が無いと、Forge はリソースを読まない
        JsonObject pack = new JsonObject();
        pack.addProperty("description", gen.project().name());
        if (resourceFormat > LAST_SINGLE_FORMAT) {
            // 1 つのファイルを、リソースパックとデータパックの両方として読む
            long min = resourceFormat;
            if (resourceFormat <= LAST_SINGLE_DATA_FORMAT) {
                // 1.21.9 から 1.21.11。この間の番号から始めると、データパックでは supported_formats が要り、リソースパックでは書けない。
                // 1 つ前の番号から始めると、どちらでも要る
                min = LAST_SINGLE_FORMAT;
                pack.addProperty("pack_format", min);
                JsonArray supported = new JsonArray();
                supported.add(min);
                supported.add(dataFormat);
                pack.add("supported_formats", supported);
            }
            pack.addProperty("min_format", min);
            pack.addProperty("max_format", dataFormat);
        } else {
            pack.addProperty("pack_format", resourceFormat);
            pack.addProperty("forge:resource_pack_format", resourceFormat);
            pack.addProperty("forge:data_pack_format", dataFormat);
        }
        gen.files().write("generated/resources/pack.mcmeta", Json.text(Json.object("pack", pack)));
    }
}
