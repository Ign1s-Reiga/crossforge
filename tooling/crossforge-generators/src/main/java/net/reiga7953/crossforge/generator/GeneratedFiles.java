package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** 生成先フォルダ。フォルダの外への書き込みを拒否し、内容が変わらないファイルには触れない。 */
public final class GeneratedFiles {
    private final Path project;
    private final Path root;
    private final Set<Path> written = new HashSet<>();

    /** @param root 生成先。project と同じか、その中にある */
    public GeneratedFiles(Path project, Path root) {
        this.project = project.toAbsolutePath().normalize();
        this.root = root.toAbsolutePath().normalize();
    }

    public void write(String path, String text) throws IOException {
        write(path, text.getBytes(StandardCharsets.UTF_8));
    }

    public void write(String path, byte[] content) throws IOException {
        Path file = file(path);
        written.add(file);
        if (!Files.exists(file) || !Arrays.equals(Files.readAllBytes(file), content)) {
            Files.createDirectories(file.getParent());
            // 上書きせずに置き換える。ハードリンクだった場合に、共有している中身を書き換えない
            Path temporary = Files.createTempFile(file.getParent(), ".crossforge", ".tmp");
            try {
                Files.write(temporary, content);
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }

    /** 前回の出力を消す。無ければ何もしない。 */
    public void delete(String path) throws IOException {
        Files.deleteIfExists(file(path));
    }

    /** 生成先の中にあり、リンクを通らないことを確かめたパス。少しずつ書き出すファイルに使う。 */
    public Path file(String path) throws IOException {
        Path file = root.resolve(path).normalize();
        if (!file.startsWith(root) || file.equals(root)) {
            throw new IllegalArgumentException("生成先の外に書き込もうとしました: " + path);
        }
        rejectLinks(file);
        if (Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new DiagnosticException(Diagnostic.error("CF1005", "生成するファイルと同じ名前のフォルダがあるため、処理を止めました",
                    file.toString(), "フォルダの中身を上書きしないための確認です。フォルダを移すか消してから、もう一度実行します"));
        }
        return file;
    }

    /** 生成先の直下にあるファイルの名前。生成先が無ければ空。 */
    public List<String> list() throws IOException {
        rejectLinks(root);
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(root)) {
            return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    /**
     * 生成先の中に、リンクが 1 つも無いことを確かめる。Gradle のように、生成先の中へ自由に書き込むツールを起動する前に呼ぶ。
     * ディレクトリは実際のパスで比べ、ジャンクションの先へは入らない。
     * shortcut: ハードリンクは調べない。Windows の標準 API ではリンク数を読めず、Gradle のプラグインが自分でハードリンクを作らないかも
     * 確かめていないため。問題になれば、Gradle を起動する前に出力のフォルダを消す
     */
    public void rejectLinksInside() throws IOException {
        rejectLinks(root);
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                try {
                    rejectLinks(dir);
                } catch (NoSuchFileException e) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                try {
                    if (attrs.isSymbolicLink() || attrs.isOther()) {
                        rejectLinks(file);
                    }
                } catch (NoSuchFileException e) {
                    // 調べている間に消えたもの。Gradle のデーモンが片付けていることがある
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                return unreadable(file, e);
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException e) {
                return e == null ? FileVisitResult.CONTINUE : unreadable(dir, e);
            }
        });
    }

    /** 消えたものは飛ばし、読めないものは診断にする。 */
    private static FileVisitResult unreadable(Path path, IOException e) {
        if (e instanceof NoSuchFileException) {
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
                throw linked(path);
            }
            return FileVisitResult.CONTINUE;
        }
        throw new DiagnosticException(Diagnostic.error("CF1006", "リンクかどうかを確かめられないため、処理を止めました: " + e, path.toString(),
                "このファイルを読める状態にするか、消してから、もう一度実行します"));
    }

    /** 受け取った MOD のフォルダにリンクが仕込まれていても、その先のファイルには触れない。 */
    private void rejectLinks(Path file) throws IOException {
        Path existing = file;
        while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            existing = existing.getParent();
        }
        // isSymbolicLink は Windows のジャンクションを見分けられないため、実際のパスで比べる
        Path real;
        try {
            real = existing.toRealPath();
        } catch (NoSuchFileException e) {
            // 先が無いリンクは、リンクそのものが残っている。本当に消えたものだけを、呼び出し側が飛ばせるように返す
            if (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
                throw e;
            }
            throw linked(existing);
        }
        if (!real.equals(project.toRealPath().resolve(project.relativize(existing)).normalize())) {
            throw linked(existing);
        }
    }

    private static DiagnosticException linked(Path path) {
        return new DiagnosticException(Diagnostic.error("CF1006", "生成先がリンクになっているため、処理を止めました", path.toString(),
                "リンクの先を書き換えないための確認です。リンクを削除してから、もう一度実行します"));
    }

    /** 前回の生成で作られ、今回は作られなかったファイルを消す。対象は generated/ の中だけ。 */
    void deleteStale() throws IOException {
        Path generated = root.resolve("generated");
        if (!Files.isDirectory(generated)) {
            return;
        }
        List<Path> stale;
        try (Stream<Path> walk = Files.walk(generated)) {
            stale = walk.filter(Files::isRegularFile).filter(file -> !written.contains(file)).toList();
        }
        for (Path file : stale) {
            // Files.walk は Windows のジャンクションの先まで辿るため、消す直前にも調べる
            rejectLinks(file);
            Files.delete(file);
        }
    }
}
