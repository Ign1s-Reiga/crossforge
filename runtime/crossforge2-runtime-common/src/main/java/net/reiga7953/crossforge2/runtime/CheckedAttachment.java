package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

/** 値を検査し、イベントから渡されたプレイヤーを backend が作ったものに戻してから渡す。 */
final class CheckedAttachment<T> implements PlayerAttachment<T> {
    private final PlayerAttachment<T> attachment;

    CheckedAttachment(PlayerAttachment<T> attachment) {
        this.attachment = attachment;
    }

    private static CrossPlayer unwrap(CrossPlayer player) {
        return (CrossPlayer) EventScope.unwrap(player);
    }

    @Override
    public Id id() {
        return attachment.id();
    }

    @Override
    public T get(CrossPlayer player) {
        return attachment.get(unwrap(player));
    }

    @Override
    public void set(CrossPlayer player, T value) {
        SimpleDataKey.check(id(), value);
        attachment.set(unwrap(player), value);
    }

    @Override
    public void remove(CrossPlayer player) {
        attachment.remove(unwrap(player));
    }
}
