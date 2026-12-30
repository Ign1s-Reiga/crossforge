package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.spi.AttachmentBackend;

import java.util.ArrayList;
import java.util.List;

/** プレイヤーのデータの登録。 */
final class PlatformAttachments implements AttachmentBackend {
    private final List<PlatformAttachment<?>> attachments = new ArrayList<>();

    /** どの版でも {value: 値} の形で保存する。形が違うと、ワールドを新しい版に移したときに値が消える。 */
    @Override
    public <T> PlayerAttachment<T> registerPlayerAttachment(Id id, AttachmentDef<T> def) {
        AttachmentType.Builder<T> type = AttachmentSerializer.serialize(AttachmentType.builder(def::defaultValue),
                DataCodecs.saved(def.type()).fieldOf("value"));
        PlatformAttachment<T> attachment = new PlatformAttachment<>(id, (def.isKeptOnDeath() ? type.copyOnDeath() : type).build(), def.defaultValue());
        attachments.add(attachment);
        return attachment;
    }

    void onRegister(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper ->
                attachments.forEach(attachment -> helper.register(Locations.of(attachment.id()), attachment.type())));
    }
}
