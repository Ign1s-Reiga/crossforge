package net.reiga7953.crossforge.cli;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.xref.Xref;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** ./crossforge の入口。 */
public final class Main {
    private static final String USAGE = """
            使い方: crossforge <コマンド> [--project <MOD のフォルダ>]
              build   共通コードをコンパイルし、ターゲットごとの JAR を生成する。--target <ターゲット> で、作るものを 1 つに絞れる
              sync    crossforge.toml と中立リソースから .crossforge/ を生成し直す
              ide     IntelliJ IDEA 用の集約ビルドと実行構成を生成する
              xref    1.12.2 のクラスやメソッドが 26.2 ではどれかの候補を表示する。例: crossforge xref ItemStack#damageItem
                      初めて使うときは、crossforge xref --download で対応表のデータを取得する""";

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        System.exit(run(args));
    }

    /** @return 終了コード。0 は成功、1 はビルドの失敗、2 は使い方の誤り */
    static int run(String[] args) throws IOException, InterruptedException, URISyntaxException {
        if (args.length == 0) {
            String version = Main.class.getPackage().getImplementationVersion();
            System.out.println("crossforge " + (version == null ? "(開発版)" : version) + "\n\n" + USAGE);
            return 0;
        }
        if (args[0].equals("xref")) {
            return xref(args);
        }
        Path root = Path.of("");
        String target = null;
        for (int i = 1; i < args.length; i += 2) {
            if (i + 1 < args.length && args[i].equals("--project")) {
                root = Path.of(args[i + 1]);
            } else if (i + 1 < args.length && args[i].equals("--target") && args[0].equals("build")) {
                target = args[i + 1];
            } else {
                System.err.println(USAGE);
                return 2;
            }
        }
        root = root.toAbsolutePath().normalize();
        try {
            ProjectBuild build = new ProjectBuild(root, repository(), target);
            switch (args[0]) {
                case "build" -> print(root, build.build());
                case "sync" -> print(root, build.sync());
                case "ide" -> print(root, build.ide());
                default -> {
                    System.err.println("コマンド '" + args[0] + "' はありません。\n" + USAGE);
                    return 2;
                }
            }
            return 0;
        } catch (DiagnosticException e) {
            print(root, e.diagnostics());
            return 1;
        }
    }

    /** プロジェクトとは関係なく使える、ランタイムや固有コードを書く人のための検索。 */
    private static int xref(String[] args) throws IOException, InterruptedException {
        if (args.length != 2) {
            System.err.println(USAGE);
            return 2;
        }
        try {
            Path folder = Xref.defaultFolder();
            if (args[1].equals("--download")) {
                Xref.download(folder);
                System.out.println("取得しました: " + folder);
            } else {
                System.out.print(Xref.load(folder).describe(args[1]));
            }
            return 0;
        } catch (DiagnosticException e) {
            print(Path.of(""), e.diagnostics());
            return 1;
        }
    }

    private static void print(Path root, List<Diagnostic> diagnostics) {
        diagnostics.forEach(d -> System.err.println(d.render(root) + "\n"));
    }

    /** CrossForge の成果物の置き場所。配布物では CLI の隣の repo/ に入っている。 */
    private static String repository() throws URISyntaxException {
        String configured = System.getProperty("crossforge.repository");
        Path repository = configured != null ? Path.of(configured)
                : Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolve("../../repo").normalize();
        if (!Files.isDirectory(repository)) {
            throw new DiagnosticException(Diagnostic.error("CF1004", "CrossForge の成果物がありません", repository.toString(),
                    "-Dcrossforge.repository=<フォルダ> で Maven リポジトリの場所を指定します"));
        }
        return repository.toAbsolutePath().toUri().toString();
    }
}
