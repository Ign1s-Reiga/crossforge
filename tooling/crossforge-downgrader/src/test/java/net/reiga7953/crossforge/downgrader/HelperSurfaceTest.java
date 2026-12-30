package net.reiga7953.crossforge.downgrader;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 前提MODに入れる補助クラスから、public と protected の型とメンバーが消えていないかを、api/jvmdg-java&lt;版&gt;.txt と比べて調べる
 * （設計書 17 章）。前の版でビルドした MOD が参照している。
 */
class HelperSurfaceTest {
    private static final int VISIBLE = Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED;
    /** 変わると、参照する側が動かなくなる修飾子。 */
    private static final int RECORDED = VISIBLE | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE;

    /** 見える型、その親、メンバーを 1 行ずつ書き出す。JVM が参照に使う形（記述子）で書き、補助クラスのパッケージは省く。 */
    private static TreeSet<String> surface(Path jar) throws IOException {
        TreeSet<String> lines = new TreeSet<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
                if (entry.getName().endsWith(".class")) {
                    new ClassReader(zip.getInputStream(entry).readAllBytes()).accept(new Scanner(lines), ClassReader.SKIP_CODE);
                }
            }
        }
        return lines;
    }

    private static final class Scanner extends ClassVisitor {
        private final TreeSet<String> lines;
        private String type;
        private boolean visible;

        Scanner(TreeSet<String> lines) {
            super(Opcodes.ASM9);
            this.lines = lines;
        }

        private void add(int access, String text) {
            if (visible && (access & VISIBLE) != 0) {
                lines.add((type + " " + Modifier.toString(access & RECORDED) + text).replace("net/reiga7953/crossforge2/jvmdg/", ""));
            }
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            type = name;
            visible = (access & Opcodes.ACC_PUBLIC) != 0;
            add(access, "");
            add(Opcodes.ACC_PUBLIC, " extends " + superName);
            for (String parent : interfaces) {
                add(Opcodes.ACC_PUBLIC, " implements " + parent);
            }
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
            add(access, " " + name + ":" + descriptor);
            return null;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            add(access, " " + name + descriptor);
            return null;
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {8, 16})
    void matchesTheRecordedSurface(int java) throws IOException {
        TreeSet<String> actual = surface(Path.of(System.getProperty("helpers.java" + java)));
        String name = "jvmdg-java" + java + ".txt";
        Path dump = Files.writeString(Files.createDirectories(Path.of("build/api")).resolve(name), String.join("\n", actual) + "\n");
        Path file = Path.of(System.getProperty("api.folder")).resolve(name);
        TreeSet<String> recorded = new TreeSet<>(Files.readAllLines(file));
        TreeSet<String> missing = new TreeSet<>(recorded);
        missing.removeAll(actual);
        assertEquals(new TreeSet<>(), missing, name + " に記録した補助クラスが、無くなったか変わっています。消えた分を前の版から残すか、JvmDowngrader の版を上げるのをやめます");
        assertEquals(recorded, actual, "補助クラスが増えています。増えるのはよいので、" + dump.toAbsolutePath() + " を api/ に置きます");
    }
}
