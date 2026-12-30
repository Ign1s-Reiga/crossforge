package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.ToolType;

/** {@link BlockDef} からブロックの性質を作る。 */
final class BlockProperties {
    private BlockProperties() {
    }

    static Block.Properties of(BlockDef def) {
        Block.Properties properties = Block.Properties.create(material(def))
                .hardnessAndResistance(def.hardness(), def.resistance()).sound(BlockSounds.of(def.sound()));
        return def.requiresTool() ? properties.func_235861_h_() : properties;
    }

    /**
     * 1.16.5 のつるはしと斧は、合う道具の指定に関係なく、材質が石、金属、木なら速く掘れて、採れる。ほかの道具を指定したブロックには、
     * 同じ性質の別の材質を使う。
     * shortcut: 音符ブロックの音色は材質そのもので決まるので、このときだけハープになる。音色まで合わせるなら、掘る速さをブロックで計算する。
     */
    private static Material material(BlockDef def) {
        switch (def.material()) {
            case STONE:
                return def.tool() == ToolType.PICKAXE ? Material.ROCK : copy(Material.ROCK);
            case METAL:
                return def.tool() == ToolType.PICKAXE ? Material.IRON : copy(Material.IRON);
            case WOOD:
                return def.tool() == ToolType.AXE ? Material.WOOD : copy(Material.WOOD);
            case DIRT:
                return Material.EARTH;
            case PLANT:
                return Material.PLANTS;
            default:
                throw new AssertionError(def.material());
        }
    }

    private static Material copy(Material from) {
        return new Material(from.getColor(), from.isLiquid(), from.isSolid(), from.blocksMovement(), from.isOpaque(), from.isFlammable(),
                from.isReplaceable(), from.getPushReaction());
    }
}
