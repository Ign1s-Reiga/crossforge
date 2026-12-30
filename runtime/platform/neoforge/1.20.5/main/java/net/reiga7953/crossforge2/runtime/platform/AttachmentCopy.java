package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * NeoForge 1.20.5（20.5.21-beta まで）の copyAttachmentsFrom は、コピーの向きが逆で、復活したときも、エンドから戻ったときもプレイヤーのデータが消える。
 * 1.20.6 で直った。逆なのを使って、元のプレイヤーから新しいプレイヤーにコピーし直す。
 */
@EventBusSubscriber(modid = "crossforge2")
public final class AttachmentCopy {
    private AttachmentCopy() {
    }

    /** ほかの MOD が Clone で変えた値を上書きしないように、いちばん先に写す。 */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClone(PlayerEvent.Clone event) {
        event.getOriginal().copyAttachmentsFrom(event.getEntity(), event.isWasDeath());
    }
}
