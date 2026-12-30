package net.reiga7953.crossforge.verifier;

import com.sun.source.util.JavacTask;
import org.objectweb.asm.ClassReader;

import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** 動いている JDK の javac が --release のために持つ、古い版の Java の API の一覧。 */
final class JavaApi implements AutoCloseable {
    private final StandardJavaFileManager files;
    private final Elements elements;
    /** Java 8 の一覧に載っていない sun.misc と sun.reflect を探す、Java 9 の一覧。Java 8 のときだけある。 */
    private final Elements unsupported;

    /** @throws IllegalArgumentException この JDK では、その版の一覧を読めない。メッセージに原因が入る */
    JavaApi(int java) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalArgumentException("コンパイラー（jdk.compiler モジュール）が入っていません");
        }
        files = compiler.getStandardFileManager(null, null, null);
        try {
            // 空にしないと、CLI 自身のクラスパスにあるクラスまで Java の API に見える
            files.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of());
            elements = elements(compiler, java);
            unsupported = java == 8 ? elements(compiler, 9) : null;
            byte[] object = find("java/lang/Object");
            if (object == null) {
                throw new IllegalArgumentException("一覧に java.lang.Object がありません");
            }
            new ClassReader(object);
        } catch (IOException | RuntimeException e) {
            files.close();
            throw e;
        }
    }

    private Elements elements(JavaCompiler compiler, int java) {
        // 何もコンパイルしない。クラス名は、入力が無いというエラーを避けるためだけに渡す
        JavacTask task = (JavacTask) compiler.getTask(null, files, diagnostic -> { },
                List.of("--release", String.valueOf(java)), List.of("java.lang.Object"), null);
        return task.getElements();
    }

    /** @return メソッドの中身の無いクラスファイル。無ければ null */
    byte[] find(String internalName) throws IOException {
        // 実物の Java 8 には sun.misc.Unsafe などがあり、JvmDowngrader の補助クラスも使う
        Elements list = unsupported != null && (internalName.startsWith("sun/misc/") || internalName.startsWith("sun/reflect/")) ? unsupported : elements;
        TypeElement type = list.getTypeElement(internalName.replace('/', '.').replace('$', '.'));
        if (type == null) {
            return null;
        }
        try (InputStream in = list.getFileObjectOf(type).openInputStream()) {
            return in.readAllBytes();
        }
    }

    @Override
    public void close() throws IOException {
        files.close();
    }
}
