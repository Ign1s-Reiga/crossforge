package net.reiga7953.crossforge.project;

import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlPosition;
import org.tomlj.TomlTable;

import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * crossforge.toml の内容。値は生成するソースとビルドスクリプトに埋め込まれるため、
 * 読み込み時に形を検証し、ここを通った値は引用符で囲むだけで安全に埋め込める。
 *
 * @param exports      ほかの MOD のコンパイルに見せるパッケージ。中のパッケージは含まない
 * @param dependencies MOD ID から、前提にするほかの CrossForge の MOD への対応。書かれた順を保つ
 * @param targets      ターゲット名から設定への対応。書かれた順を保つ
 */
public record ModProject(Path root, String id, String name, String version, String entrypoint, String license, List<String> exports,
                         String api, List<String> modules, Map<String, Dependency> dependencies, Map<String, Map<String, String>> targets) {
    /**
     * 前提にする、ほかの CrossForge の MOD。
     *
     * @param path    crossforge.toml のあるフォルダ。この MOD のフォルダから数える
     * @param range   動く版の範囲。3 つのローダーが同じ意味に読む、Maven の書き方
     * @param project path の crossforge.toml。その MOD がさらに前提にするものは読まず、dependencies は空
     */
    public record Dependency(String path, String range, ModProject project) {
        /** 配布する JAR。path と同じ所から数える。 */
        public String jar(String target) {
            return path + "/build/crossforge/" + project.artifact(target);
        }
    }

    public static final String FILE = "crossforge.toml";

    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_]{1,63}");
    /** Minecraft、ローダー、CrossForge が使う ID。MOD の ID にすると、登録やリソースがぶつかる。 */
    private static final Set<String> RESERVED_IDS = Set.of("cf", "crossforge", "crossforge2", "minecraft", "mcp", "fml", "forge", "neoforge");
    private static final Pattern VERSION = Pattern.compile("[0-9A-Za-z][0-9A-Za-z._+-]*");
    private static final Pattern CLASS_NAME = Pattern.compile("([A-Za-z_][A-Za-z0-9_]*\\.)+[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern API_VERSION = Pattern.compile("[0-9]+\\.[0-9]+");
    private static final Pattern TEXT = Pattern.compile("[^\"$\\\\\\p{Cntrl}]+");
    private static final Pattern PACKAGE = Pattern.compile("([a-z_][a-z0-9_]*\\.)+[a-z_][a-z0-9_]*");
    /** 相対パスだけ。環境で変わる絶対パスは、ほかの人の手元で動かない。 */
    private static final Pattern FOLDER = Pattern.compile("(\\.\\./)*[^/:*?<>|\"$\\\\\\p{Cntrl}]+(/[^/:*?<>|\"$\\\\\\p{Cntrl}]+)*");
    private static final Pattern RANGE = Pattern.compile("[\\[(](?<from>[0-9][0-9A-Za-z.-]*)?,(?<to>[0-9][0-9A-Za-z.-]*)?[])]");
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

    /** ターゲットの JAR の名前。 */
    public String artifact(String target) {
        return id + "-" + version + "-" + target + ".jar";
    }

    /** この MOD か、前提の MOD の名前空間の ID か。どちらも、対応表を引かずにそのまま使う。 */
    public boolean isModContent(String content) {
        String namespace = content.substring(0, Math.max(content.indexOf(':'), 0));
        return namespace.equals(id) || dependencies.containsKey(namespace);
    }

    /** crossforge.toml のうち、text が書かれている場所。 */
    public String at(String text) {
        return Diagnostic.locate(root.resolve(FILE), FILE, text);
    }

    /**
     * ターゲットを 1 つに絞る。
     *
     * @throws DiagnosticException 対応していない名前か、crossforge.toml に無いターゲットの場合
     */
    public ModProject only(String target) {
        if (!Targets.ids().contains(target)) {
            throw new DiagnosticException(Diagnostic.error("CF1001", "ターゲット '" + target + "' には対応していません", "--target",
                    "使えるターゲット: " + String.join(", ", Targets.ids())));
        }
        if (!targets.containsKey(target)) {
            throw new DiagnosticException(Diagnostic.error("CF1001", "この MOD に、ターゲット '" + target + "' がありません", FILE,
                    "この MOD のターゲット: " + String.join(", ", targets.keySet()), "足すなら [targets.\"" + target + "\"] を書きます"));
        }
        return new ModProject(root, id, name, version, entrypoint, license, exports, api, modules, dependencies, Map.of(target, targets.get(target)));
    }

    public static ModProject load(Path root) throws IOException {
        return load(root, true);
    }

    private static ModProject load(Path root, boolean withDependencies) throws IOException {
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
        return new Reader(Toml.parse(withoutBom(text))).read(root.toAbsolutePath().normalize(), withDependencies);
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

        ModProject read(Path root, boolean withDependencies) throws IOException {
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
                    string("mod.entrypoint", CLASS_NAME), string("mod.license", TEXT), exports(),
                    string("crossforge.api", API_VERSION), modules(), withDependencies ? dependencies(root, id) : Map.of(), targets());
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

        /** 無ければ、何も見せない。 */
        private List<String> exports() {
            Object value = toml.get("mod.exports");
            if (value != null && !(value instanceof TomlArray)) {
                errors.add(Diagnostic.error("CF1002", "mod.exports には、ほかの MOD に見せるパッケージを [ ] で並べます", at(toml.inputPositionOf("mod.exports")),
                        "例: exports = [\"com.example.mymod.api\"]"));
            }
            return value instanceof TomlArray array
                    ? array.toList().stream().map(name -> check("mod.exports", name, toml.inputPositionOf("mod.exports"), PACKAGE)).toList() : List.of();
        }

        private Map<String, Dependency> dependencies(Path root, String self) throws IOException {
            Map<String, Dependency> dependencies = new LinkedHashMap<>();
            if (!toml.contains("dependencies")) {
                return dependencies;
            }
            String example = "例: [dependencies.othermod] と書き、下に project = \"../othermod\" と version = \"[1.0,2.0)\" を書きます";
            if (!(toml.get("dependencies") instanceof TomlTable table)) {
                errors.add(Diagnostic.error("CF1002", "dependencies はテーブルで書きます", at(toml.inputPositionOf("dependencies")), example));
                return dependencies;
            }
            for (String mod : table.keySet()) {
                TomlPosition position = table.inputPositionOf(List.of(mod));
                if (!(table.get(List.of(mod)) instanceof TomlTable entry)) {
                    errors.add(Diagnostic.error("CF1002", "dependencies." + mod + " はテーブルで書きます", at(position), example));
                    continue;
                }
                int before = errors.size();
                check("前提の MOD の ID", mod, position, MOD_ID);
                if (RESERVED_IDS.contains(mod) || mod.equals(self)) {
                    errors.add(Diagnostic.error("CF1002", "dependencies に '" + mod + "' は書けません", at(position),
                            "ほかの CrossForge の MOD の ID を書きます。CrossForge とローダーは、書かなくても前提になります"));
                }
                for (String key : entry.keySet()) {
                    if (!key.equals("project") && !key.equals("version")) {
                        errors.add(Diagnostic.error("CF1002", "dependencies." + mod + "." + key + " という設定はありません", at(entry.inputPositionOf(List.of(key))),
                                "使える設定: project, version"));
                    }
                }
                TomlPosition projectPosition = entry.inputPositionOf("project");
                String path = check("dependencies." + mod + ".project", entry.get("project"), projectPosition, FOLDER);
                String range = check("dependencies." + mod + ".version", entry.get("version"), entry.inputPositionOf("version"), RANGE);
                if (errors.size() > before) {
                    continue;
                }
                ModProject project;
                try {
                    project = load(root.resolve(path), false);
                } catch (DiagnosticException e) {
                    Diagnostic cause = e.diagnostics().get(0);
                    errors.add(Diagnostic.error("CF1008", "前提の MOD '" + mod + "' の " + FILE + " を読めません: " + cause.message(), at(projectPosition),
                            "その MOD のフォルダを、この MOD のフォルダからの相対パスで書きます", "読めなかった所: " + root.resolve(path).normalize()));
                    continue;
                }
                if (!project.id.equals(mod)) {
                    errors.add(Diagnostic.error("CF1008", "前提の MOD の ID が違います。" + path + " にあるのは '" + project.id + "' です", at(projectPosition),
                            "[dependencies." + project.id + "] と書くか、project を直します"));
                } else if (!contains(range, project.version)) {
                    errors.add(Diagnostic.error("CF1008", "前提の MOD '" + mod + "' の版 " + project.version + " は、" + range + " に入りません",
                            at(entry.inputPositionOf("version")), "コンパイルに使う版が入る範囲にします。例: [" + project.version + ",)"));
                } else {
                    dependencies.put(mod, new Dependency(path, range, project));
                }
            }
            return dependencies;
        }

        /** shortcut: 版の比べ方は JDK のもので、数字と、1.0 より前になる 1.0-beta の形では Maven と同じになる。1.0a のような形は、ローダーと違うことがある。 */
        private static boolean contains(String range, String version) {
            Matcher bounds = RANGE.matcher(range);
            bounds.matches();
            try {
                ModuleDescriptor.Version found = ModuleDescriptor.Version.parse(version);
                String from = bounds.group("from");
                String to = bounds.group("to");
                return (from == null || found.compareTo(ModuleDescriptor.Version.parse(from)) >= (range.startsWith("[") ? 0 : 1))
                        && (to == null || found.compareTo(ModuleDescriptor.Version.parse(to)) <= (range.endsWith("]") ? 0 : -1));
            } catch (IllegalArgumentException e) {
                return false;
            }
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
