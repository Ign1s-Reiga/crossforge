package dev.crossforge.spi;

import dev.crossforge.api.Capabilities;
import dev.crossforge.api.Target;

import java.util.Optional;

/**
 * ターゲットごとのランタイムが実装する契約。ServiceLoader で 1 つだけ見つかる前提とする。
 * MOD は SPI に依存しないので、SPI の変更はランタイムの再リリースで吸収できる。
 */
public interface CrossForgeBackend {
    /** この SPI の版。ランタイムが返す {@link #spiLevel()} と一致しなければ起動を止める（CF2001）。 */
    int SPI_LEVEL = 1;

    Target target();

    int spiLevel();

    Capabilities capabilities();

    RegistryBackend registry();

    StackBackend stacks();

    /** ターゲット固有サービスの解決（設計書 14 章）。 */
    <S> Optional<S> service(String modId, Class<S> type);
}
