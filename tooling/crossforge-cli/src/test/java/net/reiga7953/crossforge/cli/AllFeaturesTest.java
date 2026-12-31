package net.reiga7953.crossforge.cli;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import net.reiga7953.crossforge.capability.CapabilityDb;
import net.reiga7953.crossforge.generator.NeutralResources;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;
import net.reiga7953.crossforge.verifier.CommonCode;
import net.reiga7953.crossforge2.api.CapabilityStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 見本の MOD（Showyard）が全部の Capability を使い、適合性テストがその結果を見ていること。
 * 足りないものは、足す場所と一緒に、まとめて出す。直し方の手順は {@code testkit/crossforge2-tck/README.md} にある。
 */
class AllFeaturesTest {
    /** 見た目なので、値の代わりに {@code client-log} か {@code screenshot <ファイル>} と書いてよいもの。増やす前に、値にできないかを考える。 */
    private static final Set<String> APPEARANCE = Set.of("content.model.item", "content.model.block", "item.colors", "particle.dust", "mob.model");
    /** 使えないターゲットで、手順が期待どおりのときに書く値。 */
    private static final String AS_EXPECTED = "as expected";
    private static final String FEATURES = "testkit/crossforge2-tck/features.json";
    private static final Path TCK = Path.of(System.getProperty("tck.folder"));

    @TempDir
    static Path classes;
    private static CapabilityDb db;
    private static ModProject project;
    private static NeutralResources resources;
    /** Capability と、それを確かめる期待値のキー。mod は Showyard が使うもの、tck は MOD のコードにもリソースにも表れないもの。 */
    private static Map<String, String> mod;
    private static Map<String, String> tck;

    @BeforeAll
    static void compile() throws IOException {
        db = CapabilityDb.load("2.0").orElseThrow();
        project = ModProject.load(TCK.resolve("showyard"));
        resources = new NeutralResources(project);
        // Map の型で読むと、同じ名前を 2 回書いたときに止まる
        Map<String, Map<String, String>> features = new Gson().fromJson(Files.readString(TCK.resolve("features.json")), new TypeToken<Map<String, Map<String, String>>>() { }.getType());
        mod = features.get("mod");
        tck = features.get("tck");
        List<String> arguments = new ArrayList<>(List.of("--release", "17", "-encoding", "UTF-8", "-cp", System.getProperty("java.class.path"), "-d", classes.toString()));
        arguments.addAll(javaFiles(project.commonJava()).stream().map(Path::toString).toList());
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, arguments.toArray(String[]::new)), "Showyard の共通ソースをコンパイルできません");
    }

    @Test
    void theModUsesEveryCapability() throws IOException {
        Map<String, String> used = new TreeMap<>(CommonCode.scan(classes, "src/common/java").required());
        resources.requiredCapabilities(project.id()).forEach(used::putIfAbsent);
        Set<String> names = new TreeSet<>(db.capabilities());
        names.addAll(used.keySet());
        names.addAll(mod.keySet());
        names.addAll(tck.keySet());
        List<String> problems = new ArrayList<>();
        for (String name : names) {
            if (!db.capabilities().contains(name)) {
                problems.add(name + ": 対応表に無い名前です。api-2.0.toml に行を足すか、" + FEATURES + " から消してください");
            } else if (used.containsKey(name) && tck.containsKey(name)) {
                problems.add(name + ": Showyard が使っています（" + used.get(name) + "）。" + FEATURES + " の tck から mod に移してください");
            } else if (used.containsKey(name) && !mod.containsKey(name)) {
                problems.add(name + ": Showyard が使っています（" + used.get(name) + "）が、結果を見ていません。" + FEATURES + " の mod に、確かめる期待値のキーを足してください");
            } else if (!used.containsKey(name) && mod.containsKey(name)) {
                problems.add(name + ": " + FEATURES + " の mod にありますが、Showyard のコードもリソースも使っていません。testkit/crossforge2-tck/showyard/src/common で使ってください");
            } else if (!used.containsKey(name) && !tck.containsKey(name)) {
                problems.add(name + ": Showyard が使っていません。testkit/crossforge2-tck/showyard/src/common で使い、適合性テストの手順と期待値を足して、そのキーを " + FEATURES + " の mod に足してください");
            }
        }
        report(problems);
    }

    @Test
    void everyCapabilityHasAnExpectedResult() throws IOException {
        Set<String> problems = new LinkedHashSet<>();
        Map<String, String> keys = new HashMap<>();
        Map<Path, JsonObject> files = new HashMap<>();
        StringBuilder steps = new StringBuilder();
        for (Path file : javaFiles(TCK.resolve("src/main/java"))) {
            steps.append(Files.readString(file));
        }
        for (Map.Entry<String, String> feature : Stream.of(mod, tck).flatMap(map -> map.entrySet().stream()).toList()) {
            String name = feature.getKey();
            String text = feature.getValue();
            String other = keys.put(text, name);
            if (other != null) {
                problems.add(name + ": キー '" + text + "' は " + other + " にも使っています。" + FEATURES + " で、どちらかを別のキーに替えてください");
            }
            String[] words = text.split(" ");
            if (APPEARANCE.contains(name) && (text.equals("client-log") || words.length == 2 && words[0].equals("screenshot"))) {
                if (words.length == 2 && !steps.toString().contains(".screenshot(\"" + words[1] + "\")")) {
                    problems.add(name + ": 写真 " + words[1] + " を撮る手順がありません。testkit/crossforge2-tck/src/main/java の手順に client.screenshot(\"" + words[1] + "\") を足すか、" + FEATURES + " を直してください");
                }
                continue;
            }
            if (words.length != 2 || !words[0].endsWith(".json")) {
                problems.add(name + ": " + FEATURES + " の '" + text + "' は、'<期待値のファイル>.json <キー>' の形ではありません。client-log と screenshot を書けるのは、見た目の "
                        + new TreeSet<>(APPEARANCE) + " だけです");
                continue;
            }
            if (!db.capabilities().contains(name)) {
                continue;
            }
            for (String target : Targets.ids()) {
                String own = target + "/" + words[0];
                String path = Files.exists(TCK.resolve("expected").resolve(own)) ? own : words[0];
                JsonElement value = read(files, TCK.resolve("expected").resolve(path)).get(words[1]);
                String where = "testkit/crossforge2-tck/expected/" + path;
                if (db.find(name, target).status() == CapabilityStatus.UNSUPPORTED) {
                    if (value != null && !(value.isJsonPrimitive() && value.getAsString().equals(AS_EXPECTED))) {
                        problems.add(name + ": " + target + " では unsupported なのに、" + where + " の '" + words[1] + "' に値があります。このターゲットの期待値からキーを外すか、api-2.0.toml の状態を直してください");
                    }
                } else if (value == null || isEmpty(value)) {
                    problems.add(name + ": " + where + (value == null ? " に '" + words[1] + "' がありません" : " の '" + words[1] + "' の値が空です")
                            + "。手順と期待値を足すか、" + FEATURES + " のキーを直してください");
                }
            }
        }
        report(problems);
    }

    @Test
    void theModHasEveryKindOfResource() throws IOException {
        List<String> problems = new ArrayList<>();
        for (NeutralResources.Kind kind : NeutralResources.Kind.values()) {
            if (resources.all(kind).isEmpty()) {
                problems.add(kind + ": この種類のリソースが 1 つもありません。testkit/crossforge2-tck/showyard/src/common/resources/crossforge に足してください（置き場所は NeutralResources.Kind にある）");
            }
        }
        report(problems);
    }

    @Test
    void theCatalogueExplainsEveryCapability() throws Exception {
        List<String> problems = new ArrayList<>();
        Set<String> listed = new TreeSet<>();
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, getClass().getClassLoader())) {
            Field names = Class.forName("com.example.showyard.Catalogue", true, loader).getDeclaredField("NAMES");
            names.setAccessible(true);
            for (String name : (String[]) names.get(null)) {
                if (!listed.add(name)) {
                    problems.add(name + ": Catalogue.java の NAMES に 2 回あります。1 つにしてください");
                } else if (!db.capabilities().contains(name)) {
                    problems.add(name + ": 対応表に無い名前が、Catalogue.java の NAMES にあります。消してください");
                }
            }
        }
        for (String name : db.capabilities()) {
            if (!listed.contains(name)) {
                problems.add(name + ": testkit/crossforge2-tck/showyard の Catalogue.java の NAMES にありません。足してください");
            }
        }
        for (String language : List.of("en_us", "ja_jp")) {
            JsonObject texts = read(new HashMap<>(), project.neutralResources().resolve("lang/" + language + ".json"));
            for (String name : db.capabilities()) {
                List<String> missing = Stream.of("", ".try.1", ".try.2").map(end -> "feature.showyard." + name + end)
                        .filter(key -> !texts.has(key) || texts.get(key).getAsString().isBlank()).toList();
                if (!missing.isEmpty()) {
                    problems.add(name + ": testkit/crossforge2-tck/showyard の lang/" + language + ".json に、目録の文がありません: " + String.join(", ", missing));
                }
            }
        }
        report(problems);
    }

    private static void report(Collection<String> problems) {
        assertTrue(problems.isEmpty(), () -> "全機能の見本 MOD に、足し忘れが " + problems.size() + " 個あります。手順は testkit/crossforge2-tck/README.md の「Capability を足したとき」\n- "
                + String.join("\n- ", problems) + "\n");
    }

    private static JsonObject read(Map<Path, JsonObject> files, Path file) throws IOException {
        if (!files.containsKey(file)) {
            files.put(file, Files.exists(file) ? JsonParser.parseString(Files.readString(file)).getAsJsonObject() : new JsonObject());
        }
        return files.get(file);
    }

    private static boolean isEmpty(JsonElement value) {
        return value.isJsonNull() || value.isJsonArray() && value.getAsJsonArray().isEmpty() || value.isJsonObject() && value.getAsJsonObject().isEmpty()
                || value.isJsonPrimitive() && value.getAsString().isEmpty();
    }

    private static List<Path> javaFiles(Path folder) throws IOException {
        try (Stream<Path> walk = Files.walk(folder)) {
            return walk.filter(file -> file.toString().endsWith(".java")).sorted().toList();
        }
    }
}
