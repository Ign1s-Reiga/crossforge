package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.blaze3d.matrix.MatrixStack;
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
        imageWidth = menu.layout.width();
        imageHeight = menu.layout.height();
    }

    @Override
    public void render(MatrixStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
        menu.layout.tooltip(view(mouseX, mouseY)).ifPresent(text -> renderTooltip(pose, component(text), mouseX, mouseY));
        ItemStack sample = PlatformScreens.item(menu.layout.hoveredItem(view(mouseX, mouseY)));
        if (!sample.isEmpty() && minecraft.player.inventory.getCarried().isEmpty()) {
            renderTooltip(pose, sample, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(MatrixStack pose, float partialTick, int mouseX, int mouseY) {
        menu.layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                int left = leftPos + x;
                int top = topPos + y;
                AbstractGui.fill(pose, left, top, left + width, top + height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                ITextComponent label = component(text);
                int left = leftPos + (centered ? x - font.width(label) / 2 : x);
                font.draw(pose, label, left, topPos + y, argb);
            }

            @Override
            public void item(int number, int x, int y) {
                itemRenderer.renderAndDecorateItem(PlatformScreens.item(number), leftPos + x, topPos + y);
            }
        }, view(mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && menu.layout.click(menu.containerId, view((int) Math.floor(mouseX), (int) Math.floor(mouseY)))) {
            minecraft.getSoundManager().play(SimpleSound.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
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
        return new ScreenView(menu.values, mouseX - leftPos, mouseY - topPos);
    }

    /** 持ち物の見出しは、置く場所が画面によって違うので描かない。 */
    @Override
    protected void renderLabels(MatrixStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, titleLabelX, titleLabelY, 0xFF404040);
    }
}
