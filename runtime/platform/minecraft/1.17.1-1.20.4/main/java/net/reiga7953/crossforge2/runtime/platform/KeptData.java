package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.SaveReader;

import java.util.Optional;

/** 落ちるアイテムに写した中身。DataKey と同じ複合タグに入る。DataKey の名前には「:」があるので、重ならない。 */
final class KeptData {
    private KeptData() {
    }

    static void write(BlockEntityCore core, Level level, ItemStack stack) {
        core.saveKept(new SavedTag.Writer(stack.getOrCreateTagElement(PlatformBlockEntity.ROOT)));
    }

    static Optional<SaveReader> read(Level level, ItemStack stack) {
        return Optional.ofNullable(stack.getTagElement(PlatformBlockEntity.ROOT)).map(SavedTag.Reader::new);
    }
}
