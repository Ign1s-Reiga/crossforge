package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.reiga7953.crossforge2.tck.TckMod;

/**
 * この版のゲームは、{@code --server} を付けて起動すると、読み込み画面と接続画面が互いを描き続けて落ちる。Forge が 1.15.2 で直した。
 * Forge のイベントは、読み込み画面が終わりの処理をしている途中で動き始める。だから、最初に届く描画は、もうその処理の中で始まったもの。
 * ここで読み込み画面を外せば、終わりの処理は 1 回で済み、接続も 1 回になる。
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TckMod.MOD_ID)
public final class TckDirectConnect {
    private static boolean drawn;

    private TckDirectConnect() {
    }

    @SubscribeEvent
    public static void onDraw(TickEvent.RenderTickEvent event) {
        if (!drawn) {
            drawn = true;
            Minecraft.getInstance().setLoadingGui(null);
        }
    }
}
