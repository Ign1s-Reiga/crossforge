package net.reiga7953.crossforge2.runtime.platform;

import net.reiga7953.crossforge2.api.Target;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** この JAR のターゲット。同じソースを複数のターゲットで使うので、ビルドが gradle/targets.toml の名前を JAR に書く。 */
final class PlatformTarget {
    static final Target CURRENT = read();

    private PlatformTarget() {
    }

    private static Target read() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                PlatformTarget.class.getResourceAsStream("/META-INF/crossforge2-target.txt"), StandardCharsets.UTF_8))) {
            String[] id = in.readLine().split("-", 2);
            return Target.of(id[0], id[1]);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
