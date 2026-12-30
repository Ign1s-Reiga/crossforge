package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiErrorScreen;
import net.minecraftforge.fml.client.CustomModLoadingErrorDisplayException;

/** 起動を止めたエラーの内容を、タイトル画面の代わりに表示する。クライアント専用。 */
final class StartupErrorScreen extends CustomModLoadingErrorDisplayException {
    private static final int MARGIN = 20;

    private StartupErrorScreen(RuntimeException problem) {
        super(problem.getMessage(), problem);
    }

    /** サーバーでこのクラスが読み込まれないように、呼び出し側には親の型だけを見せる。 */
    static RuntimeException create(RuntimeException problem) {
        return new StartupErrorScreen(problem);
    }

    @Override
    public void initGui(GuiErrorScreen screen, FontRenderer font) {
    }

    @Override
    public void drawScreen(GuiErrorScreen screen, FontRenderer font, int mouseX, int mouseY, float partialTicks) {
        int y = screen.height / 3;
        for (String line : font.listFormattedStringToWidth(getMessage(), screen.width - MARGIN * 2)) {
            screen.drawString(font, line, MARGIN, y, 0xFFFFFF);
            y += font.FONT_HEIGHT + 2;
        }
    }
}
