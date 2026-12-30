package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.INBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagString;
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
        private final NBTTagCompound tag;

        Reader(NBTTagCompound tag) {
            this.tag = tag;
        }

        NBTTagCompound tag() {
            return tag;
        }

        @Override
        public Set<String> names() {
            return tag.keySet();
        }

        @Override
        public OptionalLong getLong(String name) {
            INBTBase value = tag.getTag(name);
            return value instanceof NBTPrimitive ? OptionalLong.of(((NBTPrimitive) value).getLong()) : OptionalLong.empty();
        }

        @Override
        public Optional<String> getString(String name) {
            INBTBase value = tag.getTag(name);
            return value instanceof NBTTagString ? Optional.of(value.getString()) : Optional.empty();
        }

        @Override
        public Optional<CrossItemStack> getStack(String name) {
            INBTBase value = tag.getTag(name);
            ItemStack stack = value instanceof NBTTagCompound ? ItemStack.read((NBTTagCompound) value) : ItemStack.EMPTY;
            return stack.isEmpty() ? Optional.empty() : Optional.of(new PlatformStack(stack));
        }

        @Override
        public Optional<SaveReader> child(String name) {
            INBTBase value = tag.getTag(name);
            return value instanceof NBTTagCompound ? Optional.of(new Reader((NBTTagCompound) value)) : Optional.empty();
        }
    }

    static final class Writer implements SaveWriter {
        private final NBTTagCompound tag;

        Writer(NBTTagCompound tag) {
            this.tag = tag;
        }

        NBTTagCompound tag() {
            return tag;
        }

        @Override
        public void putLong(String name, long value) {
            tag.setLong(name, value);
        }

        @Override
        public void putString(String name, String value) {
            tag.setString(name, value);
        }

        @Override
        public void putStack(String name, CrossItemStack stack) {
            tag.setTag(name, ((PlatformStack) stack).stack().write(new NBTTagCompound()));
        }

        @Override
        public SaveWriter child(String name) {
            NBTTagCompound child = new NBTTagCompound();
            tag.setTag(name, child);
            return new Writer(child);
        }

        @Override
        public void copy(SaveReader source) {
            tag.merge(((Reader) source).tag());
        }
    }
}
