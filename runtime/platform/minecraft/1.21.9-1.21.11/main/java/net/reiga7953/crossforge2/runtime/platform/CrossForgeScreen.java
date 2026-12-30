package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;

/** クライアント専用。背景と枠は {@link CrossForgeMenu#layout} が描く。 */
final class CrossForgeScreen extends AbstractContainerScreen<CrossForgeMenu> {
    CrossForgeScreen(CrossForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = menu.layout.width();
        imageHeight = menu.layout.height();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        menu.layout.tooltip(view(mouseX, mouseY)).ifPresent(text -> graphics.setTooltipForNextFrame(font, Texts.of(text), mouseX, mouseY));
        ItemStack sample = PlatformScreens.item(menu.layout.hoveredItem(view(mouseX, mouseY)));
        if (!sample.isEmpty() && menu.getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(font, sample, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        menu.layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                int left = leftPos + x;
                int top = topPos + y;
                graphics.fill(left, top, left + width, top + height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                Component label = Texts.of(text);
                int left = leftPos + (centered ? x - font.width(label) / 2 : x);
                graphics.drawString(font, label, left, topPos + y, argb, false);
            }

            @Override
            public void item(int number, int x, int y) {
                graphics.renderItem(PlatformScreens.item(number), leftPos + x, topPos + y);
            }
        }, view(mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0 && menu.layout.click(menu.containerId, view((int) Math.floor(event.x()), (int) Math.floor(event.y())))) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    private ScreenView view(int mouseX, int mouseY) {
        return new ScreenView(menu.values, mouseX - leftPos, mouseY - topPos);
    }

    /** 持ち物の見出しは、置く場所が画面によって違うので描かない。 */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
    }
}
