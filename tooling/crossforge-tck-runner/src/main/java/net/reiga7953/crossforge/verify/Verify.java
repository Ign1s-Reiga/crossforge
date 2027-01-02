package net.reiga7953.crossforge.verify;

import net.reiga7953.crossforge.project.DiagnosticException;
import net.reiga7953.crossforge.project.ModProject;
import net.reiga7953.crossforge.project.Targets;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

/**
 * 選んだターゲットの前提MODと検査用の MOD をビルドし、適合性テストを動かして、最後に表を出す（設計書 25 章）。
 * 手順の中身は runtime/ のビルドと CLI にあり、ここは起動して結果を集めるだけ。
 */
public final class Verify {
    private static final String USAGE = """
            使い方: ./gradlew :crossforge-tck-runner:run --args="--eula [オプション]"
              --eula                Minecraft EULA (https://aka.ms/MinecraftEULA) に同意する。サーバーを起動するので必ず要る
              --targets <一覧>      ターゲットの名前か範囲を , で区切る。例: forge-1.19.2,1.20+  例: 'neoforge 1.21+'。既定は全部
              --mod <ID>            mods/<ID> もビルドし、tck と tckNetwork をその MOD でも動かす。何度でも書ける
              --soak                tckSoak も動かす。--mod があればその MOD を、無ければ Showyard を動かす
              --compat <フォルダ>   tckCompat も動かす。フォルダは、v1.1.x で作った API 1 の配布物を展開したもの
              --jobs <数>           同時に動かすターゲットの数。既定は 1
              --port <番号>         サーバーのポート。2 列目からは 1 ずつ足す。既定は 25599
              --clean               失敗の無かったターゲットの runtime/build/<ターゲット> を、verify/ のほかは消す""";

    private static final int MINECRAFT_PORT = 25565;

    /** @param compat API 1 の配布物。tckCompat を動かさないなら null */
    record Options(List<String> targets, List<String> mods, boolean soak, Path compat, int jobs, int port, boolean clean) {
        static Options parse(String... args) {
            List<String> targets = Targets.ids();
            Set<String> mods = new LinkedHashSet<>();
            boolean eula = false;
            boolean soak = false;
            boolean clean = false;
            Path compat = null;
            int jobs = 1;
            int port = 25599;
            for (int i = 0; i < args.length; i++) {
                String option = args[i];
                switch (option) {
                    case "--eula" -> eula = true;
                    case "--soak" -> soak = true;
                    case "--clean" -> clean = true;
                    case "--targets", "--mod", "--compat", "--jobs", "--port" -> {
                        if (++i == args.length) {
                            throw new IllegalArgumentException(option + " に値がありません");
                        }
                        switch (option) {
                            case "--targets" -> targets = select(args[i]);
                            case "--mod" -> mods.add(args[i]);
                            case "--compat" -> compat = Path.of(args[i]).toAbsolutePath();
                            case "--jobs" -> jobs = number(option, args[i], 1, 71);
                            default -> port = number(option, args[i], 1024, 65535);
                        }
                    }
                    default -> throw new IllegalArgumentException("オプション '" + option + "' はありません");
                }
            }
            jobs = Math.min(jobs, targets.size());
            if (!eula) {
                throw new IllegalArgumentException("サーバーを起動するには Minecraft EULA (https://aka.ms/MinecraftEULA) への同意が必要です。同意する場合は --eula を付けてください");
            }
            if (port + jobs - 1 > 65535) {
                throw new IllegalArgumentException("--port が大きすぎます。" + jobs + " 列分のポートが要ります");
            }
            if (port <= MINECRAFT_PORT && MINECRAFT_PORT < port + jobs) {
                throw new IllegalArgumentException("ポート " + MINECRAFT_PORT + " は Minecraft の既定のポートで、ふだんのサーバーとぶつかるので、空いていても使いません。--port に別の番号を指定してください");
            }
            for (String mod : mods) {
                if (!mod.matches("[a-z][a-z0-9_]*") || !Files.isRegularFile(Path.of("mods", mod, ModProject.FILE))) {
                    throw new IllegalArgumentException("mods/" + mod + " に MOD がありません");
                }
            }
            if (compat != null && !Files.isDirectory(compat.resolve("runtime"))) {
                throw new IllegalArgumentException("API 1 の配布物がありません: " + compat);
            }
            return new Options(targets, List.copyOf(mods), soak, compat, jobs, port, clean);
        }

        private static int number(String option, String value, int min, int max) {
            if (value.matches("\\d{1,5}") && Integer.parseInt(value) >= min && Integer.parseInt(value) <= max) {
                return Integer.parseInt(value);
            }
            throw new IllegalArgumentException(option + " は " + min + " から " + max + " の数で書きます: " + value);
        }
    }

    /** 名前か範囲のどれかに合うターゲットを、targets.toml の順に返す。どれにも合わない書き方は、書き間違いとして断る。 */
    static List<String> select(String specs) {
        Set<String> selected = new LinkedHashSet<>();
        for (String spec : specs.split(",", -1)) {
            List<String> matched;
            try {
                matched = Targets.ids().contains(spec) ? List.of(spec) : Targets.ids().stream().filter(id -> Targets.contains(spec, id)).toList();
            } catch (IllegalStateException e) {
                throw new IllegalArgumentException("ターゲット '" + spec + "' はありません。" + e.getMessage() + "。使えるターゲット: " + String.join(", ", Targets.ids()));
            }
            if (matched.isEmpty()) {
                throw new IllegalArgumentException("'" + spec + "' に合うターゲットがありません。使えるターゲット: " + String.join(", ", Targets.ids()));
            }
            selected.addAll(matched);
        }
        return Targets.ids().stream().filter(selected::contains).toList();
    }

    /**
     * 1 つの手順。
     *
     * @param needs   先に合格していなければならない手順
     * @param mod     ビルドする MOD のフォルダ。同じフォルダに書き合わないよう、違うターゲットとは同時に動かさない。無ければ null
     * @param server  サーバーを起動するか
     * @param skip    このターゲットでは動かさない理由。動かすなら null
     */
    record Step(String name, List<String> needs, List<String> command, Path mod, boolean server, String skip) {
    }

    enum State {
        PASSED("合格  "), FAILED("失敗  "), SKIPPED("省いた");

        private final String label;

        State(String label) {
            this.label = label;
        }
    }

    /** @param note ログの場所か、動かさなかった理由 */
    record Result(String target, String step, State state, long seconds, String note) {
        @Override
        public String toString() {
            return String.format("%-17s %-28s %s %5d 秒  %s", target, step, state.label, seconds, note);
        }
    }

    /** 手順を起動して、終了コードを返す。 */
    interface Launcher {
        int run(List<String> command, Map<String, String> environment, Path log) throws IOException, InterruptedException;
    }

    private static final Path EXAMPLE = Path.of("examples/example-mod");
    private static final Path SHOWYARD = Path.of("testkit/test-mods/showyard");
    /** Showyard を前提にする MOD。 */
    private static final Path ANNEX = Path.of("testkit/test-mods/annex");
    private static final Path CARRYOVER_1 = Path.of("testkit/test-mods/carryover-v1");
    private static final Path CARRYOVER_2 = Path.of("testkit/test-mods/carryover-v2");

    private final Path root;
    private final Options options;
    private final Launcher launcher;
    private final Map<Path, Object> locks = new ConcurrentHashMap<>();
    /** 済んだコマンドの結果。ターゲットを絞らないコマンドは、どのターゲットでも同じなので、2 度目からはこれを使う。 */
    private final Map<List<String>, Result> finished = new ConcurrentHashMap<>();

    Verify(Path root, Options options, Launcher launcher) {
        this.root = root;
        this.options = options;
        this.launcher = launcher;
    }

    public static void main(String[] args) throws Exception {
        System.exit(run(Verify::launch, args));
    }

    static int run(Launcher launcher, String... args) throws Exception {
        try {
            Options options = Options.parse(args);
            requireFreePorts(options);
            List<Result> results = new Verify(Path.of("").toAbsolutePath(), options, launcher).run();
            System.out.println();
            results.forEach(System.out::println);
            return exitCode(results);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage() + "\n\n" + USAGE);
            return 2;
        }
    }

    static int exitCode(List<Result> results) {
        return results.stream().anyMatch(result -> result.state() == State.FAILED) ? 1 : 0;
    }

    static void requireFreePorts(Options options) {
        for (int port = options.port(); port < options.port() + options.jobs(); port++) {
            if (!isFree(port)) {
                throw new IllegalArgumentException("ポート " + port + " は、ほかのプログラムが使っています。終わるのを待つか、--port で別の番号を指定してください");
            }
        }
    }

    /** つないで調べると、ほかのサーバーに触れてしまうので、待ち受けられるかで調べる。全アドレスの待ち受けは、127.0.0.1 だけでは見つからないことがある。 */
    static boolean isFree(int port) {
        for (InetSocketAddress address : List.of(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), new InetSocketAddress(port))) {
            try (ServerSocket socket = new ServerSocket()) {
                socket.bind(address);
            } catch (IOException e) {
                return false;
            }
        }
        return true;
    }

    /** 空いた列が、次のターゲットを取る。ポートは列ごとに決まっている。 */
    List<Result> run() throws InterruptedException {
        Queue<String> waiting = new ConcurrentLinkedQueue<>(options.targets());
        Map<String, List<Result>> results = new ConcurrentHashMap<>();
        List<Thread> lanes = new ArrayList<>();
        for (int i = 0; i < options.jobs(); i++) {
            int port = options.port() + i;
            lanes.add(Thread.ofPlatform().start(() -> {
                for (String target; (target = waiting.poll()) != null; ) {
                    results.put(target, verify(target, port));
                }
            }));
        }
        for (Thread lane : lanes) {
            lane.join();
        }
        return options.targets().stream().flatMap(target -> results.get(target).stream()).toList();
    }

    private List<Result> verify(String target, int port) {
        List<Result> results = new ArrayList<>();
        Map<String, State> states = new HashMap<>();
        Path build = root.resolve("runtime/build").resolve(target);
        try {
            delete(build.resolve("verify"), null);
            for (Step step : steps(target, port)) {
                Result result = verify(target, port, step, states, build);
                states.put(step.name(), result.state());
                results.add(result);
                System.out.println(result);
            }
            if (options.clean() && exitCode(results) == 0) {
                delete(build, build.resolve("verify"));
            }
        } catch (IOException | RuntimeException e) {
            // ここで止めると、ほかのターゲットの結果も出なくなる
            results.add(new Result(target, "(準備か片付け)", State.FAILED, 0, e.toString()));
            System.out.println(results.getLast());
        }
        return results;
    }

    private Result verify(String target, int port, Step step, Map<String, State> states, Path build) {
        if (step.skip() != null) {
            return new Result(target, step.name(), State.SKIPPED, 0, step.skip());
        }
        for (String need : step.needs()) {
            if (states.get(need) != State.PASSED) {
                return new Result(target, step.name(), State.SKIPPED, 0, need + " が" + states.get(need).label.strip());
            }
        }
        if (step.server() && !isFree(port)) {
            return new Result(target, step.name(), State.FAILED, 0, "ポート " + port + " は、ほかのプログラムが使っています");
        }
        Path log = build.resolve("verify").resolve(step.name().replace(' ', '-') + ".log");
        synchronized (step.mod() == null ? step : locks.computeIfAbsent(step.mod(), mod -> new Object())) {
            Result earlier = finished.get(step.command());
            if (earlier != null) {
                return new Result(target, step.name(), earlier.state(), 0, earlier.note());
            }
            long start = System.nanoTime();
            long startTime = System.currentTimeMillis();
            String note = root.relativize(log).toString();
            State state;
            try {
                Files.createDirectories(log.getParent());
                Map<String, String> environment = new HashMap<>();
                String java = (String) Targets.rule("java-tool-options", target);
                if (!java.isEmpty()) {
                    environment.put("JAVA_TOOL_OPTIONS", java);
                }
                state = launcher.run(step.command(), environment, log) == 0 ? State.PASSED : State.FAILED;
                if (step.server()) {
                    keepResults(build.resolve("tck"), log.resolveSibling(step.name().replace(' ', '-')), startTime, state == State.FAILED);
                }
            } catch (IOException e) {
                state = State.FAILED;
                note += "  " + e;
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            Result result = new Result(target, step.name(), state, Duration.ofNanos(System.nanoTime() - start).toSeconds(), note);
            finished.put(step.command(), result);
            return result;
        }
    }

    /** 次の手順がサーバーのフォルダを作り直すので、この手順が書いた観測結果とログを写しておく。前の手順のものは写さない。debug.log は大きいので、不合格のときだけ写す。 */
    private static void keepResults(Path tck, Path kept, long since, boolean failed) throws IOException {
        List<String> names = new ArrayList<>(List.of("server/tck-results", "server/logs/latest.log", "compat/tck-results", "compat/logs/latest.log", "client/logs/latest.log", "client/screenshots", "client.log"));
        if (failed) {
            names.addAll(List.of("server/logs/debug.log", "client/logs/debug.log"));
        }
        for (String name : names) {
            Path source = tck.resolve(name);
            if (!Files.exists(source)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(source)) {
                for (Path file : files.filter(Files::isRegularFile).toList()) {
                    if (Files.getLastModifiedTime(file).toMillis() < since) {
                        continue;
                    }
                    Path copy = kept.resolve(tck.relativize(file));
                    Files.createDirectories(copy.getParent());
                    Files.copy(file, copy);
                }
            }
        }
    }

    List<Step> steps(String target, int port) {
        List<Step> steps = new ArrayList<>();
        steps.add(new Step("publish", List.of(), runtime(target, port, "publish"), null, false, null));
        // この 3 つは全ターゲットで動くはずのもの。crossforge.toml に書き忘れたら、CLI が失敗にする
        steps.add(build(target, EXAMPLE, null));
        steps.add(build(target, SHOWYARD, null));
        steps.add(build(target, ANNEX, null, List.of("publish", "build showyard")));
        List<String> needs = List.of("publish", "build example-mod", "build showyard", "build annex");
        steps.add(new Step("tck", needs, runtime(target, port, "tck", "-Peula=true"), null, true, null));
        steps.add(new Step("tckNetwork", needs, runtime(target, port, "tckNetwork", "-Peula=true"), null, true, null));
        if (options.soak() && options.mods().isEmpty()) {
            steps.add(new Step("tckSoak", needs, runtime(target, port, "tckSoak", "-Peula=true"), null, true, null));
        }
        for (String id : options.mods()) {
            Path mod = Path.of("mods", id);
            String skip = notIn(mod, target);
            // 前提の MOD は、先にビルドする。その MOD も --mod で選んであれば、1 回だけにする
            List<String> built = new ArrayList<>(List.of("publish"));
            for (Path dependency : dependencies(mod)) {
                Step step = build(target, dependency, skip);
                built.add(step.name());
                if (steps.stream().noneMatch(other -> other.name().equals(step.name()))) {
                    steps.add(step);
                }
            }
            if (steps.stream().noneMatch(step -> step.name().equals("build " + id))) {
                steps.add(build(target, mod, skip, built));
            }
            for (String task : options.soak() ? List.of("tck", "tckNetwork", "tckSoak") : List.of("tck", "tckNetwork")) {
                steps.add(new Step(task + " " + id, List.of("publish", "build " + id), runtime(target, port, task, "-Pmod=" + id, "-Peula=true"), null, true, skip));
            }
        }
        if (options.compat() != null) {
            String skip = notIn(CARRYOVER_2, target);
            // API 1 の CLI はターゲットを絞れず、始めに全部の JAR を消す。ほかの列の tckCompat が読んでいる間に消さないよう、1 回だけ動く（finished）
            steps.add(new Step("build carryover-v1", List.of(), List.of(java(), "-cp", options.compat().resolve("lib") + File.separator + "*",
                    "net.reiga7953.crossforge.cli.Main", "build", "--project", CARRYOVER_1.toString()), CARRYOVER_1, false, skip));
            steps.add(build(target, CARRYOVER_2, skip));
            steps.add(new Step("tckCompat", List.of("publish", "build example-mod", "build carryover-v1", "build carryover-v2"),
                    runtime(target, port, "tckCompat", "-Papi1=" + options.compat(), "-Peula=true"), null, true, skip));
        }
        return steps;
    }

    private String notIn(Path mod, String target) {
        try {
            return ModProject.load(root.resolve(mod)).targets().containsKey(target) ? null : "この MOD のターゲットではない";
        } catch (IOException | DiagnosticException e) {
            // 読めないことは、CLI が診断にして失敗させる
            return null;
        }
    }

    /** shortcut: 前提の MOD がさらに前提にするものは見ない。そういう MOD を作ったら、たどるようにする。 */
    private List<Path> dependencies(Path mod) {
        try {
            return ModProject.load(root.resolve(mod)).dependencies().values().stream().map(dependency -> mod.resolve(dependency.path()).normalize()).toList();
        } catch (IOException | DiagnosticException e) {
            // 読めないことは、CLI が診断にして失敗させる
            return List.of();
        }
    }

    private static Step build(String target, Path mod, String skip) {
        return build(target, mod, skip, List.of("publish"));
    }

    private static Step build(String target, Path mod, String skip, List<String> needs) {
        return new Step("build " + mod.getFileName(), needs, List.of(java(), "-Dcrossforge.repository=" + Path.of("build/maven"),
                // 中で起動する Gradle のログが UTF-8 なので、そろえる
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", System.getProperty("java.class.path"), "net.reiga7953.crossforge.cli.Main", "build", "--project", mod.toString(), "--target", target),
                mod, false, skip);
    }

    private static List<String> runtime(String target, int port, String task, String... properties) {
        List<String> command = new ArrayList<>(List.of(java(), "-cp", "gradle/wrapper/gradle-wrapper.jar", "org.gradle.wrapper.GradleWrapperMain",
                "-p", "runtime", "-Ptarget=" + target, "-PtckPort=" + port, "--project-cache-dir", "runtime/build/" + target + "/.gradle", "--console=plain", task));
        command.addAll(List.of(properties));
        return command;
    }

    private static String java() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    private static int launch(List<String> command, Map<String, String> environment, Path log) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile());
        builder.environment().putAll(environment);
        Process process = builder.start();
        process.getOutputStream().close();
        return process.waitFor();
    }

    /** folder の中を、keep のほかは消す。リンクは、その先に入らずにリンクだけを消す。 */
    static void delete(Path folder, Path keep) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                // Windows のジャンクションは、フォルダでもあり「その他」でもある
                if (attrs.isOther()) {
                    Files.delete(dir);
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return dir.equals(keep) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException {
                if (e != null) {
                    throw e;
                }
                if (keep == null || !keep.startsWith(dir)) {
                    Files.delete(dir);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
