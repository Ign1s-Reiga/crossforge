package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.ToolType;

/** {@link BlockDef} からブロックの性質を作る。 */
final class BlockProperties {
    private BlockProperties() {
    }

    /** 合う道具と等級は {@link UsableBlock} が答える。 */
    static Block.Properties of(BlockDef def) {
        return Block.Properties.create(material(def))
                .hardnessAndResistance(def.hardness(), def.resistance()).sound(BlockSounds.of(def.sound()));
    }

    /**
     * つるはしと斧は、合う道具の指定に関係なく、材質が石、金属、木なら速く掘れて、採れる。ほかの道具を指定したブロックには、
     * 同じ性質の別の材質を使う。道具が無いと落とさないかどうかも、1.15.2 までは材質が決めるので、指定と違えば別の材質にする。
     * shortcut: 音符ブロックの音色は材質そのもので決まるので、このときだけハープになる。音色まで合わせるなら、掘る速さをブロックで計算する。
     */
    private static Material material(BlockDef def) {
        switch (def.material()) {
            case STONE:
                return choose(def, ToolType.PICKAXE, Material.ROCK);
            case METAL:
                return choose(def, ToolType.PICKAXE, Material.IRON);
            case WOOD:
                return choose(def, ToolType.AXE, Material.WOOD);
            case DIRT:
                return choose(def, def.tool(), Material.GROUND);
            case PLANT:
                return choose(def, def.tool(), Material.PLANTS);
            default:
                throw new AssertionError(def.material());
        }
    }

    private static Material choose(BlockDef def, ToolType usual, Material material) {
        return def.tool() == usual && def.requiresTool() != material.isToolNotRequired() ? material : copy(material, !def.requiresTool());
    }

    private static Material copy(Material from, boolean alwaysDestroyable) {
        return new Material(from.getColor(), from.isLiquid(), from.isSolid(), from.blocksMovement(), from.isOpaque(), alwaysDestroyable, from.isFlammable(),
                from.isReplaceable(), from.getPushReaction());
    }
}
