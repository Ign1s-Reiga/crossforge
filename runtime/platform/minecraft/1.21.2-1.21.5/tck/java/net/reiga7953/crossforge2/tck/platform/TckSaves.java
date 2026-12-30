package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** プレイヤーの保存と読み込み。1.21.6 で、NBT を直接渡さなくなった。 */
final class TckSaves {
    private TckSaves() {
    }

    static CompoundTag save(Player player) {
        return player.saveWithoutId(new CompoundTag());
    }

    static void load(Player player, CompoundTag saved) {
        player.load(saved);
    }
}
