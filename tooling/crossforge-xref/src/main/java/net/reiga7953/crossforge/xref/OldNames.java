package net.reiga7953.crossforge.xref;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/** 1.12.2 の要素。難読化名を仲立ちにして、SRG 名、MCP 名、intermediary を結び付ける。 */
final class OldNames {
    /**
     * @param owner        クラスの MCP 名
     * @param descriptor   引数と戻り値。型は MCP 名。フィールドなら null
     * @param intermediary 無ければ null
     */
    record Member(String owner, String srg, String name, String descriptor, String intermediary) {
    }

    /** クラスの MCP 名と intermediary。 */
    final Map<String, String> classes = new HashMap<>();
    final List<Member> members = new ArrayList<>();

    static OldNames read(Path folder) throws IOException {
        OldNames names = new OldNames();
        Map<String, String> intermediaries = new HashMap<>();
        for (String line : Files.readAllLines(MappingData.LEGACY_INTERMEDIARY.in(folder))) {
            String[] c = line.split("\t");
            switch (c[0]) {
                case "CLASS" -> intermediaries.put(c[1], c[2]);
                case "FIELD" -> intermediaries.put(c[1] + "/" + c[3], c[4]);
                case "METHOD" -> intermediaries.put(c[1] + "/" + c[3] + c[2], c[4]);
                default -> {
                }
            }
        }
        Map<String, String> readable = new HashMap<>();
        for (String file : List.of("methods.csv", "fields.csv")) {
            for (String line : zipped(MappingData.MCP_NAMES.in(folder), file)) {
                String[] c = line.split(",", 3);
                readable.put(c[0], c[1]);
            }
        }
        List<Member> found = new ArrayList<>();
        // 上書きしたメソッドは元の宣言と同じ SRG 名を持つが、intermediary は元の宣言にしか書かれていない。
        // 宣言ごとに違う名前が付いていたら、現代版に続くものを選ぶ
        Map<String, String> bySrg = new HashMap<>();
        for (String line : zipped(MappingData.MCP_SRG.in(folder), "joined.srg")) {
            String[] c = line.split(" ");
            if (c[0].equals("CL:")) {
                names.classes.put(c[2], intermediaries.get(c[1]));
                continue;
            }
            boolean method = c[0].equals("MD:");
            if (!method && !c[0].equals("FD:")) {
                continue;
            }
            String target = method ? c[3] : c[2];
            int slash = target.lastIndexOf('/');
            String srg = target.substring(slash + 1);
            String intermediary = intermediaries.get(method ? c[1] + c[2] : c[1]);
            if (intermediary != null) {
                bySrg.merge(srg, intermediary, (first, other) -> isLegacyOnly(first) ? other : first);
            }
            found.add(new Member(target.substring(0, slash), srg, readable.getOrDefault(srg, srg), method ? c[4] : null, intermediary));
        }
        for (Member m : found) {
            names.members.add(new Member(m.owner, m.srg, m.name, m.descriptor,
                    m.intermediary != null && !isLegacyOnly(m.intermediary) ? m.intermediary : bySrg.get(m.srg)));
        }
        return names;
    }

    /** method_0_123 のような名前は Legacy Intermediaries が独自に付けたもので、現代版には現れない。 */
    private static boolean isLegacyOnly(String intermediary) {
        return intermediary.contains("_0_");
    }

    static List<String> zipped(Path zip, String entry) throws IOException {
        try (ZipFile file = new ZipFile(zip.toFile());
             BufferedReader lines = new BufferedReader(new InputStreamReader(file.getInputStream(file.getEntry(entry)), StandardCharsets.UTF_8))) {
            return lines.lines().toList();
        }
    }
}
