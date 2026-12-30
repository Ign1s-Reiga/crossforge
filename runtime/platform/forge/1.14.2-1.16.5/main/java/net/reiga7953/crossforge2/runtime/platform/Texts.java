package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.reiga7953.crossforge2.runtime.TranslatedText;

final class Texts {
    private Texts() {
    }

    static ITextComponent of(TranslatedText text) {
        return new TranslationTextComponent(text.key(), text.args().toArray());
    }
}
