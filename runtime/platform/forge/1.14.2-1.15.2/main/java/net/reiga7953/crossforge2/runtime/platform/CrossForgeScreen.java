package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.audio.SimpleSound;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;

/** クライアント専用。背景と枠は {@link CrossForgeMenu#layout} が描く。 */
final class CrossForgeScreen extends ContainerScreen<CrossForgeMenu> {
    CrossForgeScreen(CrossForgeMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(menu, inventory, title);
        xSize = menu.layout.width();
        ySize = menu.layout.height();
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        super.render(mouseX, mouseY, partialTick);
        renderHoveredToolTip(mouseX, mouseY);
        container.layout.tooltip(view(mouseX, mouseY)).ifPresent(text -> renderTooltip(component(text).getFormattedText(), mouseX, mouseY));
        ItemStack sample = PlatformScreens.item(container.layout.hoveredItem(view(mouseX, mouseY)));
        if (!sample.isEmpty() && minecraft.player.inventory.getItemStack().isEmpty()) {
            renderTooltip(sample, mouseX, mouseY);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick, int mouseX, int mouseY) {
        container.layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                int left = guiLeft + x;
                int top = guiTop + y;
                AbstractGui.fill(left, top, left + width, top + height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                String label = component(text).getFormattedText();
                int left = guiLeft + (centered ? x - font.getStringWidth(label) / 2 : x);
                font.drawString(label, left, guiTop + y, argb);
            }

            @Override
            public void item(int number, int x, int y) {
                ScreenItems.draw(itemRenderer, PlatformScreens.item(number), guiLeft + x, guiTop + y);
            }
        }, view(mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && container.layout.click(container.windowId, view((int) Math.floor(mouseX), (int) Math.floor(mouseY)))) {
            minecraft.getSoundHandler().play(SimpleSound.master(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static ITextComponent component(ScreenText text) {
        // Java 8 の toArray() は String[] を返すことがあり、翻訳の部品を入れられない
        Object[] args = text.args().toArray(new Object[0]);
        if (text.isFirstAKey()) {
            args[0] = new TranslationTextComponent(text.args().get(0));
        }
        return new TranslationTextComponent(text.key(), args);
    }

    private ScreenView view(int mouseX, int mouseY) {
        return new ScreenView(container.values, mouseX - guiLeft, mouseY - guiTop);
    }

    /** 持ち物の見出しは、置く場所が画面によって違うので描かない。 */
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        font.drawString(title.getFormattedText(), 8, 6, 0xFF404040);
    }
}
