package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.eventbus.api.IEventBus;
import net.reiga7953.crossforge2.spi.MobBackend;

import java.util.Optional;

/**
 * 独自の生き物は使えない。1.15 の Forge は、MOD の描画を受け取る前に、全種類の描画があるかを調べるので、
 * 生き物を登録するとクライアントが起動しない。1.15.1 で直っている。
 */
final class MobSupport {
    private MobSupport() {
    }

    static Optional<MobBackend> backend() {
        return Optional.empty();
    }

    static void listen(IEventBus modBus) {
    }
}
