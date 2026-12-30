package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.reiga7953.crossforge2.api.registry.BlockDef;

/** {@link BlockDef} からブロックの性質を作る。 */
final class BlockProperties {
    private BlockProperties() {
    }

    /** 道具と等級はデータパックのタグで決まる（BlockDataPack）。 */
    static BlockBehaviour.Properties of(BlockDef def) {
        BlockBehaviour.Properties properties = switch (def.material()) {
            case STONE -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM);
            case METAL -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL);
            case WOOD -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).ignitedByLava();
            case DIRT -> BlockBehaviour.Properties.of().mapColor(MapColor.DIRT);
            case PLANT -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).pushReaction(PushReactions.BREAKS);
        };
        properties.strength(def.hardness(), def.resistance()).sound(BlockSounds.of(def.sound()));
        return def.requiresTool() ? properties.requiresCorrectToolForDrops() : properties;
    }
}
