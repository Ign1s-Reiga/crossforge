package net.reiga7953.crossforge.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdTest {
    @Test
    void parseRoundTrips() {
        Id id = Id.parse("examplemod:tools/copper_hammer");
        assertEquals(Id.of("examplemod", "tools/copper_hammer"), id);
        assertEquals("examplemod:tools/copper_hammer", id.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no_colon", ":path", "mod:", "Mod:path", "mod:Path", "mod:a//b", "mod:/a", "mod:a/", "mod:../a", "a:b:c"})
    void rejectsInvalidText(String text) {
        assertThrows(IllegalArgumentException.class, () -> Id.parse(text));
    }
}
