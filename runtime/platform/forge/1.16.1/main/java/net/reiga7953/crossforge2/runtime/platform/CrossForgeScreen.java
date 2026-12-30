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
        xSize = menu.layout.width();
        ySize = menu.layout.height();
    }

    @Override
    public void func_230430_a_(MatrixStack pose, int mouseX, int mouseY, float partialTick) {
        func_230446_a_(pose);
        super.func_230430_a_(pose, mouseX, mouseY, partialTick);
        func_230459_a_(pose, mouseX, mouseY);
        container.layout.tooltip(view(mouseX, mouseY)).ifPresent(text -> func_238652_a_(pose, component(text), mouseX, mouseY));
        ItemStack sample = PlatformScreens.item(container.layout.hoveredItem(view(mouseX, mouseY)));
        if (!sample.isEmpty() && field_230706_i_.player.inventory.getItemStack().isEmpty()) {
            func_230457_a_(pose, sample, mouseX, mouseY);
        }
    }

    @Override
    protected void func_230450_a_(MatrixStack pose, float partialTick, int mouseX, int mouseY) {
        container.layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                int left = guiLeft + x;
                int top = guiTop + y;
                AbstractGui.func_238467_a_(pose, left, top, left + width, top + height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                ITextComponent label = component(text);
                int left = guiLeft + (centered ? x - field_230712_o_.func_238414_a_(label) / 2 : x);
                field_230712_o_.func_238422_b_(pose, label, left, guiTop + y, argb);
            }

            @Override
            public void item(int number, int x, int y) {
                field_230707_j_.renderItemAndEffectIntoGUI(PlatformScreens.item(number), guiLeft + x, guiTop + y);
            }
        }, view(mouseX, mouseY));
    }

    @Override
    public boolean func_231044_a_(double mouseX, double mouseY, int button) {
        if (button == 0 && container.layout.click(container.windowId, view((int) Math.floor(mouseX), (int) Math.floor(mouseY)))) {
            field_230706_i_.getSoundHandler().play(SimpleSound.master(SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.func_231044_a_(mouseX, mouseY, button);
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
    protected void func_230451_b_(MatrixStack pose, int mouseX, int mouseY) {
        field_230712_o_.func_238422_b_(pose, field_230704_d_, field_238742_p_, field_238743_q_, 0xFF404040);
    }
}
