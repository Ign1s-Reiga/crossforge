package net.reiga7953.crossforge.downgrader;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.verifier.DowngradeCheck;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import xyz.wagyourtail.jvmdg.ClassDowngrader;
import xyz.wagyourtail.jvmdg.cli.Flags;
import xyz.wagyourtail.jvmdg.compile.ZipDowngrader;
import xyz.wagyourtail.jvmdg.logging.Logger;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * JAR を JvmDowngrader で古い Java 向けに下げ、補助クラスを前提MODのパッケージに移す（設計書 25 章の 4 節）。
 * JvmDowngrader を呼ぶのはここだけ。
 */
public final class Downgrader {
    /** 補助クラスのもとのパッケージと、前提MODでのパッケージ。前の版でビルドした MOD が参照するので変えない。 */
    private static final String FROM = "xyz/wagyourtail/jvmdg/";
    private static final String TO = "net/reiga7953/crossforge2/jvmdg/";
    private static final Remapper RELOCATION = new Remapper(Opcodes.ASM9) {
        @Override
        public String map(String name) {
            return name.startsWith(FROM) ? TO + name.substring(FROM.length()) : name;
        }
    };

    private Downgrader() {
    }

    /** 引数の順は {@link #downgrade} と同じ。JAR の並びは、パスの区切り文字でつなぐ。 */
    public static void main(String[] args) throws IOException {
        List<Diagnostic> diagnostics = downgrade(Integer.parseInt(args[0]), Path.of(args[1]), Path.of(args[2]), Path.of(args[3]),
                paths(args[4]), paths(args[5]), args[6]);
        diagnostics.forEach(diagnostic -> System.err.println(diagnostic.render(Path.of(""))));
        if (!diagnostics.isEmpty()) {
            System.exit(1);
        }
    }

    private static List<Path> paths(String text) {
        return Stream.of(text.split(File.pathSeparator)).filter(path -> !path.isEmpty()).map(Path::of).toList();
    }

    /**
     * 同じ入力からは、同じバイト列の JAR ができる。
     *
     * @param java      動かす Java の版
     * @param output    問題が見つかったときは作らない
     * @param stubs     JvmDowngrader の補助クラスの JAR（jvmdowngrader-java-api）
     * @param classpath input が使う、下げていない JAR
     * @param libraries 実行時にほかから入る、下げた JAR と、移した補助クラスの JAR
     * @param sources   場所の表示に使う、ソースのフォルダ。補助クラス自身を下げるときは空にする。
     *                  下げるときにだけ使うメソッドが、ゲームには無い ASM と JvmDowngrader のクラスを参照しているので、参照は調べない
     * @return 見つかった問題（{@link DowngradeCheck}）
     */
    public static List<Diagnostic> downgrade(int java, Path input, Path output, Path stubs, List<Path> classpath, List<Path> libraries,
            String sources) throws IOException {
        Path folder = Files.createDirectories(output.toAbsolutePath().getParent());
        Path downgraded = Files.createTempFile(folder, "downgraded", ".jar");
        Path relocated = Files.createTempFile(folder, "relocated", ".jar");
        try {
            Flags flags = new Flags();
            flags.classVersion = java + 44;
            flags.api = List.of(stubs.toFile());
            // 置き換えの無い API の警告は、行まで示す DowngradeCheck に任せる
            flags.logLevel = Logger.Level.ERROR;
            Set<URL> urls = new HashSet<>();
            for (Path path : classpath) {
                urls.add(path.toUri().toURL());
            }
            try (ClassDowngrader downgrader = ClassDowngrader.downgradeTo(flags)) {
                ZipDowngrader.downgradeZip(downgrader, input, urls, downgraded);
            }
            relocate(downgraded, relocated);

            List<Diagnostic> diagnostics = new ArrayList<>(java == 8 ? DowngradeCheck.checkRecords(input, sources) : List.of());
            diagnostics.addAll(DowngradeCheck.checkVersions(relocated, java));
            if (!sources.isEmpty()) {
                diagnostics.addAll(DowngradeCheck.checkReferences(relocated, java, libraries, sources));
            }
            if (diagnostics.isEmpty()) {
                Files.move(relocated, output, StandardCopyOption.REPLACE_EXISTING);
            }
            return diagnostics;
        } finally {
            Files.deleteIfExists(downgraded);
            Files.deleteIfExists(relocated);
        }
    }

    /** 補助クラスとその参照を移し、名前の順に、時刻を固定して詰め直す。 */
    private static void relocate(Path from, Path to) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        try (ZipFile zip = new ZipFile(from.toFile())) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
                String name = entry.getName();
                if (entry.isDirectory() || name.equals("META-INF/MANIFEST.MF")) {
                    continue;
                }
                byte[] bytes = zip.getInputStream(entry).readAllBytes();
                if (name.endsWith(".class")) {
                    ClassWriter writer = new ClassWriter(0);
                    new ClassReader(bytes).accept(new ClassRemapper(writer, RELOCATION), 0);
                    bytes = writer.toByteArray();
                }
                files.put(RELOCATION.map(name), bytes);
            }
        }
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(to))) {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                ZipEntry entry = new ZipEntry(file.getKey());
                entry.setTimeLocal(LocalDateTime.of(1980, 2, 1, 0, 0));
                zip.putNextEntry(entry);
                zip.write(file.getValue());
            }
        }
    }
}
