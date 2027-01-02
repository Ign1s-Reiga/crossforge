package net.reiga7953.crossforge.verify;

import net.reiga7953.crossforge.project.Targets;
import net.reiga7953.crossforge.verify.Verify.Options;
import net.reiga7953.crossforge.verify.Verify.Result;
import net.reiga7953.crossforge.verify.Verify.State;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ゲームも Gradle も起動せずに、選び方と進め方を調べる。 */
class VerifyTest {
    @TempDir
    Path temp;

    @Test
    void selectsTargetsByNameOrRange() {
        assertEquals(List.of("forge-1.12.2", "neoforge-1.21.1"), Verify.select("neoforge 1.21.1,forge-1.12.2"));
        assertEquals(List.of("forge-1.19.2", "forge-1.19.3", "forge-1.19.4"), Verify.select("1.19.2-1.19.4,forge-1.19.2"));
        assertEquals(Targets.ids(), Options.parse("--eula").targets());
        for (String wrong : List.of("forge-1.7.10", "1.7.10", "", "forge-1.19.2,")) {
            assertThrows(IllegalArgumentException.class, () -> Verify.select(wrong), wrong);
        }
    }

    @Test
    void refusesMistakesInTheOptions() {
        for (List<String> wrong : List.of(List.<String>of(), List.of("--eula", "--what"), List.of("--eula", "--jobs", "0"), List.of("--eula", "--port"),
                List.of("--eula", "--mod", "../examples"), List.of("--eula", "--jobs", "2", "--port", "65535"),
                List.of("--eula", "--compat", "missing"), List.of("--targets", "forge-1.19.2"), List.of("--eula", "--targets", "forge-1.7.10"),
                List.of("--eula", "--port", "80"), List.of("--eula", "--port", "65536"))) {
            assertThrows(IllegalArgumentException.class, () -> Options.parse(wrong.toArray(String[]::new)), wrong.toString());
        }
    }

    /** 空いているかに関係なく断る。どの列にも割り当てない。 */
    @Test
    void neverUsesTheDefaultPortOfMinecraft() {
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Options.parse("--eula", "--port", "25565")).getMessage().contains("--port"));
        assertThrows(IllegalArgumentException.class, () -> Options.parse("--eula", "--jobs", "2", "--port", "25564"));
        assertEquals(25564, Options.parse("--eula", "--port", "25564").port());
        assertEquals(25566, Options.parse("--eula", "--jobs", "2", "--port", "25566").port());
    }

    @Test
    void continuesAfterFailures() throws Exception {
        Options options = options("--targets", "forge-1.19.2,forge-1.19.4");
        List<Result> results = new Verify(temp, options, (command, environment, log) ->
                command.contains("-Ptarget=forge-1.19.2") && command.contains("tck") || command.contains("forge-1.19.4") && command.contains("--target") ? 1 : 0).run();
        assertEquals(List.of("publish PASSED", "build example-mod PASSED", "build showyard PASSED", "build annex PASSED", "tck FAILED", "tckNetwork PASSED"), states(results, "forge-1.19.2"));
        // MOD の JAR が無ければ、それを使う手順は動かさない
        assertEquals(List.of("publish PASSED", "build example-mod FAILED", "build showyard FAILED", "build annex SKIPPED", "tck SKIPPED", "tckNetwork SKIPPED"), states(results, "forge-1.19.4"));
        assertEquals(1, Verify.exitCode(results));
    }

    /** 前提の MOD を先に、1 回だけビルドする。失敗したら、それを使う MOD は動かさない。 */
    @Test
    void buildsTheModsAModDependsOnFirst() throws Exception {
        String toml = "[mod]\nid = \"%s\"\nname = \"A\"\nversion = \"1.0\"\nentrypoint = \"a.A\"\nlicense = \"MIT\"\n[crossforge]\napi = \"2.0\"\nmodules = [\"core\"]\n%s"
                + "[targets.\"forge-1.19.2\"]\nforge = \"43.5.2\"\n";
        for (String[] mod : new String[][] {{"base", ""}, {"user", "[dependencies.base]\nproject = \"../base\"\nversion = \"[1.0,)\"\n"}}) {
            Files.createDirectories(temp.resolve("mods").resolve(mod[0]));
            Files.writeString(temp.resolve("mods").resolve(mod[0]).resolve("crossforge.toml"), toml.formatted(mod[0], mod[1]));
        }
        for (List<String> mods : List.of(List.of("user"), List.of("base", "user"), List.of("user", "base"))) {
            Options options = new Options(List.of("forge-1.19.2"), mods, false, null, 1, options().port(), false);
            List<String> names = new Verify(temp, options, (command, environment, log) -> 0).steps("forge-1.19.2", 1).stream().map(Verify.Step::name).toList();
            assertTrue(names.indexOf("build base") < names.indexOf("build user"), names.toString());
            assertEquals(1, names.stream().filter("build base"::equals).count(), names.toString());
            List<Result> results = new Verify(temp, options, (command, environment, log) -> command.contains(Path.of("mods/base").toString()) ? 1 : 0).run();
            assertTrue(states(results, "forge-1.19.2").containsAll(List.of("build base FAILED", "build user SKIPPED", "tck user SKIPPED")), results.toString());
        }
    }

    /** --mod があればその MOD だけを、無ければ Showyard を長く動かす。 */
    @Test
    void soaksShowyardWithoutMods() {
        for (List<String> mods : List.of(List.<String>of(), List.of("user"))) {
            Options options = new Options(List.of("forge-1.19.2"), mods, true, null, 1, 25599, false);
            List<String> names = new Verify(temp, options, (command, environment, log) -> 0).steps("forge-1.19.2", 1).stream().map(Verify.Step::name)
                    .filter(name -> name.startsWith("tckSoak")).toList();
            assertEquals(List.of(mods.isEmpty() ? "tckSoak" : "tckSoak user"), names);
        }
        assertTrue(Options.parse("--eula", "--soak").soak());
    }

    @Test
    void continuesWhenAStepCannotStart() throws Exception {
        List<Result> results = new Verify(temp, options("--targets", "1.19.2,1.19.4"), (command, environment, log) -> {
            throw new java.io.IOException("起動できない");
        }).run();
        assertEquals(List.of("publish FAILED", "build example-mod SKIPPED", "build showyard SKIPPED", "build annex SKIPPED", "tck SKIPPED", "tckNetwork SKIPPED"), states(results, "forge-1.19.4"));
    }

    @Test
    void succeedsOnlyWithoutFailures() {
        Result passed = new Result("t", "a", State.PASSED, 0, "");
        assertEquals(0, Verify.exitCode(List.of(passed, new Result("t", "b", State.SKIPPED, 0, ""))));
        assertEquals(1, Verify.exitCode(List.of(passed, new Result("t", "b", State.FAILED, 0, ""))));
    }

    /** 2 列が同時に動き、ポートと Gradle の作業フォルダを分け合わず、同じ MOD は同時にビルドしない。 */
    @Test
    void givesEachLaneItsOwnPort() throws Exception {
        CountDownLatch both = new CountDownLatch(2);
        Set<String> portsInUse = ConcurrentHashMap.newKeySet();
        Set<String> modsInUse = ConcurrentHashMap.newKeySet();
        Set<String> ports = ConcurrentHashMap.newKeySet();
        Options options = options("--jobs", "2", "--targets", "1.19+");
        List<Result> results = new Verify(temp, options, (command, environment, log) -> {
            if (command.contains("publish")) {
                both.countDown();
                if (!both.await(20, TimeUnit.SECONDS)) {
                    return 1;
                }
            }
            boolean mod = command.contains("--project");
            String used = mod ? command.get(command.indexOf("--project") + 1) : command.stream().filter(a -> a.startsWith("-PtckPort=")).findFirst().orElseThrow();
            Set<String> inUse = mod ? modsInUse : portsInUse;
            if (!mod) {
                ports.add(used);
            }
            boolean alone = inUse.add(used);
            Thread.sleep(5);
            inUse.remove(used);
            return alone ? 0 : 1;
        }).run();
        assertEquals(0, Verify.exitCode(results), results.toString());
        assertEquals(Set.of("-PtckPort=" + options.port(), "-PtckPort=" + (options.port() + 1)), ports);
        assertEquals(options.targets(), results.stream().map(Result::target).distinct().toList());
    }

    /** API 1 の CLI は、始めに全ターゲットの JAR を消す。ターゲットごとに動かすと、ほかの列の tckCompat が JAR を見失う。 */
    @Test
    void buildsTheApi1ModOnlyOnce() throws Exception {
        for (int exitCode : new int[] {0, 1}) {
            List<List<String>> builds = new CopyOnWriteArrayList<>();
            Options options = new Options(List.of("forge-1.12.2", "neoforge-1.21.1", "neoforge-26.2"), List.of(), false, temp, 2, options("--jobs", "2").port(), false);
            List<Result> results = new Verify(temp, options, (command, environment, log) -> {
                if (!command.contains(Path.of("testkit/test-mods/carryover-v1").toString())) {
                    return 0;
                }
                builds.add(command);
                return exitCode;
            }).run();
            assertEquals(1, builds.size(), builds.toString());
            for (String target : options.targets()) {
                assertTrue(states(results, target).containsAll(exitCode == 0 ? List.of("build carryover-v1 PASSED", "tckCompat PASSED")
                        : List.of("build carryover-v1 FAILED", "tckCompat SKIPPED")), results.toString());
            }
        }
    }

    @Test
    void startsNothingWhenThePortIsInUse() throws Exception {
        for (InetAddress address : new InetAddress[] {InetAddress.getLoopbackAddress(), null}) {
            try (ServerSocket used = new ServerSocket(0, 1, address)) {
                List<List<String>> started = new CopyOnWriteArrayList<>();
                assertEquals(2, Verify.run((command, environment, log) -> {
                    started.add(command);
                    return 0;
                }, "--eula", "--port", String.valueOf(used.getLocalPort())), String.valueOf(address));
                assertEquals(List.of(), started);
            }
        }
    }

    @Test
    void cleansOnlyTheTargetsThatPassed() throws Exception {
        for (String target : List.of("forge-1.19.2", "forge-1.19.4", "forge-1.20.1")) {
            write("runtime/build/" + target + "/libs/runtime.jar");
        }
        write("runtime/build/forge-1.19.2/verify/old.log");
        Files.setLastModifiedTime(write("runtime/build/forge-1.19.2/tck/client.log"), FileTime.fromMillis(0));
        Path outside = write("outside/keep.txt").getParent();
        link(temp.resolve("runtime/build/forge-1.19.2/link"), outside);
        new Verify(temp, options("--clean", "--targets", "1.19.2,1.19.4"), (command, environment, log) -> {
            if (command.contains("-Ptarget=forge-1.19.2") && command.contains("tck")) {
                Files.createDirectories(temp.resolve("runtime/build/forge-1.19.2/tck/server/tck-results"));
                Files.writeString(temp.resolve("runtime/build/forge-1.19.2/tck/server/tck-results/first-run.json"), "x");
                write("runtime/build/forge-1.19.2/tck/client/screenshots/ride.png");
                write("runtime/build/forge-1.19.2/tck/client/logs/debug.log");
                return 0;
            }
            if (command.contains("-Ptarget=forge-1.19.4") && command.contains("tckNetwork")) {
                write("runtime/build/forge-1.19.4/tck/client/logs/debug.log");
                return 1;
            }
            return 0;
        }).run();
        try (var left = Files.list(temp.resolve("runtime/build/forge-1.19.2"))) {
            assertEquals(List.of("verify"), left.map(file -> file.getFileName().toString()).toList());
        }
        assertTrue(Files.exists(temp.resolve("runtime/build/forge-1.19.2/verify/tck/server/tck-results/first-run.json")));
        assertTrue(Files.exists(temp.resolve("runtime/build/forge-1.19.2/verify/tck/client/screenshots/ride.png")));
        assertFalse(Files.exists(temp.resolve("runtime/build/forge-1.19.2/verify/tck/client.log")));
        assertFalse(Files.exists(temp.resolve("runtime/build/forge-1.19.2/verify/tck/client/logs/debug.log")));
        assertTrue(Files.exists(temp.resolve("runtime/build/forge-1.19.4/verify/tckNetwork/client/logs/debug.log")));
        assertFalse(Files.exists(temp.resolve("runtime/build/forge-1.19.2/verify/old.log")));
        assertTrue(Files.exists(temp.resolve("runtime/build/forge-1.19.4/libs/runtime.jar")));
        assertTrue(Files.exists(temp.resolve("runtime/build/forge-1.20.1/libs/runtime.jar")));
        assertTrue(Files.exists(outside.resolve("keep.txt")));
    }

    @Test
    void passesTheEncodingOnlyWhereItIsNeeded() {
        List<String> needed = List.of("forge-1.13.2", "forge-1.14.2");
        Targets.ids().forEach(target -> assertEquals(needed.contains(target) ? "-Dfile.encoding=UTF-8" : "", Targets.rule("java-tool-options", target)));
    }

    /** 既定のポートは、適合性テストが使っていることがある。続けて 2 つ空いているところを、OS が自動で割り当てる範囲の外から選ぶ。 */
    private static Options options(String... args) {
        int port;
        do {
            port = ThreadLocalRandom.current().nextInt(33000, 48000);
        } while (!Verify.isFree(port) || !Verify.isFree(port + 1));
        return Options.parse(Stream.concat(Stream.of("--eula", "--port", String.valueOf(port)), Stream.of(args)).toArray(String[]::new));
    }

    private static List<String> states(List<Result> results, String target) {
        return results.stream().filter(result -> result.target().equals(target)).map(result -> result.step() + " " + result.state()).toList();
    }

    private Path write(String name) throws IOException {
        Path file = temp.resolve(name);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, "x");
    }

    /** Windows では、管理者権限なしで作れるジャンクションを使う。 */
    private static void link(Path link, Path target) throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            assertEquals(0, new ProcessBuilder("cmd", "/c", "mklink", "/J", link.toString(), target.toString()).start().waitFor());
        } else {
            Files.createSymbolicLink(link, target);
        }
    }
}
