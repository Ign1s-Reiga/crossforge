package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.reiga7953.crossforge2.runtime.TranslatedText;
import net.reiga7953.crossforge2.spi.ScreenText;

final class Texts {
    private Texts() {
    }

    static Component of(TranslatedText text) {
        return new TranslatableComponent(text.key(), text.args().toArray());
    }

    static Component of(ScreenText text) {
        Object[] args = text.args().toArray();
        if (text.isFirstAKey()) {
            args[0] = new TranslatableComponent(text.args().get(0));
        }
        return new TranslatableComponent(text.key(), args);
    }
}
