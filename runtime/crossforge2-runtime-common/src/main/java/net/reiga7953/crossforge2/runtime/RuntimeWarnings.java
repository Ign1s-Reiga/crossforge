package net.reiga7953.crossforge2.runtime;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** 実行を止めない診断（設計書 15 章）。同じ内容は 1 回だけログに出す。 */
final class RuntimeWarnings {
    /** true にすると、警告を例外に格上げする。 */
    static final String STRICT_PROPERTY = "crossforge.strict";

    private final Consumer<String> log;
    private final boolean strict;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();

    RuntimeWarnings(Consumer<String> log, boolean strict) {
        this.log = log;
        this.strict = strict;
    }

    void warn(String code, String message, String help) {
        CrossForgeException problem = new CrossForgeException(code, message, help);
        if (strict) {
            throw problem;
        }
        if (reported.add(problem.getMessage())) {
            log.accept(problem.getMessage());
        }
    }
}
