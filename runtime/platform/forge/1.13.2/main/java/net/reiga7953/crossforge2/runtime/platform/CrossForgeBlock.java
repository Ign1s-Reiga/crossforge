package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** {@link BlockDef} の挙動に委譲するブロック。 */
class CrossForgeBlock extends UsableBlock {
    CrossForgeBlock(Id id, Block.Properties properties, BlockDef def) {
        super(id, properties, def);
    }

    @Override
    UseResult used(World level, BlockPos pos, EntityPlayer player, EnumHand hand) {
        return CrossForgeRuntime.get().useBlock(def.useHandler(),
                new PlatformPlayer(player), new PlatformStack(player.getHeldItem(hand)), NativeValues.hand(hand), new PlatformWorld(level),
                NativeValues.position(pos));
    }
}
