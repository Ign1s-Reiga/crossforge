package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.reiga7953.crossforge2.runtime.TranslatedText;
import net.reiga7953.crossforge2.spi.ScreenText;

final class Texts {
    private Texts() {
    }

    static Component of(TranslatedText text) {
        return Component.translatable(text.key(), text.args().toArray());
    }

    static Component of(ScreenText text) {
        Object[] args = text.args().toArray();
        if (text.isFirstAKey()) {
            args[0] = Component.translatable(text.args().get(0));
        }
        return Component.translatable(text.key(), args);
    }
}
