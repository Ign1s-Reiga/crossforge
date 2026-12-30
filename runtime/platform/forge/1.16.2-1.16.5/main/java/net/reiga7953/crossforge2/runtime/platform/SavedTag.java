package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.nbt.NumberNBT;
import net.minecraft.nbt.StringNBT;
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

    static final class Reader implements SaveReader {
        private final CompoundNBT tag;

        Reader(CompoundNBT tag) {
            this.tag = tag;
        }

        CompoundNBT tag() {
            return tag;
        }

        @Override
        public Set<String> names() {
            return tag.getAllKeys();
        }

        @Override
        public OptionalLong getLong(String name) {
            INBT value = tag.get(name);
            return value instanceof NumberNBT ? OptionalLong.of(((NumberNBT) value).getAsLong()) : OptionalLong.empty();
        }

        @Override
        public Optional<String> getString(String name) {
            INBT value = tag.get(name);
            return value instanceof StringNBT ? Optional.of(value.getAsString()) : Optional.empty();
        }

        @Override
        public Optional<CrossItemStack> getStack(String name) {
            INBT value = tag.get(name);
            ItemStack stack = value instanceof CompoundNBT ? ItemStack.of((CompoundNBT) value) : ItemStack.EMPTY;
            return stack.isEmpty() ? Optional.empty() : Optional.of(new PlatformStack(stack));
        }

        @Override
        public Optional<SaveReader> child(String name) {
            INBT value = tag.get(name);
            return value instanceof CompoundNBT ? Optional.of(new Reader((CompoundNBT) value)) : Optional.empty();
        }
    }

    static final class Writer implements SaveWriter {
        private final CompoundNBT tag;

        Writer(CompoundNBT tag) {
            this.tag = tag;
        }

        CompoundNBT tag() {
            return tag;
        }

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
            tag.put(name, ((PlatformStack) stack).stack().save(new CompoundNBT()));
        }

        @Override
        public SaveWriter child(String name) {
            CompoundNBT child = new CompoundNBT();
            tag.put(name, child);
            return new Writer(child);
        }

        @Override
        public void copy(SaveReader source) {
            tag.merge(((Reader) source).tag());
        }
    }
}
