package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.reiga7953.crossforge2.api.Id;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
final class ClientScreens {
    private ClientScreens() {
    }

    /** 画面の種類の登録は 1.14 から。この版は、サーバーが開いた画面を MOD ごとの関数で作る。前提MODの構築の中で呼ぶ。 */
    static void listen(IEventBus modBus, PlatformScreens screens) {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.GUIFACTORY, () -> message -> {
            // PlatformScreens.open が書いた順
            ResourceLocation screen = message.getAdditionalData().readResourceLocation();
            ScreenKind kind = screens.kinds.get(Id.of(screen.getNamespace(), screen.getPath()));
            return kind == null ? null : new CrossForgeScreen(new CrossForgeMenu(kind, Minecraft.getInstance().player.inventory, null),
                    message.getAdditionalData().readTextComponent());
        });
    }
}
