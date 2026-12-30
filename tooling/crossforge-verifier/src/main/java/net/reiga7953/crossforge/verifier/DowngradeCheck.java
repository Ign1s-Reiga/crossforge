package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.project.Diagnostic;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.RecordComponentVisitor;
import org.objectweb.asm.Type;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** JvmDowngrader で下げたコードが、古い Java で動くかを調べる（設計書 25 章の 4 節）。 */
public final class DowngradeCheck {
    private DowngradeCheck() {
    }

    /**
     * 下げたあとのクラスが参照するクラス、メソッド、フィールドがすべてあるかを調べる（CF1503）。
     * JvmDowngrader は、置き換えの無い API を使っていても成功で終わる。
     *
     * @param classes   調べる JAR か、クラスのフォルダ
     * @param java      動かす Java の版
     * @param libraries 実行時にほかから入るクラスの JAR かフォルダ（前提MOD、補助クラス、Minecraft など）
     * @param sources   場所の表示に使う、ソースのフォルダ（例: src/common/java）
     */
    public static List<Diagnostic> checkReferences(Path classes, int java, List<Path> libraries, String sources) throws IOException {
        JavaApi api;
        try {
            api = new JavaApi(java);
        } catch (IllegalArgumentException e) {
            return List.of(Diagnostic.error("CF1505", "この JDK では Java " + java + " の API の一覧を読めません: " + e.getMessage(),
                    System.getProperty("java.home"), "CrossForge を JDK 21 で動かします（JRE ではなく JDK）"));
        }
        List<Path> paths = new ArrayList<>(List.of(classes));
        paths.addAll(libraries);
        try (api; ClassFiles files = new ClassFiles(paths)) {
            References references = new References(java, api, files, sources);
            for (Path file : files.first()) {
                new ClassReader(Files.readAllBytes(file)).accept(references.new Scanner(), ClassReader.SKIP_FRAMES);
            }
            return List.copyOf(references.diagnostics);
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    /**
     * すべてのクラスファイルの版が java 以下かを調べる（CF1504）。
     *
     * @param classes 調べる JAR か、クラスのフォルダ
     */
    public static List<Diagnostic> checkVersions(Path classes, int java) throws IOException {
        List<Diagnostic> diagnostics = new ArrayList<>();
        try (ClassFiles files = new ClassFiles(List.of(classes))) {
            for (Path file : files.first()) {
                byte[] bytes = Files.readAllBytes(file);
                int version = ((bytes[6] & 0xff) << 8 | bytes[7] & 0xff) - 44;
                if (version > java) {
                    diagnostics.add(Diagnostic.error("CF1504", "Java " + version + " のクラスファイルがあります。このターゲットは Java " + java + " で動きます: " + file,
                            classes.toString(), "CrossForge かビルドプラグインの不具合です。.crossforge/ を削除して作り直しても続く場合は報告してください"));
                }
            }
        }
        return diagnostics;
    }

    /**
     * byte か short の成分を持ち、toString を自分で書いていない record を見つける（CF1102）。Java 8 の組を作るときにだけ使う。
     * JvmDowngrader 2.0.1 が作る toString は、NoSuchMethodError になる。直った正式版（2.1.0 の見込み）に上げたら、この検査を消す。
     *
     * @param classes 下げる前の JAR か、クラスのフォルダ。下げると record の情報が消える
     * @param sources 場所の表示に使う、ソースのフォルダ
     */
    public static List<Diagnostic> checkRecords(Path classes, String sources) throws IOException {
        List<Diagnostic> diagnostics = new ArrayList<>();
        try (ClassFiles files = new ClassFiles(List.of(classes))) {
            for (Path file : files.first()) {
                new ClassReader(Files.readAllBytes(file)).accept(new RecordScanner(sources, diagnostics), ClassReader.SKIP_FRAMES);
            }
        }
        return diagnostics;
    }

    /** ソースのファイルまで分かっている場所を持つ走査。 */
    private abstract static class SourceScanner extends ClassVisitor {
        String type;
        String source;

        SourceScanner(String sources) {
            super(Opcodes.ASM9);
            source = sources;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            type = name;
            source += "/" + name.replaceFirst("\\$.*", "") + ".java";
        }

        @Override
        public void visitSource(String file, String debug) {
            if (file != null) {
                source = source.substring(0, source.lastIndexOf('/') + 1) + file;
            }
        }
    }

    private static final class RecordScanner extends SourceScanner {
        private final List<Diagnostic> diagnostics;
        private final List<String> narrow = new ArrayList<>();

        RecordScanner(String sources, List<Diagnostic> diagnostics) {
            super(sources);
            this.diagnostics = diagnostics;
        }

        @Override
        public RecordComponentVisitor visitRecordComponent(String name, String descriptor, String signature) {
            if (descriptor.equals("B") || descriptor.equals("S")) {
                narrow.add(name);
            }
            return null;
        }

        @Override
        public MethodVisitor visitMethod(int access, String method, String methodDescriptor, String signature, String[] exceptions) {
            // ASM は成分をメソッドより先に渡す
            if (narrow.isEmpty() || !method.equals("toString") || !methodDescriptor.equals("()Ljava/lang/String;")) {
                return null;
            }
            return new MethodVisitor(Opcodes.ASM9) {
                private String location = source;

                @Override
                public void visitLineNumber(int line, Label start) {
                    location = source + ":" + line;
                }

                @Override
                public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap, Object... arguments) {
                    // javac が作った toString だけが ObjectMethods を使う
                    if (bootstrap.getOwner().equals("java/lang/runtime/ObjectMethods")) {
                        diagnostics.add(Diagnostic.error("CF1102", "record " + type.replace('/', '.') + " の toString は Java 8 で動きません。byte か short の成分があります: "
                                + String.join("、", narrow), location, "手段 1: record に toString を自分で書く", "手段 2: 成分の型を int にする"));
                    }
                }
            };
        }
    }

    /** 参照を、JAR とほかのクラス、Java の API の順に探す。 */
    private static final class References {
        /** 1 つのクラスの親と、宣言しているメンバー。フィールドは "名前:型"、メソッドは "名前(引数)戻り値"。 */
        private record Members(List<String> parents, Set<String> names) {
        }

        private final int java;
        private final JavaApi api;
        private final ClassFiles files;
        private final String sources;
        private final Map<String, Optional<Members>> types = new HashMap<>();
        private final Set<Diagnostic> diagnostics = new LinkedHashSet<>();

        References(int java, JavaApi api, ClassFiles files, String sources) {
            this.java = java;
            this.api = api;
            this.files = files;
            this.sources = sources;
        }

        private Optional<Members> find(String type) {
            // 読み込みの途中で親を読まないので、computeIfAbsent の中で types は変わらない
            return types.computeIfAbsent(type, name -> {
                try {
                    byte[] bytes = files.find(name);
                    if (bytes == null) {
                        bytes = api.find(name);
                    }
                    return Optional.ofNullable(bytes).map(References::read);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }

        private static Members read(byte[] bytes) {
            ClassReader reader = new ClassReader(bytes);
            // インターフェースの親も java/lang/Object になっている
            List<String> parents = Stream.concat(Stream.ofNullable(reader.getSuperName()), Arrays.stream(reader.getInterfaces())).toList();
            Members members = new Members(parents, new HashSet<>());
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                    members.names.add(name + ":" + descriptor);
                    return null;
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    members.names.add(name + descriptor);
                    return null;
                }
            }, ClassReader.SKIP_CODE);
            return members;
        }

        /** 親クラスとインターフェースもたどる。見つからない親は missing に足す。 */
        private boolean has(String type, String member, Set<String> missing) {
            Optional<Members> members = find(type);
            if (members.isEmpty()) {
                missing.add(type);
                return false;
            }
            return members.get().names.contains(member)
                    // コンストラクタは継承しない
                    || !member.startsWith("<") && members.get().parents.stream().anyMatch(parent -> has(parent, member, missing));
        }

        /** 呼び出しごとに引数と戻り値の型が変わるメソッド（シグネチャ多相）。一覧には Object[] を取る形だけがある。 */
        private boolean isPolymorphic(String owner, String name) {
            return (owner.equals("java/lang/invoke/MethodHandle") || owner.equals("java/lang/invoke/VarHandle"))
                    && find(owner).orElseThrow().names.stream().anyMatch(member -> member.startsWith(name + "([Ljava/lang/Object;)"));
        }

        private void use(Type type, String location) {
            switch (type.getSort()) {
                case Type.ARRAY -> use(type.getElementType(), location);
                case Type.METHOD -> {
                    use(type.getReturnType(), location);
                    for (Type argument : type.getArgumentTypes()) {
                        use(argument, location);
                    }
                }
                case Type.OBJECT -> {
                    if (find(type.getInternalName()).isEmpty()) {
                        report("クラス " + type.getClassName(), location);
                    }
                }
                default -> {
                }
            }
        }

        private void member(String owner, String name, String descriptor, String location) {
            Type ownerType = Type.getObjectType(owner);
            use(ownerType, location);
            // 配列のメソッドは java.lang.Object のもの
            String start = ownerType.getSort() == Type.ARRAY ? "java/lang/Object" : owner;
            if (find(start).isEmpty()) {
                return;
            }
            boolean method = descriptor.startsWith("(");
            use(Type.getType(descriptor), location);
            Set<String> missing = new LinkedHashSet<>();
            if (has(start, method ? name + descriptor : name + ":" + descriptor, missing) || method && isPolymorphic(start, name)) {
                return;
            }
            String text = method
                    ? "メソッド " + ownerType.getClassName() + "." + name + Arrays.stream(Type.getArgumentTypes(descriptor)).map(Type::getClassName)
                            .collect(Collectors.joining(", ", "(", ")")) + "（戻り値は " + Type.getReturnType(descriptor).getClassName() + "）"
                    : "フィールド " + ownerType.getClassName() + "." + name + "（型は " + Type.getType(descriptor).getClassName() + "）";
            report(missing.isEmpty() ? text : text + " か、その親の " + String.join("、", missing).replace('/', '.'), location);
        }

        /** ldc と invokedynamic の引数。 */
        private void constant(Object value, String location) {
            if (value instanceof Type type) {
                use(type, location);
            } else if (value instanceof Handle handle) {
                member(handle.getOwner(), handle.getName(), handle.getDesc(), location);
            } else if (value instanceof ConstantDynamic dynamic) {
                use(Type.getType(dynamic.getDescriptor()), location);
                constant(dynamic.getBootstrapMethod(), location);
                for (int i = 0; i < dynamic.getBootstrapMethodArgumentCount(); i++) {
                    constant(dynamic.getBootstrapMethodArgument(i), location);
                }
            }
        }

        private void report(String missing, String location) {
            diagnostics.add(Diagnostic.error("CF1503", missing + " が、Java " + java + " にも、JAR にも、前提MODなどにもありません", location,
                    "手段 1: Java " + java + " にもある API で書き直す。新しい Java の API のうち、JvmDowngrader に置き換えがあるものだけが使えます",
                    "手段 2: crossforge.toml から、Java " + java + " で動くターゲットを外す"));
        }

        /** 注釈は調べない。クラスの無い注釈を、JVM は読み飛ばす。 */
        private final class Scanner extends SourceScanner {
            private String superName;
            private String[] interfaces;

            Scanner() {
                super(sources);
            }

            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                super.visit(version, access, name, signature, superName, interfaces);
                this.superName = superName;
                this.interfaces = interfaces;
            }

            @Override
            public void visitEnd() {
                // module-info には親が無い
                if (superName != null) {
                    use(Type.getObjectType(superName), source);
                }
                for (String parent : interfaces) {
                    use(Type.getObjectType(parent), source);
                }
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                use(Type.getType(descriptor), source);
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String methodName, String methodDescriptor, String signature, String[] exceptions) {
                use(Type.getMethodType(methodDescriptor), source);
                if (exceptions != null) {
                    for (String exception : exceptions) {
                        use(Type.getObjectType(exception), source);
                    }
                }
                return new MethodVisitor(Opcodes.ASM9) {
                    private String location = source;

                    @Override
                    public void visitLineNumber(int line, Label start) {
                        location = source + ":" + line;
                    }

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        use(Type.getObjectType(type), location);
                    }

                    @Override
                    public void visitMultiANewArrayInsn(String descriptor, int dimensions) {
                        use(Type.getType(descriptor), location);
                    }

                    @Override
                    public void visitTryCatchBlock(Label start, Label end, Label handler, String type) {
                        if (type != null) {
                            use(Type.getObjectType(type), location);
                        }
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        member(owner, name, descriptor, location);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        member(owner, name, descriptor, location);
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        constant(value, location);
                    }

                    @Override
                    public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap, Object... arguments) {
                        use(Type.getMethodType(descriptor), location);
                        constant(bootstrap, location);
                        for (Object argument : arguments) {
                            constant(argument, location);
                        }
                    }
                };
            }
        }
    }
}
