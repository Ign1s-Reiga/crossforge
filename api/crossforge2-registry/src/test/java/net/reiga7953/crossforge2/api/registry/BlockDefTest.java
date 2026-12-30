package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Direction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlockDefTest {
    @Test
    void acceptsZeroAndRejectsInvalidStrength() {
        BlockDef def = BlockDef.create(BlockMaterial.DIRT).strength(0, 0);
        assertEquals(0, def.hardness());
        for (float invalid : new float[] {-1, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> def.strength(invalid, 1));
            assertThrows(IllegalArgumentException.class, () -> def.strength(1, invalid));
        }
    }

    @Test
    void keepsPropertiesInOrder() {
        BlockProperty<Direction> facing = BlockProperty.horizontal("facing");
        BlockProperty<Boolean> active = BlockProperty.bool("active");
        BlockDef def = BlockDef.create(BlockMaterial.METAL).property(active).facing(facing, Placement.TOWARD_PLAYER);
        BlockDef copy = def.copy().property(BlockProperty.bool("other"));
        assertEquals(List.of(active, facing), def.properties());
        assertEquals(3, copy.properties().size());
        assertEquals(Optional.of(facing), copy.facingProperty());
        assertEquals(Optional.of(Placement.TOWARD_PLAYER), copy.placement());
        assertThrows(IllegalArgumentException.class, () -> def.property(BlockProperty.integer("active", 0, 3)));
        assertThrows(IllegalArgumentException.class, () -> def.facing(BlockProperty.horizontal("second"), Placement.CLICKED_FACE));
    }
}
