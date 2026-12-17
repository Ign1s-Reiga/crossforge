package net.reiga7953.crossforge.cli;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** ./crossforge の入口。 */
public final class Main {
    private static final String USAGE = """
            使い方: crossforge <コマンド> [--project <MOD のフォルダ>]
              build   共通コードをコンパイルし、ターゲットごとの JAR を生成する
              sync    crossforge.toml と中立リソースから .crossforge/ を生成し直す
              ide     IntelliJ IDEA 用の集約ビルドと実行構成を生成する
              xref    バージョン間のコード要素の対応候補を検索する（未実装）""";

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
        Path root = Path.of("");
        if (args.length == 3 && args[1].equals("--project")) {
            root = Path.of(args[2]);
        } else if (args.length != 1) {
            System.err.println(USAGE);
            return 2;
        }
        root = root.toAbsolutePath().normalize();
        try {
            ProjectBuild build = new ProjectBuild(root, repository());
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
