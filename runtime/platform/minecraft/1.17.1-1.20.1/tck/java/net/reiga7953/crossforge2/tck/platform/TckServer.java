package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;

import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/** {@link PlatformTckWorld} のうち、Minecraft の版で書き方が変わるところ。 */
final class TckServer {
    private TckServer() {
    }

    static Stream<String> recipes(MinecraftServer server) {
        return server.getRecipeManager().getRecipes().stream().map(recipe -> recipe.getId().toString());
    }

    /**
     * /tick sprint は 1.20.3 から。サーバーは次の tick の時刻まで待つので、時計のほうを速くする。
     * 止め始めたら、続きから実際の速さに戻す。1.18.2 からの終了の処理は、時計の 1 ミリ秒の間だけチャンクの仕事を進めるので、速いままだと終わらないことがある。
     */
    static void fastForward(MinecraftServer server, int ticks) {
        long start = System.nanoTime();
        AtomicLong stopped = new AtomicLong();
        Util.timeSource = () -> {
            long now = System.nanoTime();
            if (!server.isRunning()) {
                stopped.compareAndSet(0, now);
            }
            long fast = stopped.get() == 0 ? now : stopped.get();
            return start + (fast - start) * 1000 + (now - fast);
        };
    }
}
