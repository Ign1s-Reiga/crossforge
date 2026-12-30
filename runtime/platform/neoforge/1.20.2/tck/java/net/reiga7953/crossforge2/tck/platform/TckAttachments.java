package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.nbt.CompoundTag;

/** 保存したプレイヤーの中の、データの場所。 */
final class TckAttachments {
    private TckAttachments() {
    }

    static CompoundTag of(CompoundTag player) {
        return player.getCompound("NeoForgeData").getCompound("crossforge2:attachments");
    }
}
