package net.reiga7953.crossforge.verifier;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/** API のメンバーに付いた @Requires の索引。クラスパスにある API のクラスファイルから読む。 */
final class ApiRequirements {
    private static final String API_PACKAGE = "net/reiga7953/crossforge2/api/";
    private static final String REQUIRES = "Lnet/reiga7953/crossforge2/api/Requires;";

    private final Map<String, Map<String, String>> byOwner = new HashMap<>();

    /** メンバーが必要とする Capability。API のメンバーでないか、指定が無ければ null。 */
    String find(String owner, String name, String descriptor) {
        return owner.startsWith(API_PACKAGE) ? byOwner.computeIfAbsent(owner, ApiRequirements::read).get(name + descriptor) : null;
    }

    private static Map<String, String> read(String owner) {
        Map<String, String> members = new HashMap<>();
        try (InputStream in = ApiRequirements.class.getResourceAsStream("/" + owner + ".class")) {
            if (in == null) {
                throw new IllegalStateException("API のクラスが見つかりません: " + owner);
            }
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    return new MethodVisitor(api) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String type, boolean visible) {
                            return requires(type, name + descriptor, members);
                        }
                    };
                }

                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                    return new FieldVisitor(api) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String type, boolean visible) {
                            return requires(type, name + descriptor, members);
                        }
                    };
                }
            }, ClassReader.SKIP_CODE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return members;
    }

    private static AnnotationVisitor requires(String type, String member, Map<String, String> members) {
        return !type.equals(REQUIRES) ? null : new AnnotationVisitor(Opcodes.ASM9) {
            @Override
            public void visit(String name, Object value) {
                members.put(member, (String) value);
            }
        };
    }
}
