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
 * @param diagnostics  プラットフォームへの参照（CF1101）
 */
public record CommonCode(Map<String, String> required, Set<String> guarded, List<Diagnostic> diagnostics) {
    private static final String CAPABILITIES = "net/reiga7953/crossforge2/api/Capabilities";
    private static final int CONSTANT_UTF8 = 1;

    // 型の参照はコンパイルの時点で失敗するので、ここで見つかるのは主に文字列によるリフレクション
    private static final Pattern PLATFORM = Pattern.compile(
            "(?<![A-Za-z0-9_.$/])L?((net[./]minecraft(forge)?|net[./]neoforged|cpw[./]mods|com[./]mojang)[./][\\w./$]*)");

    /**
     * @param classes 共通コードのクラスファイルのフォルダ
     * @param sources 場所の表示に使う、ソースのフォルダ（例: src/common/java）
     */
    public static CommonCode scan(Path classes, String sources) throws IOException {
        CommonCode code = new CommonCode(new TreeMap<>(), new HashSet<>(), new ArrayList<>());
        ApiRequirements api = new ApiRequirements();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(classes)) {
            files = walk.filter(file -> file.toString().endsWith(".class")).sorted().toList();
        }
        for (Path file : files) {
            ClassReader reader = new ClassReader(Files.readAllBytes(file));
            Scanner scanner = code.new Scanner(api, sources);
            reader.accept(scanner, ClassReader.SKIP_FRAMES);
            code.findPlatformReferences(reader, scanner);
        }
        return code;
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
        /** 文字列リテラルと、それを使っている最初の行。 */
        private final Map<String, String> literals = new HashMap<>();
        private String source;
        private String[] interfaces;

        Scanner(ApiRequirements api, String sources) {
            super(Opcodes.ASM9);
            this.api = api;
            this.source = sources;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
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
                private String location = source;
                private boolean queriesCapabilities;

                @Override
                public void visitLineNumber(int line, Label start) {
                    location = source + ":" + line;
                }

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                    queriesCapabilities |= owner.equals(CAPABILITIES);
                    use(owner, name, descriptor, location);
                }

                @Override
                public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                    use(owner, name, descriptor, location);
                }

                @Override
                public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap, Object... arguments) {
                    for (Object argument : arguments) {
                        if (argument instanceof Handle handle) {
                            use(handle.getOwner(), handle.getName(), handle.getDesc(), location);
                        }
                    }
                }

                @Override
                public void visitLdcInsn(Object value) {
                    if (value instanceof String text) {
                        strings.add(text);
                        literals.putIfAbsent(text, location);
                    }
                }

                @Override
                public void visitEnd() {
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
