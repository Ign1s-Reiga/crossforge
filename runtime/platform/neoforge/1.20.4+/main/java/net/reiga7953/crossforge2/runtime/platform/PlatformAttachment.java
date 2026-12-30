package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

record PlatformAttachment<T>(Id id, AttachmentType<T> type, T defaultValue) implements PlayerAttachment<T> {
    /** getData は既定値を書き込んでしまうので使わない。 */
    @Override
    public T get(CrossPlayer player) {
        return ((PlatformPlayer) player).player().getExistingData(type).orElse(defaultValue);
    }

    @Override
    public void set(CrossPlayer player, T value) {
        ((PlatformPlayer) player).player().setData(type, value);
    }

    @Override
    public void remove(CrossPlayer player) {
        ((PlatformPlayer) player).player().removeData(type);
    }
}
