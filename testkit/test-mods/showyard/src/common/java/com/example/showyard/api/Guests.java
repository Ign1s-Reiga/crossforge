package com.example.showyard.api;

import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

/** Showyard を前提にする MOD に見せるクラス。呼んだ MOD を覚えるだけで、呼び返さない。Showyard の初期化より先に、別のスレッドから呼ばれてもよい。 */
public final class Guests {
    private static final Set<String> NAMES = new ConcurrentSkipListSet<>();

    private Guests() {
    }

    public static void greet(String modId) {
        NAMES.add(modId);
    }

    /** 呼んだ MOD の ID を、名前の順にコンマで並べたもの。 */
    public static String names() {
        return String.join(", ", NAMES);
    }
}
