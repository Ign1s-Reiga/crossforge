package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.project.Diagnostic;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 生成する @Mod クラスが mod.entrypoint を new して渡せるかを調べる。ここで見つければ、生成コードのコンパイルエラーにならずに済む。 */
public final class EntrypointCheck {
    private static final String INITIALIZER = "net/reiga7953/crossforge2/api/ModInitializer";

    private EntrypointCheck() {
    }

    /**
     * @param classes  共通コードのクラスファイルのフォルダ
     * @param location crossforge.toml の中で mod.entrypoint を書いている場所
     */
    public static List<Diagnostic> check(Path classes, String entrypoint, String location) throws IOException {
        Path file = classFile(classes, entrypoint.replace('.', '/'));
        if (!Files.exists(file)) {
            return List.of(Diagnostic.error("CF1002", "mod.entrypoint のクラスがありません: " + entrypoint, location,
                    "src/common/java にあるクラスの、パッケージを含む名前を書きます"));
        }
        ClassReader reader = new ClassReader(Files.readAllBytes(file));
        boolean[] constructible = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                constructible[0] |= name.equals("<init>") && descriptor.equals("()V") && (access & Opcodes.ACC_PUBLIC) != 0;
                return null;
            }
        }, ClassReader.SKIP_CODE);

        List<String> problems = new ArrayList<>();
        if ((reader.getAccess() & Opcodes.ACC_PUBLIC) == 0 || (reader.getAccess() & Opcodes.ACC_ABSTRACT) != 0) {
            problems.add("public で、abstract でないクラスにします");
        } else if (!constructible[0]) {
            problems.add("引数の無い public なコンストラクタを用意します");
        }
        if (!isInitializer(classes, reader)) {
            problems.add("net.reiga7953.crossforge2.api.ModInitializer を implements します");
        }
        return problems.isEmpty() ? List.of() : List.of(Diagnostic.error("CF1002", "mod.entrypoint の " + entrypoint + " は MOD の入口として使えません",
                location, problems.get(0), problems.subList(1, problems.size()).toArray(String[]::new)));
    }

    /** 共通コードの中の親クラスとインターフェースもたどる。 */
    private static boolean isInitializer(Path classes, ClassReader type) throws IOException {
        List<String> parents = new ArrayList<>(List.of(type.getInterfaces()));
        parents.add(type.getSuperName());
        for (String parent : parents) {
            if (parent.equals(INITIALIZER)
                    || Files.exists(classFile(classes, parent)) && isInitializer(classes, new ClassReader(Files.readAllBytes(classFile(classes, parent))))) {
                return true;
            }
        }
        return false;
    }

    private static Path classFile(Path classes, String internalName) {
        return classes.resolve(internalName + ".class");
    }
}
