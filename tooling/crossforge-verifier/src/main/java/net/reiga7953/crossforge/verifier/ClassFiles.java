package net.reiga7953.crossforge.verifier;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** JAR かクラスのフォルダの集まりから、クラスファイルを読む。 */
final class ClassFiles implements AutoCloseable {
    private final List<Path> roots = new ArrayList<>();
    private final List<FileSystem> jars = new ArrayList<>();

    ClassFiles(List<Path> paths) throws IOException {
        try {
            for (Path path : paths) {
                if (Files.isDirectory(path)) {
                    roots.add(path);
                } else {
                    FileSystem jar = FileSystems.newFileSystem(path);
                    jars.add(jar);
                    roots.add(jar.getPath("/"));
                }
            }
        } catch (IOException | RuntimeException e) {
            close();
            throw e;
        }
    }

    /** 最初の JAR かフォルダのすべてのクラスファイル。META-INF/versions は新しい Java だけが読むので除く。 */
    List<Path> first() throws IOException {
        Path root = roots.get(0);
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(file -> file.toString().endsWith(".class") && !file.startsWith(root.resolve("META-INF"))).sorted().toList();
        }
    }

    /** @return 無ければ null */
    byte[] find(String internalName) throws IOException {
        for (Path path : roots) {
            Path root = path.toAbsolutePath().normalize();
            Path file = root.resolve(internalName + ".class").normalize();
            // 名前は調べる JAR から来る。壊れた JAR の "../" で、外のファイルを読まない
            if (file.startsWith(root) && Files.isRegularFile(file)) {
                return Files.readAllBytes(file);
            }
        }
        return null;
    }

    @Override
    public void close() throws IOException {
        for (FileSystem jar : jars) {
            jar.close();
        }
    }
}
