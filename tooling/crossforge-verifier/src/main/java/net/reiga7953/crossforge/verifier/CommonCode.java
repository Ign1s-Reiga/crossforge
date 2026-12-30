package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.project.Diagnostic;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * コンパイル済みの共通コードを走査した結果。
 *
 * @param required     必要な Capability と、それを使っている最初の場所
 * @param guarded      共通コードが Capabilities に問い合わせている名前。fallback を書いたものとして扱う
 * @param tags         ItemDef.tags か BlockDef.tags を呼ぶメソッドと、そこから呼ばれて文字列を返すメソッドにある、総称の文字列と場所。
 *                     文字列の連結では、分からない部分が U+0001 になる
 * @param diagnostics  プラットフォームへの参照（CF1101）
 */
public record CommonCode(Map<String, String> required, Set<String> guarded, Map<String, String> tags, List<Diagnostic> diagnostics) {
    private static final String CAPABILITIES = "net/reiga7953/crossforge2/api/Capabilities";
    private static final Set<String> TAGGED = Set.of("net/reiga7953/crossforge2/api/registry/ItemDef", "net/reiga7953/crossforge2/api/registry/BlockDef");
    private static final int CONSTANT_UTF8 = 1;

    /**
     * メソッドにある総称と、そこから呼ぶ、文字列を返すメソッド。
     *
     * @param tags ItemDef.tags か BlockDef.tags を呼ぶか
     */
    private record Method(boolean tags, Map<String, String> groups, Set<String> named) {
    }

    // 型の参照はコンパイルの時点で失敗するので、ここで見つかるのは主に文字列によるリフレクション。
    // jvmdg は、共通コードを下げるときに使う補助クラス。MOD 向けの API ではない
    private static final Pattern PLATFORM = Pattern.compile(
            "(?<![A-Za-z0-9_.$/])L?((net[./]minecraft(forge)?|net[./]neoforged|cpw[./]mods|com[./]mojang|net[./]reiga7953[./]crossforge2[./]jvmdg)[./][\\w./$]*)");

    /**
     * @param classes 共通コードのクラスファイルのフォルダ
     * @param sources 場所の表示に使う、ソースのフォルダ（例: src/common/java）
     */
    public static CommonCode scan(Path classes, String sources) throws IOException {
        CommonCode code = new CommonCode(new TreeMap<>(), new HashSet<>(), new TreeMap<>(), new ArrayList<>());
        ApiRequirements api = new ApiRequirements();
        Map<String, Method> methods = new TreeMap<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(classes)) {
            files = walk.filter(file -> file.toString().endsWith(".class")).sorted().toList();
        }
        for (Path file : files) {
            ClassReader reader = new ClassReader(Files.readAllBytes(file));
            Scanner scanner = code.new Scanner(api, methods, sources);
            reader.accept(scanner, ClassReader.SKIP_FRAMES);
            code.findPlatformReferences(reader, scanner);
        }
        Set<String> seen = new HashSet<>();
        methods.values().stream().filter(Method::tags).forEach(method -> code.collectTags(method, methods, seen));
        return code;
    }

    private void collectTags(Method method, Map<String, Method> methods, Set<String> seen) {
        method.groups().forEach(tags::putIfAbsent);
        for (String name : method.named()) {
            if (methods.containsKey(name) && seen.add(name)) {
                collectTags(methods.get(name), methods, seen);
            }
        }
    }

    /** 定数プールのすべての文字列を調べる。クラス名、シグネチャ、文字列リテラルのどれもここに現れる。 */
    private void findPlatformReferences(ClassReader reader, Scanner scanner) throws IOException {
        Set<String> found = new HashSet<>();
        for (int i = 1; i < reader.getItemCount(); i++) {
            int offset = reader.getItem(i);
            if (offset == 0 || reader.readByte(offset - 1) != CONSTANT_UTF8) {
                continue;
            }
            int length = reader.readUnsignedShort(offset) + 2;
            byte[] bytes = new byte[length];
            for (int b = 0; b < length; b++) {
                bytes[b] = (byte) reader.readByte(offset + b);
            }
            String text = new DataInputStream(new ByteArrayInputStream(bytes)).readUTF();
            Matcher matcher = PLATFORM.matcher(text);
            while (matcher.find()) {
                if (found.add(matcher.group(1))) {
                    diagnostics.add(Diagnostic.error("CF1101", "共通コードからプラットフォームの '" + matcher.group(1) + "' を参照しています",
                            scanner.literals.getOrDefault(text, scanner.source),
                            "共通コードは CrossForge の API だけで書きます。API に無い機能は、まだ共通コードからは使えません"));
                }
            }
        }
    }

    private final class Scanner extends ClassVisitor {
        private final ApiRequirements api;
        private final Map<String, Method> methods;
        /** 文字列リテラルと、それを使っている最初の行。 */
        private final Map<String, String> literals = new HashMap<>();
        private String source;
        private String type;
        private String[] interfaces;

        Scanner(ApiRequirements api, Map<String, Method> methods, String sources) {
            super(Opcodes.ASM9);
            this.api = api;
            this.methods = methods;
            this.source = sources;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.type = name;
            this.interfaces = interfaces;
            source += "/" + name.replaceFirst("\\$.*", "") + ".java";
        }

        @Override
        public void visitSource(String file, String debug) {
            source = source.substring(0, source.lastIndexOf('/') + 1) + file;
        }

        @Override
        public MethodVisitor visitMethod(int access, String methodName, String methodDescriptor, String signature, String[] exceptions) {
            for (String type : interfaces) {
                use(type, methodName, methodDescriptor, source);
            }
            return new MethodVisitor(Opcodes.ASM9) {
                private final Set<String> strings = new HashSet<>();
                private final Map<String, String> groups = new TreeMap<>();
                /** このメソッドから呼ぶ、文字列を返すメソッド。 */
                private final Set<String> named = new HashSet<>();
                private String location = source;
                private boolean tags;
                private boolean queriesCapabilities;

                @Override
                public void visitLineNumber(int line, Label start) {
                    location = source + ":" + line;
                }

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                    queriesCapabilities |= owner.equals(CAPABILITIES);
                    tags |= TAGGED.contains(owner) && name.equals("tags");
                    returnsText(owner, name, descriptor);
                    use(owner, name, descriptor, location);
                }

                private void returnsText(String owner, String name, String descriptor) {
                    if (descriptor.endsWith(")Ljava/lang/String;")) {
                        named.add(owner + "." + name + descriptor);
                    }
                }

                @Override
                public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                    use(owner, name, descriptor, location);
                }

                @Override
                public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap, Object... arguments) {
                    for (Object argument : arguments) {
                        if (argument instanceof Handle handle) {
                            returnsText(handle.getOwner(), handle.getName(), handle.getDesc());
                            use(handle.getOwner(), handle.getName(), handle.getDesc(), location);
                        } else if (argument instanceof String text) {
                            group(text);
                        }
                    }
                }

                @Override
                public void visitLdcInsn(Object value) {
                    if (value instanceof String text) {
                        strings.add(text);
                        group(text);
                        literals.putIfAbsent(text, location);
                    }
                }

                private void group(String text) {
                    if (text.startsWith("cf:")) {
                        groups.putIfAbsent(text, location);
                    }
                }

                @Override
                public void visitEnd() {
                    // shortcut: メソッドに書いた文字列だけを見る。フィールドのリストなどで渡した名前は見つからず、CF1305 の警告が残る
                    methods.put(type + "." + methodName + methodDescriptor, new Method(tags, groups, named));
                    // shortcut: 同じメソッドの中で問い合わせていれば fallback があるとみなす。
                    // 囲まれていない呼び出しの見逃しが問題になったら、制御フローを追う検査に替える
                    if (queriesCapabilities) {
                        guarded.addAll(strings);
                    }
                }
            };
        }

        private void use(String owner, String name, String descriptor, String location) {
            String capability = api.find(owner, name, descriptor);
            if (capability != null) {
                required.putIfAbsent(capability, location);
            }
        }
    }
}
