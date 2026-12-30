package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
        menu.layout.tooltip(view(mouseX, mouseY)).ifPresent(text -> renderTooltip(pose, Texts.of(text), mouseX, mouseY));
        ItemStack sample = PlatformScreens.item(menu.layout.hoveredItem(view(mouseX, mouseY)));
        if (!sample.isEmpty() && menu.getCarried().isEmpty()) {
            renderTooltip(pose, sample, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        menu.layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                int left = leftPos + x;
                int top = topPos + y;
                GuiComponent.fill(pose, left, top, left + width, top + height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                Component label = Texts.of(text);
                int left = leftPos + (centered ? x - font.width(label) / 2 : x);
                font.draw(pose, label, left, topPos + y, argb);
            }

            @Override
            public void item(int number, int x, int y) {
                ScreenItems.draw(itemRenderer, pose, PlatformScreens.item(number), leftPos + x, topPos + y);
            }
        }, view(mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && menu.layout.click(menu.containerId, view((int) Math.floor(mouseX), (int) Math.floor(mouseY)))) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private ScreenView view(int mouseX, int mouseY) {
        return new ScreenView(menu.values, mouseX - leftPos, mouseY - topPos);
    }

    /** 持ち物の見出しは、置く場所が画面によって違うので描かない。 */
    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, titleLabelX, titleLabelY, 0xFF404040);
    }
}
