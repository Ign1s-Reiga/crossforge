package net.reiga7953.crossforge.generator;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import net.reiga7953.crossforge.content.ContentDb;
import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** src/common/resources/crossforge/ にある中立形式のコンテンツ定義。 */
public final class NeutralResources {
    /** 中立リソースの種類。 */
    public enum Kind {
        LANG("lang/", ".json", "content.lang"),
        ITEM_MODEL("models/item/", ".json", "content.model.item"),
        BLOCK_MODEL("models/block/", ".json", "content.model.block"),
        BLOCK_STATE("blockstates/", ".json", "block.state"),
        RECIPE("recipes/", ".json", "content.recipe.crafting"),
        VALUES("values/", ".json", "values.table"),
        ORE("ores/", ".json", "worldgen.ore"),
        PLANT("plants/", ".json", "worldgen.plant"),
        SOUND("sounds/", ".json", "registry.sound"),
        ENTITY_MODEL("entity_models/", ".json", "mob.model"),
        SPAWN("spawns/", ".json", "mob.spawn"),
        TEXTURE("textures/", ".png", null);

        private final String folder;
        private final String extension;
        private final String capability;

        /** @param capability この種類を使うときに必要な Capability。無ければ null */
        Kind(String folder, String extension, String capability) {
            this.folder = folder;
            this.extension = extension;
            this.capability = capability;
        }
    }

    /** @param name 種類のフォルダから見た、拡張子を除いたパス */
    public record Resource(String name, Path file, String location) {
        JsonObject json() throws IOException {
            try {
                return JsonParser.parseString(ModProject.withoutBom(Files.readString(file))).getAsJsonObject();
            } catch (JsonParseException e) {
                Matcher line = LINE.matcher(String.valueOf(e.getMessage()));
                throw new DiagnosticException(Diagnostic.error("CF1303", "JSON として読み込めません", location + (line.find() ? ":" + line.group(1) : ""),
                        "この行か直前の行の、引用符、カンマ、括弧の対応を確かめます"));
            } catch (IllegalStateException e) {
                throw new DiagnosticException(Diagnostic.error("CF1303", "最上位が JSON のオブジェクトではありません", location, "全体を { } で囲みます"));
            } catch (CharacterCodingException e) {
                throw new DiagnosticException(Diagnostic.error("CF1303", "UTF-8 として読み込めません", location, "文字コードを UTF-8 にして保存し直します"));
            }
        }

        /** 項目名か値として text が書かれている場所。 */
        String at(String text) {
            return Diagnostic.locate(file, location, "\"" + text + "\"");
        }

        /**
         * 項目が書かれている場所。同じ名前や値が何度も出る、並びの中の項目に使う。
         *
         * @param path "$.results[0].count" のような JSON のパス。無ければ、書かれている中でいちばん近い親
         */
        String atPath(String path) {
            int line = 1;
            try (JsonReader reader = new JsonReader(new StringReader(ModProject.withoutBom(Files.readString(file))))) {
                reader.setStrictness(Strictness.LENIENT);
                for (JsonToken token = reader.peek(); token != JsonToken.END_DOCUMENT; token = reader.peek()) {
                    switch (token) {
                        case BEGIN_OBJECT, BEGIN_ARRAY, NAME, STRING, NUMBER, BOOLEAN, NULL -> {
                            if (token == JsonToken.NAME) {
                                reader.nextName();
                            }
                            String here = reader.getPath();
                            if (path.equals(here) || path.startsWith(here + ".") || path.startsWith(here + "[")) {
                                Matcher found = LINE.matcher(reader.toString());
                                line = found.find() ? Integer.parseInt(found.group(1)) : line;
                            }
                            if (token == JsonToken.BEGIN_OBJECT) {
                                reader.beginObject();
                            } else if (token == JsonToken.BEGIN_ARRAY) {
                                reader.beginArray();
                            } else if (token != JsonToken.NAME) {
                                reader.skipValue();
                            }
                        }
                        case END_OBJECT -> reader.endObject();
                        default -> reader.endArray();
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return location + ":" + line;
        }
    }

    /** Gson の例外の文章から行番号を取り出す。 */
    private static final Pattern LINE = Pattern.compile("at line (\\d+)");
    // Id のパスと同じ形。どのターゲットでも有効なものに限る
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+(/[a-z0-9_]+)*");

    private final Map<Kind, Map<String, Resource>> resources = new EnumMap<>(Kind.class);

    public NeutralResources(ModProject project) throws IOException {
        for (Kind kind : Kind.values()) {
            resources.put(kind, new TreeMap<>());
        }
        Path root = project.neutralResources();
        if (!Files.isDirectory(root)) {
            return;
        }
        List<Diagnostic> errors = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(Files::isRegularFile).filter(file -> !ignored(root.relativize(file))).sorted().toList()) {
                String path = root.relativize(file).toString().replace('\\', '/');
                String location = project.root().relativize(file).toString().replace('\\', '/');
                Kind kind = Stream.of(Kind.values())
                        .filter(k -> path.startsWith(k.folder) && path.endsWith(k.extension))
                        .findFirst().orElse(null);
                if (kind == null) {
                    errors.add(Diagnostic.error("CF1302", "この種類の中立リソースには対応していません", location,
                            "置ける場所: " + Stream.of(Kind.values()).map(k -> k.folder + "*" + k.extension).collect(Collectors.joining(", "))));
                    continue;
                }
                String name = path.substring(kind.folder.length(), path.length() - kind.extension.length());
                if (NAME.matcher(name).matches()) {
                    resources.get(kind).put(name, new Resource(name, file, location));
                } else {
                    errors.add(Diagnostic.error("CF1302", "ファイル名に使えるのは小文字、数字、アンダースコアだけです", location,
                            "ファイル名はそのまま登録名になります。例: copper_hammer" + kind.extension));
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new DiagnosticException(errors);
        }
    }

    /**
     * OS やツールが作るファイル（.DS_Store、._*、.gitkeep、.thumbnails/ の中、Thumbs.db、desktop.ini）。作者が置いたリソースではない。
     *
     * @param path 中立リソースのフォルダから見たパス
     */
    private static boolean ignored(Path path) {
        for (Path name : path) {
            if (name.toString().startsWith(".")) {
                return true;
            }
        }
        String name = path.getFileName().toString();
        return name.equalsIgnoreCase("Thumbs.db") || name.equalsIgnoreCase("desktop.ini");
    }

    public List<Resource> all(Kind kind) {
        return List.copyOf(resources.get(kind).values());
    }

    /**
     * 使っている中立リソースに必要な Capability と、それを使っているファイルの 1 つ。JSON を読めることを確かめたあとで呼ぶ。
     *
     * @param modId type の名前空間がこれなら、機械のレシピ
     */
    public Map<String, String> requiredCapabilities(String modId) throws IOException {
        Map<String, String> required = new TreeMap<>();
        ContentDb content = new ContentDb();
        for (Kind kind : Kind.values()) {
            for (Resource used : all(kind)) {
                String capability = kind != Kind.RECIPE ? kind.capability : MachineRecipes.isMachine(used.json(), modId) ? "recipe.machine"
                        : used.json().get("type").getAsString().equals("crossforge:smelting") ? "content.recipe.smelting" : kind.capability;
                if (capability != null) {
                    required.putIfAbsent(capability, used.location());
                }
                if (kind == Kind.RECIPE && Recipes.usesGroup(used.json(), modId, content)) {
                    required.putIfAbsent("content.recipe.group", used.location());
                }
            }
        }
        return required;
    }

    boolean has(Kind kind, String name) {
        return resources.get(kind).containsKey(name);
    }
}
