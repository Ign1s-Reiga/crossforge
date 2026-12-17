package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.project.Diagnostic;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** できた JAR に、共通コードと生成したリソースが変わらずに入っているかを調べる。 */
public final class ArtifactCheck {
    private static final String INTERNAL = "CrossForge かビルドプラグインの不具合です。.crossforge/ を削除して作り直しても続く場合は報告してください";

    private ArtifactCheck() {
    }

    /** @param contents この中のファイルが、同じ相対パスと内容で JAR に入っているべきフォルダ */
    public static List<Diagnostic> check(Path jar, Path... contents) throws IOException {
        List<Diagnostic> diagnostics = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (Path folder : contents) {
                List<Path> files;
                try (Stream<Path> walk = Files.walk(folder)) {
                    files = walk.filter(Files::isRegularFile).sorted().toList();
                }
                for (Path file : files) {
                    String name = folder.relativize(file).toString().replace('\\', '/');
                    ZipEntry entry = zip.getEntry(name);
                    if (entry == null) {
                        diagnostics.add(Diagnostic.error("CF1502", "成果物に " + name + " が入っていません", jar.toString(), INTERNAL));
                        continue;
                    }
                    try (InputStream in = zip.getInputStream(entry)) {
                        if (!Arrays.equals(in.readAllBytes(), Files.readAllBytes(file))) {
                            diagnostics.add(Diagnostic.error("CF1502", "成果物の " + name + " がビルドの途中で書き換えられています", jar.toString(), INTERNAL));
                        }
                    }
                }
            }
        }
        return diagnostics;
    }
}
