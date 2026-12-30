package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.ToolType;
import net.reiga7953.crossforge2.runtime.BlockDataFiles;

import java.util.Locale;

/** {@link BlockDef} からブロックの性質を作る。 */
final class BlockProperties {
    private BlockProperties() {
    }

    /** 採掘道具のタグ（mineable、needs_*_tool）は 1.17 からなので、合う道具と等級はブロックの性質として渡す。 */
    static Block.Properties of(BlockDef def) {
        Block.Properties properties = Block.Properties.of(material(def))
                .strength(def.hardness(), def.resistance()).sound(BlockSounds.of(def.sound()));
        if (BlockDataFiles.hasTool(def)) {
            properties.harvestTool(net.minecraftforge.common.ToolType.get(def.tool().name().toLowerCase(Locale.ROOT)))
                    .harvestLevel(def.toolTier().map(tier -> tier.ordinal() + 1).orElse(0));
        }
        return def.requiresTool() ? properties.requiresCorrectToolForDrops() : properties;
    }

    /**
     * 1.16.5 のつるはしと斧は、合う道具の指定に関係なく、材質が石、金属、木なら速く掘れて、採れる。ほかの道具を指定したブロックには、
     * 同じ性質の別の材質を使う。
     * shortcut: 音符ブロックの音色は材質そのもので決まるので、このときだけハープになる。音色まで合わせるなら、掘る速さをブロックで計算する。
     */
    private static Material material(BlockDef def) {
        switch (def.material()) {
            case STONE:
                return def.tool() == ToolType.PICKAXE ? Material.STONE : copy(Material.STONE);
            case METAL:
                return def.tool() == ToolType.PICKAXE ? Material.METAL : copy(Material.METAL);
            case WOOD:
                return def.tool() == ToolType.AXE ? Material.WOOD : copy(Material.WOOD);
            case DIRT:
                return Material.DIRT;
            case PLANT:
                return Material.PLANT;
            default:
                throw new AssertionError(def.material());
        }
    }

    private static Material copy(Material from) {
        return new Material(from.getColor(), from.isLiquid(), from.isSolid(), from.blocksMotion(), from.isSolidBlocking(), from.isFlammable(),
                from.isReplaceable(), from.getPushReaction());
    }
}
