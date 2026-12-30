package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.reiga7953.crossforge2.api.registry.BlockDef;

/** {@link BlockDef} からブロックの性質を作る。 */
final class BlockProperties {
    private BlockProperties() {
    }

    /** 1.19 までは材質（Material）で音符ブロックの音色と燃えやすさが決まる。道具と等級はデータパックのタグで決まる（BlockDataPack）。 */
    static BlockBehaviour.Properties of(BlockDef def) {
        BlockBehaviour.Properties properties = switch (def.material()) {
            case STONE -> BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE);
            case METAL -> BlockBehaviour.Properties.of(Material.METAL, MaterialColor.METAL);
            case WOOD -> BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.WOOD);
            case DIRT -> BlockBehaviour.Properties.of(Material.DIRT, MaterialColor.DIRT);
            case PLANT -> BlockBehaviour.Properties.of(Material.PLANT);
        };
        properties.strength(def.hardness(), def.resistance()).sound(BlockSounds.of(def.sound()));
        return def.requiresTool() ? properties.requiresCorrectToolForDrops() : properties;
    }
}
