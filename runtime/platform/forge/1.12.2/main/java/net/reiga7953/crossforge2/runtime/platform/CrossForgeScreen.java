package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextComponentTranslationFormatException;
import net.minecraft.util.text.translation.I18n;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;

import java.io.IOException;

/** クライアント専用。背景と枠は {@link CrossForgeContainer#layout} が描く。 */
final class CrossForgeScreen extends GuiContainer {
    private final CrossForgeContainer container;
    private final String title;

    CrossForgeScreen(CrossForgeContainer container, String title) {
        super(container);
        this.container = container;
        this.title = title;
        xSize = container.layout.width();
        ySize = container.layout.height();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        container.layout.tooltip(view(mouseX, mouseY)).ifPresent(text -> drawHoveringText(translate(text), mouseX, mouseY));
        ItemStack sample = PlatformScreens.item(container.layout.hoveredItem(view(mouseX, mouseY)));
        if (!sample.isEmpty() && mc.player.inventory.getItemStack().isEmpty()) {
            renderToolTip(sample, mouseX, mouseY);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        container.layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                drawRect(guiLeft + x, guiTop + y, guiLeft + x + width, guiTop + y + height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                String label = translate(text);
                fontRenderer.drawString(label, guiLeft + (centered ? x - fontRenderer.getStringWidth(label) / 2 : x), guiTop + y, argb);
            }

            /** 照明と奥行きは、枠のアイテムを描くときと同じにし、終わったら四角と文字を描ける状態に戻す。 */
            @Override
            public void item(int number, int x, int y) {
                RenderHelper.enableGUIStandardItemLighting();
                GlStateManager.enableRescaleNormal();
                GlStateManager.enableDepth();
                itemRender.renderItemAndEffectIntoGUI(PlatformScreens.item(number), guiLeft + x, guiTop + y);
                GlStateManager.disableDepth();
                GlStateManager.disableRescaleNormal();
                RenderHelper.disableStandardItemLighting();
            }
        }, view(mouseX, mouseY));
    }

    /**
     * 画面の文字は、現代版と同じく、引数を {@code %s} だけで受け取り、書式の誤った訳は、訳のまま出す。
     * I18n.format は {@code String.format} に渡すので、訳の中の「50% full」などで「Format error」と出る。
     */
    @SuppressWarnings("deprecation")
    private static String translate(ScreenText text) {
        String format = I18n.translateToLocal(text.key());
        Object[] args = text.args().toArray(new Object[0]);
        if (text.isFirstAKey()) {
            args[0] = I18n.translateToLocal(text.args().get(0));
        }
        try {
            // キーではなく訳を渡す。キーを渡すと、書式の誤った訳のときに、例外にならずにキーが出る
            return new TextComponentTranslation(format, args).getUnformattedText();
        } catch (TextComponentTranslationFormatException e) {
            return format;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button == 0 && container.layout.click(container.windowId, view(mouseX, mouseY))) {
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1));
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private ScreenView view(int mouseX, int mouseY) {
        return new ScreenView(container.values, mouseX - guiLeft, mouseY - guiTop);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(title, 8, 6, 0x404040);
    }
}
