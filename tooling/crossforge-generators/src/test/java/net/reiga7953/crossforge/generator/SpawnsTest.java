package net.reiga7953.crossforge.generator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpawnsTest {
    /** 26.3 からの形。数の幅が無いときの形は、期待値のフォルダには無い。 */
    @Test
    void writesTheCountOfNewGames() {
        Spawns spawns = new Spawns("count", "neoforge", "c");
        assertEquals("{\"type\":\"testmod:fowl\",\"weight\":8,\"count\":{\"type\":\"minecraft:uniform\",\"min_inclusive\":2,\"max_inclusive\":4}}",
                spawns.modifier("testmod:fowl", "plains", 8, 2, 4).getAsJsonArray("spawners").get(0).toString());
        assertEquals("{\"type\":\"testmod:fowl\",\"weight\":8,\"count\":3}",
                spawns.modifier("testmod:fowl", "plains", 8, 3, 3).getAsJsonArray("spawners").get(0).toString());
    }
}
