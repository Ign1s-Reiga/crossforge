package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.spi.AttachmentBackend;

import java.util.ArrayList;
import java.util.List;

/** プレイヤーのデータの登録と、プレイヤーが作り直されるときの引き継ぎ。 */
final class PlatformAttachments implements AttachmentBackend {
    private final List<PlatformAttachment<?>> attachments = new ArrayList<>();

    @Override
    public <T> PlayerAttachment<T> registerPlayerAttachment(Id id, AttachmentDef<T> def) {
        PlatformAttachment<T> attachment = new PlatformAttachment<>(id, def.type(), def.defaultValue(), def.isKeptOnDeath());
        attachments.add(attachment);
        return attachment;
    }

    /** 死んだときは、死んでも残す値だけを写す。エンドから戻ったときなど、死んでいなければすべて写す。 */
    void onClone(PlayerEvent.Clone event) {
        CompoundTag from = event.getOriginal().getPersistentData().getCompound(PlatformAttachment.ROOT);
        CompoundTag to = new CompoundTag();
        for (PlatformAttachment<?> attachment : attachments) {
            Tag value = from.get(attachment.id().toString());
            if (value != null && (!event.isWasDeath() || attachment.keptOnDeath())) {
                to.put(attachment.id().toString(), value.copy());
            }
        }
        if (!to.isEmpty()) {
            event.getEntity().getPersistentData().put(PlatformAttachment.ROOT, to);
        }
    }
}
