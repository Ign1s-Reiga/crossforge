package net.reiga7953.crossforge.generator;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** 生成先フォルダ。フォルダの外への書き込みを拒否し、内容が変わらないファイルには触れない。 */
public final class GeneratedFiles {
    /** 使用中のファイルの置き換えを試す回数と間隔。合わせて 2 秒ほど待つ。 */
    private static final int REPLACE_ATTEMPTS = 20;
    private static final long REPLACE_INTERVAL_MILLIS = 100;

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
            replace(file, content);
        }
    }

    /**
     * 上書きせずに置き換える。ハードリンクだった場合に、共有している中身を書き換えない。
     * Windows では、ほかのプログラム（ウイルス対策の検査など）が開いている間は置き換えられないので、少し待ってやり直す。
     */
    private static void replace(Path file, byte[] content) throws IOException {
        // createTempFile は権限を 600 にするので、ふつうのファイルと同じく umask に従って作る
        Path temporary = file.resolveSibling("." + file.getFileName() + "." + UUID.randomUUID() + ".tmp");
        try {
            Files.write(temporary, content, StandardOpenOption.CREATE_NEW);
            if (Files.exists(file) && file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                Files.setPosixFilePermissions(temporary, Files.getPosixFilePermissions(file));
            }
            for (int attempt = 1; ; attempt++) {
                try {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                    return;
                } catch (FileSystemException e) {
                    // 使用中は AccessDeniedException か、種類の無い FileSystemException になる
                    if (!(e instanceof AccessDeniedException) && e.getClass() != FileSystemException.class) {
                        throw e;
                    }
                    if (attempt == REPLACE_ATTEMPTS) {
                        throw new DiagnosticException(Diagnostic.error("CF1007", "ほかのプログラムが使っているため、生成物を置き換えられません",
                                file.toString(), "このファイルを開いているエディターやツールを閉じてから、もう一度実行します", "元のエラー: " + e.getMessage()));
                    }
                    pause();
                }
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void pause() throws InterruptedIOException {
        try {
            Thread.sleep(REPLACE_INTERVAL_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("生成物の置き換えを待つ間に中断されました");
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
     * shortcut: ハードリンクは調べない。ZIP と Git はハードリンクを運べず、tar も既定ではフォルダの外を指すハードリンクを作らないので、
     * 受け取った MOD に仕込むのは難しい。Windows の標準 API ではリンク数を読めない。仕込める経路が見つかったら、POSIX では
     * unix:nlink を調べ、Windows では Gradle を起動する前に出力のフォルダを消す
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
