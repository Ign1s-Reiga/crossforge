package net.reiga7953.crossforge.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetsTest {
    @ParameterizedTest
    @CsvSource({
            "1.19.3-1.20.1, forge-1.19.2, false", "1.19.3-1.20.1, forge-1.19.3, true", "1.19.3-1.20.1, neoforge-1.20.1, true",
            "1.19.3-1.20.1, forge-1.20.2, false", "1.19.3-1.20.1, forge-1.20, true",
            "1.18-1.20.4, forge-1.18, true", "1.18.1+, forge-1.18, false", "1.9+, forge-1.19.2, true",
            "26.1+, neoforge-26.4.1, true", "26.1+, neoforge-1.21.11, false",
            "1.17.1, forge-1.17.1, true", "1.17, forge-1.17.1, false",
            "forge 1.20+, forge-1.20.1, true", "forge 1.20+, neoforge-1.20.1, false"})
    void readsRanges(String key, String target, boolean expected) {
        assertEquals(expected, Targets.contains(key, target));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1.19.x", "1.19 - 1.20", "1.19-", "1.19-1.20+", "1.20-1.19.4", "1.19.2-1.19.2", "fabric 1.20+", "forge-1.19.2", "forge"})
    void rejectsMistypedRanges(String key) {
        assertThrows(IllegalStateException.class, () -> Targets.contains(key, "forge-1.19.2"));
    }

    @Test
    void picksExactlyOneRule() {
        assertEquals(Optional.of(2), Targets.pick(Map.of("1.18-1.19.2", 1, "1.19.3+", 2), "forge-1.19.4"));
        assertEquals(Optional.of(2), Targets.pick(Map.of("*", 1, "1.19.3+", 2), "forge-1.19.4"));
        assertEquals(Optional.of(1), Targets.pick(Map.of("*", 1, "1.19.3+", 2), "forge-1.19.2"));
        assertEquals(Optional.empty(), Targets.pick(Map.of("1.19.3+", 2), "forge-1.19.2"));
        assertThrows(IllegalStateException.class, () -> Targets.pick(Map.of("1.19+", 1, "forge 1.19.2", 2), "forge-1.19.2"));
        assertThrows(IllegalStateException.class, () -> Targets.rule("java", "forge-1.7.10"));
    }

    @Test
    void everyTargetHasTheRulesTheBuildsNeed() {
        assertEquals(List.of("forge-1.12.2", "forge-1.13.2", "forge-1.14.2", "forge-1.14.3", "forge-1.14.4", "forge-1.15", "forge-1.15.1", "forge-1.15.2", "forge-1.16.1", "forge-1.16.2", "forge-1.16.3", "forge-1.16.4", "forge-1.16.5", "forge-1.17.1", "forge-1.18", "forge-1.18.1", "forge-1.18.2", "forge-1.19", "forge-1.19.1", "forge-1.19.2", "forge-1.19.3", "forge-1.19.4", "forge-1.20", "forge-1.20.1", "forge-1.20.2", "forge-1.20.3", "forge-1.20.4", "forge-1.20.6", "forge-1.21", "forge-1.21.1", "forge-1.21.3", "forge-1.21.4", "forge-1.21.5", "forge-1.21.6", "forge-1.21.7", "forge-1.21.8", "forge-1.21.9", "forge-1.21.10", "forge-1.21.11", "forge-26.1", "forge-26.1.1", "forge-26.1.2", "forge-26.2", "forge-26.3", "forge-26.4", "forge-26.4.1", "neoforge-1.20.1", "neoforge-1.20.2", "neoforge-1.20.3", "neoforge-1.20.4", "neoforge-1.20.5", "neoforge-1.20.6", "neoforge-1.21", "neoforge-1.21.1", "neoforge-1.21.2", "neoforge-1.21.3", "neoforge-1.21.4", "neoforge-1.21.5", "neoforge-1.21.6", "neoforge-1.21.7", "neoforge-1.21.8", "neoforge-1.21.9", "neoforge-1.21.10", "neoforge-1.21.11", "neoforge-26.1", "neoforge-26.1.1", "neoforge-26.1.2", "neoforge-26.2", "neoforge-26.3", "neoforge-26.4", "neoforge-26.4.1"), Targets.ids());
        for (String target : Targets.ids()) {
            assertTrue(Targets.version(target).matches("[0-9.]+(-beta)?"), target);
            assertTrue(Targets.rule("java", target) instanceof Long, target);
            assertTrue(List.of("moddev", "moddev-legacy", "neogradle", "forgegradle").contains(Targets.rule("toolchain", target)), target);
        }
    }
}
