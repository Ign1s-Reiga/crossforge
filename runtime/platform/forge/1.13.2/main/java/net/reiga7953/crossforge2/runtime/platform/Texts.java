package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.reiga7953.crossforge2.runtime.TranslatedText;

final class Texts {
    private Texts() {
    }

    static ITextComponent of(TranslatedText text) {
        return new TextComponentTranslation(text.key(), text.args().toArray());
    }
}
