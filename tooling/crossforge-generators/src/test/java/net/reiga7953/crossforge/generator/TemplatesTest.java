package net.reiga7953.crossforge.generator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TemplatesTest {
    @Test
    void insertsValuesAsTheyAre() {
        assertEquals("name = \"{{version}} {{\"\nversion = \"1.0\"",
                Templates.fill("name = \"{{name}}\"\nversion = \"{{version}}\"", "name", "{{version}} {{", "version", "1.0"));
    }

    @Test
    void rejectsMismatchedNames() {
        assertThrows(IllegalArgumentException.class, () -> Templates.fill("{{a}}", "a", "1", "b", "2"));
        assertThrows(IllegalArgumentException.class, () -> Templates.fill("{{a}} {{b}}", "a", "1"));
    }
}
