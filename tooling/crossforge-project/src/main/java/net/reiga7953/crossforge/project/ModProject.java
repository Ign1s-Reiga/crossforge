package net.reiga7953.crossforge.project;

import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlPosition;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * crossforge.toml の内容。値は生成するソースとビルドスクリプトに埋め込まれるため、
 * 読み込み時に形を検証し、ここを通った値は引用符で囲むだけで安全に埋め込める。
 *
 * @param targets ターゲット名から設定への対応。書かれた順を保つ
 */
public record ModProject(Path root, String id, String name, String version, String entrypoint, String license,
                         String api, List<String> modules, Map<String, Map<String, String>> targets) {
    public static final String FILE = "crossforge.toml";

    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_]{1,63}");
    /** Minecraft、ローダー、CrossForge が使う ID。MOD の ID にすると、登録やリソースがぶつかる。 */
    private static final Set<String> RESERVED_IDS = Set.of("cf", "crossforge", "crossforge2", "minecraft", "mcp", "fml", "forge", "neoforge");
    private static final Pattern VERSION = Pattern.compile("[0-9A-Za-z][0-9A-Za-z._+-]*");
    private static final Pattern CLASS_NAME = Pattern.compile("([A-Za-z_][A-Za-z0-9_]*\\.)+[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern API_VERSION = Pattern.compile("[0-9]+\\.[0-9]+");
    private static final Pattern TEXT = Pattern.compile("[^\"$\\\\\\p{Cntrl}]+");
    private static final Pattern MODULE = Pattern.compile("[a-z][a-z-]*");
    // 生成先のフォルダ名になるため、区切り文字や .. を含む名前はここで弾く
    private static final Pattern TARGET = Pattern.compile("[a-z]+-[0-9]+(\\.[0-9]+)*");
    private static final Pattern SETTING = Pattern.compile("[a-z]+");

    public Path commonJava() {
        return root.resolve("src/common/java");
    }

    /** crossforge.api に書いた版で、since の版から入った機能を使えるか。 */
    public boolean hasApi(String since) {
        String[] used = api.split("\\.");
        String[] needed = since.split("\\.");
        return used[0].equals(needed[0]) && Integer.parseInt(used[1]) >= Integer.parseInt(needed[1]);
    }

    /** 中立形式のコンテンツ定義の置き場所。 */
    public Path neutralResources() {
        return root.resolve("src/common/resources/crossforge");
    }

    /** 生成物の置き場所。VCS の対象外。 */
    public Path work() {
        return root.resolve(".crossforge");
    }

    public Path targetBuild(String target) {
        return work().resolve("targets").resolve(target);
    }

    /** crossforge.toml のうち、text が書かれている場所。 */
    public String at(String text) {
        return Diagnostic.locate(root.resolve(FILE), FILE, text);
    }

    public static ModProject load(Path root) throws IOException {
        Path file = root.resolve(FILE);
        if (!Files.isRegularFile(file)) {
            throw new DiagnosticException(Diagnostic.error("CF1003", FILE + " が見つかりません", file.toString(),
                    "MOD のフォルダで実行するか、--project <MOD のフォルダ> を指定します"));
        }
        String text;
        try {
            text = Files.readString(file);
        } catch (CharacterCodingException e) {
            throw new DiagnosticException(Diagnostic.error("CF1003", FILE + " を UTF-8 として読み込めません", FILE,
                    "文字コードを UTF-8 にして保存し直します"));
        }
        return new Reader(Toml.parse(withoutBom(text))).read(root.toAbsolutePath().normalize());
    }

    /** Windows のメモ帳などが UTF-8 の先頭に付ける BOM を除く。TOML と JSON の読み込みは BOM を受け付けない。 */
    public static String withoutBom(String text) {
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    private static final class Reader {
        private final TomlParseResult toml;
        private final List<Diagnostic> errors = new ArrayList<>();

        Reader(TomlParseResult toml) {
            this.toml = toml;
        }

        ModProject read(Path root) {
            toml.errors().forEach(e -> errors.add(Diagnostic.error("CF1003", "TOML の書式が不正です: " + e.getMessage(), at(e.position()),
                    "文字列は \" で囲み、ターゲット名は [targets.\"neoforge-26.2\"] のように書きます")));
            stopOnErrors();
            String id = string("mod.id", MOD_ID);
            if (RESERVED_IDS.contains(id)) {
                errors.add(Diagnostic.error("CF1002", "mod.id に '" + id + "' は使えません", at(toml.inputPositionOf("mod.id")),
                        "Minecraft、ローダー、CrossForge が使う ID です。MOD に合わせた名前にします。例: id = \"mymod\""));
            }
            ModProject project = new ModProject(root,
                    id, string("mod.name", TEXT), string("mod.version", VERSION),
                    string("mod.entrypoint", CLASS_NAME), string("mod.license", TEXT),
                    string("crossforge.api", API_VERSION), modules(), targets());
            stopOnErrors();
            return project;
        }

        private String string(String key, Pattern pattern) {
            return check(key, toml.get(key), toml.inputPositionOf(key), pattern);
        }

        private String check(String key, Object value, TomlPosition position, Pattern pattern) {
            if (value == null) {
                errors.add(Diagnostic.error("CF1002", key + " がありません", FILE, "使える形: " + pattern));
            } else if (!(value instanceof String text) || !pattern.matcher(text).matches()) {
                errors.add(Diagnostic.error("CF1002", key + " の値が不正です: " + value, at(position), "使える形: " + pattern));
            } else {
                return text;
            }
            return "";
        }

        private List<String> modules() {
            List<String> modules = new ArrayList<>();
            Object value = toml.get("crossforge.modules");
            if (!(value instanceof TomlArray array)) {
                errors.add(Diagnostic.error("CF1002", "crossforge.modules に使う API モジュールの一覧が必要です", FILE,
                        "例: modules = [\"core\", \"registry\"]"));
                return modules;
            }
            for (Object module : array.toList()) {
                modules.add(check("crossforge.modules", module, toml.inputPositionOf("crossforge.modules"), MODULE));
            }
            return modules;
        }

        private Map<String, Map<String, String>> targets() {
            Map<String, Map<String, String>> targets = new LinkedHashMap<>();
            TomlTable table = toml.getTable("targets");
            if (table == null || table.isEmpty()) {
                errors.add(Diagnostic.error("CF1002", "[targets.\"<ターゲット名>\"] が 1 つも無いため、生成するものがありません", FILE,
                        "例: [targets.\"neoforge-26.2\"]"));
                return targets;
            }
            for (String target : table.keySet()) {
                check("ターゲット名", target, table.inputPositionOf(List.of(target)), TARGET);
                if (!(table.get(List.of(target)) instanceof TomlTable entry)) {
                    errors.add(Diagnostic.error("CF1002", "targets." + target + " はテーブルで書きます", at(table.inputPositionOf(List.of(target))),
                            "例: [targets.\"" + target + "\"]"));
                    continue;
                }
                Map<String, String> settings = new LinkedHashMap<>();
                for (String key : entry.keySet()) {
                    TomlPosition position = entry.inputPositionOf(List.of(key));
                    check("targets." + target + " の設定名", key, position, SETTING);
                    settings.put(key, check("targets." + target + "." + key, entry.get(List.of(key)), position, VERSION));
                }
                targets.put(target, settings);
            }
            return targets;
        }

        private void stopOnErrors() {
            if (!errors.isEmpty()) {
                throw new DiagnosticException(errors);
            }
        }

        private static String at(TomlPosition position) {
            return position == null ? FILE : FILE + ":" + position.line();
        }
    }
}
