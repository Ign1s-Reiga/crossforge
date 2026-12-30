package net.reiga7953.crossforge.generator;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.stream.Collectors;

/**
 * 1.12.2 の Forge の @Mod クラス、mcmod.info、pack.mcmeta。
 *
 * @param packFormat リソースパックの形式の番号
 */
record OldForgeMod(long packFormat) implements Generator {
    @Override
    public void generate(Generation gen) throws IOException {
        String className = gen.entrypointSimpleName() + "Forge" + gen.minecraftVersion().replace(".", "");
        gen.files().write(gen.entrypointSource(className), Templates.fill("""
                // crossforge が生成したファイル。手で編集しない
                package {{package}};

                import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
                import net.minecraftforge.fml.common.Mod;
                import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

                @Mod(modid = "{{id}}", name = "{{name}}", version = "{{version}}",
                        acceptedMinecraftVersions = "[{{minecraft}}]",
                        dependencies = "required-after:crossforge2@{{range}}{{dependencies}}")
                public final class {{class}} {
                    @Mod.EventHandler
                    public void preInit(FMLPreInitializationEvent event) {
                        CrossForgeRuntime.get().initialize("{{id}}", "{{api}}", new {{entrypoint}}());
                    }
                }
                """,
                "package", gen.entrypointPackage(),
                "id", gen.project().id(),
                "name", gen.project().name(),
                "version", gen.project().version(),
                "minecraft", gen.minecraftVersion(),
                "range", gen.runtimeRange(),
                "dependencies", gen.project().dependencies().entrySet().stream()
                        .map(entry -> ";required-after:" + entry.getKey() + "@" + entry.getValue().range()).collect(Collectors.joining()),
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

        packMcmeta(gen, packFormat);
    }

    /** 番号が 1 つだけの pack.mcmeta。 */
    static void packMcmeta(Generation gen, long packFormat) throws IOException {
        JsonObject pack = new JsonObject();
        pack.addProperty("description", gen.project().name());
        pack.addProperty("pack_format", packFormat);
        gen.files().write("generated/resources/pack.mcmeta", Json.text(Json.object("pack", pack)));
    }
}
