package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** プレイヤーの保存と読み込み。1.21.6 で、NBT を直接渡さなくなった。 */
final class TckSaves {
    private TckSaves() {
    }

    static CompoundTag save(Player player) {
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.level().registryAccess());
        player.saveWithoutId(saved);
        return saved.buildResult();
    }

    static void load(Player player, CompoundTag saved) {
        player.load(TagValueInput.create(ProblemReporter.DISCARDING, player.level().registryAccess(), saved));
    }
}
