package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.Arrays;

/** 翻訳する前の、キーと値。1.19 で文字の作りが変わった。 */
final class TckTexts {
    private TckTexts() {
    }

    static String describe(Component text) {
        return text.getContents() instanceof TranslatableContents contents ? contents.getKey() + Arrays.toString(contents.getArgs()) : text.getString();
    }
}
