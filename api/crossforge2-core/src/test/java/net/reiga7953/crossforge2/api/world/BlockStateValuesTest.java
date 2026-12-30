package net.reiga7953.crossforge2.api.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlockStateValuesTest {
    @Test
    void directionsTurnAndMove() {
        BlockPosition origin = BlockPosition.of(0, 0, 0);
        for (Direction direction : Direction.values()) {
            assertEquals(origin, origin.offset(direction).offset(direction.opposite()));
            assertEquals(direction, direction.clockwise().clockwise().clockwise().clockwise());
            assertEquals(direction.isHorizontal(), direction.clockwise() != direction);
            assertEquals(direction.isHorizontal(), origin.offset(direction).y() == 0);
        }
        assertEquals(Direction.EAST, Direction.NORTH.clockwise());
        assertEquals(BlockPosition.of(0, 0, -1), origin.offset(Direction.NORTH));
        assertEquals(BlockPosition.of(1, 0, 0), origin.offset(Direction.EAST));
    }

    @Test
    void firstValueIsTheInitialOne() {
        assertEquals(List.of(false, true), BlockProperty.bool("a").values());
        assertEquals(List.of(2, 3, 4), BlockProperty.integer("a", 2, 4).values());
        assertEquals(Direction.NORTH, BlockProperty.horizontal("a").values().get(0));
        assertEquals(4, BlockProperty.horizontal("a").values().size());
        assertEquals(Direction.NORTH, BlockProperty.direction("a").values().get(0));
        assertEquals(6, BlockProperty.direction("a").values().size());
    }

    @Test
    void rejectsBadProperties() {
        for (String name : new String[] {null, "", "Upper", "a-b", "a/b"}) {
            assertThrows(IllegalArgumentException.class, () -> BlockProperty.bool(name));
        }
        assertThrows(IllegalArgumentException.class, () -> BlockProperty.integer("a", -1, 3));
        assertThrows(IllegalArgumentException.class, () -> BlockProperty.integer("a", 3, 3));
        assertThrows(IllegalArgumentException.class, () -> BlockProperty.integer("a", 0, 1024));
        assertThrows(IllegalArgumentException.class, () -> BlockProperty.integer("a", 0, Integer.MAX_VALUE));
    }
}
