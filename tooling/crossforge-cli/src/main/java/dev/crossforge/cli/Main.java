package dev.crossforge.cli;

import java.util.List;

/**
 * ./crossforge の入口。いまはコマンドの一覧を出すだけで、各コマンドは未実装。
 */
public final class Main {
    private static final List<String> COMMANDS = List.of(
            "build   共通コードをコンパイルし、ターゲットごとの JAR を生成する",
            "sync    crossforge.toml と中立リソースから .crossforge/targets を生成し直す",
            "ide     IDE 用の集約ビルドと実行構成を生成する",
            "xref    バージョン間のコード要素の対応候補を検索する");

    private Main() {
    }

    public static void main(String[] args) {
        String version = Main.class.getPackage().getImplementationVersion();
        System.out.println("crossforge " + (version == null ? "(開発版)" : version));

        if (args.length == 0) {
            System.out.println();
            System.out.println("使い方: crossforge <コマンド>");
            COMMANDS.forEach(line -> System.out.println("  " + line));
            return;
        }

        System.err.println("コマンド '" + args[0] + "' はまだ実装されていません。");
        System.exit(2);
    }
}
