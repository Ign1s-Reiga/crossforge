package net.reiga7953.crossforge.xref;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import org.objectweb.asm.Type;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 1.12.2 のクラス、メソッド、フィールドが、26.2 ではどれに当たるかの候補を引く（設計書 9 章）。
 * 根拠は、両方の版で intermediary の名前が同じことだけなので、意味が同じとは限らない。必ず信頼度を添える。
 */
public final class Xref {
    private final OldNames oldNames;
    private final NewNames newNames;
    /** 1.12.2 のクラスの MCP 名から、1.21.11 の公式名。 */
    private final Map<String, String> classes = new HashMap<>();

    private Xref(OldNames oldNames, NewNames newNames) {
        this.oldNames = oldNames;
        this.newNames = newNames;
        oldNames.classes.forEach((name, intermediary) -> {
            String found = newNames.classes.get(intermediary);
            if (found != null) {
                classes.put(name, found);
            }
        });
    }

    /** データを置くフォルダ。プロジェクトごとに 50 MB を取得し直さないよう、利用者のフォルダに置く。 */
    public static Path defaultFolder() {
        String configured = System.getProperty("crossforge.xref");
        return configured != null ? Path.of(configured) : Path.of(System.getProperty("user.home"), ".crossforge", "xref");
    }

    public static void download(Path folder) throws IOException, InterruptedException {
        MappingData.download(folder);
    }

    /** @throws DiagnosticException データがまだ無い場合（CF1602） */
    public static Xref load(Path folder) throws IOException {
        MappingData.require(folder);
        return new Xref(OldNames.read(folder), NewNames.read(folder));
    }

    /**
     * @param query クラス、"クラス#メンバー"、SRG 名のどれか。クラスはパッケージを省いてもよく、メンバーは MCP 名でも SRG 名でもよい
     * @throws DiagnosticException 1.12.2 に見つからない場合（CF1601）
     */
    public String describe(String query) throws IOException {
        int separator = query.indexOf('#');
        String type = (separator < 0 ? query : query.substring(0, separator)).replace('.', '/');
        List<String> results = new ArrayList<>();
        if (separator < 0) {
            for (String owner : oldNames.classes.keySet().stream().filter(name -> matches(name, type)).sorted().toList()) {
                results.add(describeClass(owner));
            }
        }
        String member = separator < 0 ? type : query.substring(separator + 1);
        for (OldNames.Member m : oldNames.members) {
            if (m.srg().equals(member) && (separator < 0 || matches(m.owner(), type))
                    || separator >= 0 && m.name().equals(member) && matches(m.owner(), type)) {
                results.add(describeMember(m));
            }
        }
        if (results.isEmpty()) {
            throw new DiagnosticException(Diagnostic.error("CF1601", "1.12.2 に '" + query + "' は見つかりません", "crossforge xref",
                    "MCP stable_39 の名前で指定します。例: ItemStack#damageItem、net.minecraft.item.ItemStack、func_77972_a",
                    "親クラスで宣言されているメンバーは、親クラスの名前で指定します"));
        }
        return String.join("\n", results);
    }

    private static boolean matches(String name, String query) {
        return name.equals(query) || name.endsWith("/" + query);
    }

    private String describeClass(String owner) throws IOException {
        StringBuilder text = new StringBuilder("1.12.2  MCP    ").append(dotted(owner)).append('\n');
        String found = classes.get(owner);
        if (found == null) {
            return text.append(missing(oldNames.classes.get(owner))).toString();
        }
        boolean exists = newNames.current(found).isPresent();
        return text.append("26.2    候補   ").append(dotted(found)).append('\n')
                .append("        根拠   intermediary 同名（").append(simple(oldNames.classes.get(owner))).append("） / ").append(exists ? "26.2 に存在" : "26.2 に無い").append('\n')
                .append("        信頼度 ").append(exists ? "高" : "低。1.21.11 までしか確かめられない").append('\n').toString();
    }

    private String describeMember(OldNames.Member m) throws IOException {
        StringBuilder text = new StringBuilder("1.12.2  MCP    ").append(signature(m.owner(), m.name(), m.descriptor())).append('\n')
                .append("        SRG    ").append(m.srg()).append('\n');
        List<NewNames.Member> found = newNames.members.getOrDefault(m.intermediary(), List.of());
        if (found.isEmpty()) {
            text.append(missing(m.intermediary()));
            String owner = classes.get(m.owner());
            return text.append(owner == null ? "" : "        参考   クラスは " + dotted(owner) + "\n").toString();
        }
        String expected = m.descriptor() == null ? null : NewNames.translate(m.descriptor(), classes);
        for (NewNames.Member candidate : found) {
            List<NewNames.Member> current = newNames.current(candidate.owner()).orElse(List.of()).stream()
                    .filter(n -> n.name().equals(candidate.name()) && (n.descriptor().startsWith("(") == (expected != null))).toList();
            // 1.21.11 のあとで引数が変わっていたら、同じ名前のものをすべて示す
            List<NewNames.Member> shown = current.contains(candidate) ? List.of(candidate) : current;
            for (NewNames.Member n : shown.isEmpty() ? List.of(candidate) : shown) {
                text.append("26.2    候補   ").append(signature(n.owner(), n.name(), n.descriptor())).append('\n');
            }
            boolean sameSignature = expected == null || shown.stream().anyMatch(n -> n.descriptor().equals(expected));
            text.append("        根拠   ").append(Stream.of("intermediary 同名（" + m.intermediary() + "）",
                    sameSignature ? "" : "シグネチャ不一致", shown.isEmpty() ? "26.2 に無い" : "26.2 に存在")
                    .filter(reason -> !reason.isEmpty()).collect(Collectors.joining(" / "))).append('\n');
            text.append("        信頼度 ").append(shown.isEmpty() ? "低。1.21.11 までしか確かめられない"
                    : sameSignature ? "高。意味が変わっていないかは確認が必要" : "中。手動確認が必要").append('\n');
        }
        return text.toString();
    }

    /** 対応が途切れた場所を示す。 */
    private static String missing(String intermediary) {
        return "26.2    候補   なし\n        根拠   " + (intermediary == null ? "1.12.2 の intermediary が無い"
                : "1.12.2 の " + simple(intermediary) + " が、1.21.11 までに無くなったか、別のものに変わった") + "\n";
    }

    private static String signature(String owner, String name, String descriptor) {
        String text = dotted(owner) + "#" + name;
        return descriptor == null || !descriptor.startsWith("(") ? text
                : text + Stream.of(Type.getArgumentTypes(descriptor)).map(Xref::simpleName).collect(Collectors.joining(", ", "(", ")"));
    }

    private static String simpleName(Type type) {
        String name = type.getClassName();
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static String simple(String internalName) {
        return internalName.substring(internalName.lastIndexOf('/') + 1);
    }

    private static String dotted(String internalName) {
        return internalName.replace('/', '.');
    }
}
