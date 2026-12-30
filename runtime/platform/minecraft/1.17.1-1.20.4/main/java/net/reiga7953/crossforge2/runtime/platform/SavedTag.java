package net.reiga7953.crossforge2.runtime.platform;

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

    record Reader(CompoundTag tag) implements SaveReader {
        @Override
        public Set<String> names() {
            return tag.getAllKeys();
        }

        @Override
        public OptionalLong getLong(String name) {
            return tag.get(name) instanceof NumericTag number ? OptionalLong.of(number.getAsLong()) : OptionalLong.empty();
        }

        @Override
        public Optional<String> getString(String name) {
            return tag.get(name) instanceof StringTag text ? Optional.of(text.getAsString()) : Optional.empty();
        }

        @Override
        public Optional<CrossItemStack> getStack(String name) {
            ItemStack stack = tag.get(name) instanceof CompoundTag saved ? ItemStack.of(saved) : ItemStack.EMPTY;
            return stack.isEmpty() ? Optional.empty() : Optional.of(new PlatformStack(stack));
        }

        @Override
        public Optional<SaveReader> child(String name) {
            return tag.get(name) instanceof CompoundTag child ? Optional.of(new Reader(child)) : Optional.empty();
        }
    }

    record Writer(CompoundTag tag) implements SaveWriter {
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
            tag.put(name, ((PlatformStack) stack).stack().save(new CompoundTag()));
        }

        @Override
        public SaveWriter child(String name) {
            CompoundTag child = new CompoundTag();
            tag.put(name, child);
            return new Writer(child);
        }

        @Override
        public void copy(SaveReader source) {
            tag.merge(((Reader) source).tag());
        }
    }
}
