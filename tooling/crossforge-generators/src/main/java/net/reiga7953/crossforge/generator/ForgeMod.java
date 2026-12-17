package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;

/**
 * 旧 Forge の @Mod クラス、mcmod.info、pack.mcmeta。
 *
 * @param fmlPackage FML のパッケージ。1.8 以降は net.minecraftforge.fml、1.7.10 は cpw.mods.fml
 * @param packFormat リソースパックの形式番号。2 以下では言語ファイル名が en_US.lang の形になる
 */
record ForgeMod(String fmlPackage, int packFormat) implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        String className = gen.entrypointSimpleName() + "Forge" + gen.minecraftVersion().replace(".", "");
        gen.files().write(gen.entrypointSource(className), Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                package {{package}};

                import net.reiga7953.crossforge.runtime.CrossForgeRuntime;
                import {{fml}}.common.Mod;
                import {{fml}}.common.event.FMLPreInitializationEvent;

                @Mod(modid = "{{id}}", name = "{{name}}", version = "{{version}}",
                        acceptedMinecraftVersions = "[{{minecraft}}]",
                        dependencies = "required-after:crossforge@{{range}}")
                public final class {{class}} {
                    @Mod.EventHandler
                    public void preInit(FMLPreInitializationEvent event) {
                        CrossForgeRuntime.get().initialize("{{id}}", "{{api}}", new {{entrypoint}}());
                    }
                }
                """,
                "package", gen.entrypointPackage(),
                "fml", fmlPackage,
                "id", gen.project().id(),
                "name", gen.project().name(),
                "version", gen.project().version(),
                "minecraft", gen.minecraftVersion(),
                "range", gen.runtimeRange(),
                "class", className,
                "api", gen.project().api(),
                "entrypoint", gen.project().entrypoint()));

        JsonObject mod = new JsonObject();
        mod.addProperty("modid", gen.project().id());
        mod.addProperty("name", gen.project().name());
        mod.addProperty("version", gen.project().version());
        mod.addProperty("mcversion", gen.minecraftVersion());
        JsonArray mods = new JsonArray();
        mods.add(mod);
        gen.files().write("generated/resources/mcmod.info", Json.text(mods));

        JsonObject pack = new JsonObject();
        pack.addProperty("description", gen.project().name());
        pack.addProperty("pack_format", packFormat);
        gen.files().write("generated/resources/pack.mcmeta", Json.text(Json.object("pack", pack)));
    }
}
