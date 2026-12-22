package net.reiga7953.crossforge2.api;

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
        assertEquals("other-mod.x", Id.parse("other-mod.x:item.name-2").namespace());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no_colon", ":path", "mod:", "Mod:path", "mod:Path", "mod:a b", "mod/a:b", "a:b:c"})
    void rejectsInvalidText(String text) {
        assertThrows(IllegalArgumentException.class, () -> Id.parse(text));
    }
}
