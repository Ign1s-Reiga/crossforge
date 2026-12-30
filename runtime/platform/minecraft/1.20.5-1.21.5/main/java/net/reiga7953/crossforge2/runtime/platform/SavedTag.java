package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/** ブロックエンティティの保存先としての NBT。 */
final class SavedTag {
    private SavedTag() {
    }

    record Reader(CompoundTag tag, HolderLookup.Provider registries) implements SaveReader {
        @Override
        public Set<String> names() {
            return TagValues.names(tag);
        }

        @Override
        public OptionalLong getLong(String name) {
            return tag.get(name) instanceof NumericTag number ? OptionalLong.of(TagValues.number(number)) : OptionalLong.empty();
        }

        @Override
        public Optional<String> getString(String name) {
            return tag.get(name) instanceof StringTag text ? Optional.of(TagValues.text(text)) : Optional.empty();
        }

        @Override
        public Optional<CrossItemStack> getStack(String name) {
            return tag.get(name) instanceof CompoundTag saved ? ItemStack.parse(registries, saved).map(PlatformStack::new) : Optional.empty();
        }

        @Override
        public Optional<SaveReader> child(String name) {
            return tag.get(name) instanceof CompoundTag child ? Optional.of(new Reader(child, registries)) : Optional.empty();
        }
    }

    record Writer(CompoundTag tag, HolderLookup.Provider registries) implements SaveWriter {
        @Override
        public void putLong(String name, long value) {
            tag.putLong(name, value);
        }

        @Override
        public void putString(String name, String value) {
            tag.putString(name, value);
        }

        @Override
        public void putStack(String name, CrossItemStack stack) {
            tag.put(name, ((PlatformStack) stack).stack().save(registries));
        }

        @Override
        public SaveWriter child(String name) {
            CompoundTag child = new CompoundTag();
            tag.put(name, child);
            return new Writer(child, registries);
        }

        @Override
        public void copy(SaveReader source) {
            tag.merge(((Reader) source).tag());
        }
    }
}
