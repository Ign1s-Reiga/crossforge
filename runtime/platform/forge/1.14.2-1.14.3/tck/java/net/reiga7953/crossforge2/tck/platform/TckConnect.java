package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectingScreen;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.reiga7953.crossforge2.tck.TckMod;

/**
 * この版のゲームは、{@code --server} を付けて起動すると、モデルを読み込む前につないで落ちる（MC-145102）。Forge が 1.14.4 で直した。
 * Forge のイベントは、読み込みが終わってから動き始める。だから、最初に届く描画でつなぐ。
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TckMod.MOD_ID)
public final class TckConnect {
    private static boolean connected;

    private TckConnect() {
    }

    @SubscribeEvent
    public static void onDraw(TickEvent.RenderTickEvent event) {
        if (!connected) {
            connected = true;
            Minecraft game = Minecraft.getInstance();
            game.displayGuiScreen(new ConnectingScreen(new MainMenuScreen(), game, "127.0.0.1", Integer.getInteger("crossforge.tckPort")));
        }
    }
}
