package net.reiga7953.crossforge.xref;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 現代版の要素。難読化された最後の版（1.21.11）で intermediary から公式名を引き、26.2 の本体に同じものがあるかを調べる。
 */
final class NewNames {
    /** @param descriptor フィールドでは型、メソッドでは引数と戻り値 */
    record Member(String owner, String name, String descriptor) {
    }

    private static final Pattern CLASS = Pattern.compile("(\\S+) -> (\\S+):");
    private static final Pattern MEMBER = Pattern.compile(" {4}(?:\\d+:\\d+:)?(\\S+) ([^\\s(]+)(?:\\((.*)\\))? -> (\\S+)");
    private static final Map<String, String> PRIMITIVES = Map.of("void", "V", "boolean", "Z", "byte", "B", "char", "C", "short", "S",
            "int", "I", "long", "J", "float", "F", "double", "D");

    /** intermediary から 1.21.11 の公式名。 */
    final Map<String, String> classes = new HashMap<>();
    final Map<String, List<Member>> members = new HashMap<>();
    private final Path client;

    private NewNames(Path client) {
        this.client = client;
    }

    static NewNames read(Path folder) throws IOException {
        NewNames names = new NewNames(MappingData.CLIENT.in(folder));
        // 難読化されたクラス名と公式名。メンバーは「公式のクラス名/難読化名 と公式の型」で引く
        Map<String, String> official = new HashMap<>();
        Map<String, String> officialMembers = new HashMap<>();
        String owner = null;
        for (String line : Files.readAllLines(MappingData.OFFICIAL_NAMES.in(folder))) {
            Matcher type = CLASS.matcher(line);
            Matcher member = MEMBER.matcher(line);
            if (type.matches()) {
                owner = type.group(1).replace('.', '/');
                official.put(type.group(2).replace('.', '/'), owner);
            } else if (member.matches()) {
                StringBuilder descriptor = new StringBuilder();
                if (member.group(3) != null) {
                    descriptor.append('(');
                    for (String argument : member.group(3).split(",")) {
                        descriptor.append(argument.isEmpty() ? "" : descriptor(argument));
                    }
                    descriptor.append(')');
                }
                descriptor.append(descriptor(member.group(1)));
                officialMembers.put(owner + "/" + member.group(4) + " " + descriptor, member.group(2));
            }
        }
        String type = null;
        for (String line : OldNames.zipped(MappingData.INTERMEDIARY.in(folder), "mappings/mappings.tiny")) {
            String[] c = line.split("\t");
            if (c[0].equals("c")) {
                type = official.get(c[1]);
                if (type != null) {
                    names.classes.put(c[2], type);
                }
            } else if (type != null && c.length == 5 && c[0].isEmpty() && (c[1].equals("m") || c[1].equals("f"))) {
                String descriptor = translate(c[2], official);
                String name = officialMembers.get(type + "/" + c[3] + " " + descriptor);
                if (name != null) {
                    names.members.computeIfAbsent(c[4], key -> new ArrayList<>()).add(new Member(type, name, descriptor));
                }
            }
        }
        return names;
    }

    private static String descriptor(String type) {
        int array = type.indexOf('[');
        if (array >= 0) {
            return "[" + descriptor(type.substring(0, array) + type.substring(array + 2));
        }
        return PRIMITIVES.getOrDefault(type, "L" + type.replace('.', '/') + ";");
    }

    /** 記述子の中のクラス名を置き換える。対応の無い名前はそのまま残す。 */
    static String translate(String descriptor, Map<String, String> classes) {
        return Pattern.compile("L([^;]+);").matcher(descriptor)
                .replaceAll(m -> Matcher.quoteReplacement("L" + classes.getOrDefault(m.group(1), m.group(1)) + ";"));
    }

    /** 26.2 のクラスが持つメンバー。クラスが無ければ空。 */
    Optional<List<Member>> current(String owner) throws IOException {
        try (ZipFile jar = new ZipFile(client.toFile())) {
            ZipEntry entry = jar.getEntry(owner + ".class");
            if (entry == null) {
                return Optional.empty();
            }
            List<Member> found = new ArrayList<>();
            try (InputStream in = jar.getInputStream(entry)) {
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                        found.add(new Member(owner, name, descriptor));
                        return null;
                    }

                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        found.add(new Member(owner, name, descriptor));
                        return null;
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            }
            return Optional.of(found);
        }
    }
}
