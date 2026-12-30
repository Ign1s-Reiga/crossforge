package net.reiga7953.crossforge.generator;

import java.util.List;

/**
 * ForgeGradle（Forge）。1.20.4 までは開発時の名前と実行時の名前（SRG）が違うので、Renamer で名前を変換した JAR を配る。
 * 開発環境で動かすときは、逆に、ランタイムの名前を開発時のものに戻す。
 *
 * @param reobf 名前の変換が要るか
 * @param mappings 開発時の名前の組（{@code snapshot:20200514-1.16} の形）。空なら ForgeGradle の既定
 * @param gameJoptSimple ローダーの依存から jopt-simple を外し、ゲームの版を使うか。理由は gradle/targets.toml にある
 * @param exportLauncher 起動役のパッケージを外に見せないと、ゲームを起動できないか
 */
record ForgeGradle(boolean reobf, String mappings, boolean gameJoptSimple, boolean exportLauncher) implements PlatformBuild.Toolchain {
    private static final String REOBF = """
            renamer.mappings(forge.toSrg)
            val reobfJar = renamer.classes("reobfJar", tasks.jar) {
                archiveClassifier = "srg"
                // 逆コンパイラーのためのファイルを JAR に足さない
                additionalArgs.add("--disable-abstract-param")
            }

            """;
    private static final String GAME_JOPT_SIMPLE = """
                // ローダーの依存が、モジュールの名前の違う jopt-simple を求める。ゲームの版を使う
                components {
                    for (module in listOf("accesstransformers", "modlauncher")) {
                        withModule("net.minecraftforge:$module") { allVariants { withDependencies { removeAll { it.name == "jopt-simple" } } } }
                    }
                }
            """;

    @Override
    public List<String> settings() {
        return List.of("forge");
    }

    @Override
    public String pluginRepository() {
        return "";
    }

    @Override
    public String plugin(ToolVersions versions) {
        String plugins = "java\n    id(\"net.minecraftforge.gradle\") version \"" + versions.get("forgegradle") + "\"";
        return reobf ? plugins + "\n    id(\"net.minecraftforge.renamer\") version \"" + versions.get("forge.renamer") + "\"" : plugins;
    }

    @Override
    public String configuration(Generation gen) {
        return Templates.fill("""
                repositories {
                    minecraft.mavenizer(this)
                    maven(fg.forgeMaven)
                    maven(fg.minecraftLibsMaven)
                    mavenCentral()
                }

                // ForgeGradle は、Minecraft の版の一覧が 1 時間より古いと取り直すので、--offline だけでは止まる
                if (gradle.startParameter.isOffline) minecraft.mavenizerArguments.add("--cache-only")

                {{mappings}}val forge = minecraft.dependency("net.minecraftforge:forge:{{minecraft}}-{{forge}}")
                dependencies {
                    implementation(forge)
                {{joptSimple}}}

                {{reobf}}minecraft.runs {
                    register("client")
                    register("server")
                    configureEach {
                        workingDir = layout.projectDirectory.dir("run")
                        // ForgeGradle は、アセットをふだんの Minecraft のフォルダ（Windows は APPDATA、ほかは user.home の下）に書く。Gradle のキャッシュに向ける
                        val home = gradle.gradleUserHomeDir.resolve("caches/crossforge").path
                        environment("APPDATA", home)
                        systemProperty("user.home", home){{export}}
                    }
                }
                """,
                "minecraft", gen.minecraftVersion(),
                "forge", PlatformBuild.required(gen, "forge"),
                "mappings", mappings.isEmpty() ? "" : "minecraft.mappings(\"" + mappings.replace(":", "\", \"") + "\")\n",
                "joptSimple", gameJoptSimple ? GAME_JOPT_SIMPLE : "",
                "reobf", reobf ? REOBF : "",
                "export", exportLauncher ? "\n        // Forge の起動役は、モジュールの外から呼べない"
                        + "\n        jvmArgs(\"--add-exports\", \"cpw.mods.bootstraplauncher/cpw.mods.bootstraplauncher=ALL-UNNAMED\")" : "");
    }

    @Override
    public String productionJar() {
        return reobf ? "reobfJar.flatMap { it.output }" : "tasks.jar.flatMap { it.archiveFile }";
    }

    @Override
    public String runtimeDependency(String notation) {
        return "runtimeOnly(" + (reobf ? "renamer.dependency(\"" + notation + "\")" : "\"" + notation + "\"") + ")";
    }
}
