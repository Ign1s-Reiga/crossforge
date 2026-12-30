package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.world.CrossPlayer;

record PlatformAttachment<T>(Id id, AttachmentType<T> type, T defaultValue) implements PlayerAttachment<T> {
    /** getData は既定値を書き込んでしまうので使わない。 */
    @Override
    public T get(CrossPlayer player) {
        Player entity = ((PlatformPlayer) player).player();
        return entity.hasData(type) ? entity.getData(type) : defaultValue;
    }

    @Override
    public void set(CrossPlayer player, T value) {
        ((PlatformPlayer) player).player().setData(type, value);
    }

    /** この版の NeoForge には、消すメソッドが無い。既定値に戻すので、読むと消したのと同じになるが、ワールドには既定値が残る。 */
    @Override
    public void remove(CrossPlayer player) {
        set(player, defaultValue);
    }
}
