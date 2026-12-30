package net.reiga7953.crossforge2.runtime.platform;

import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueOutput;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/** ブロックエンティティの保存先。ValueInput では名前の一覧を読めないので、読むときは NBT のまま受け取る。 */
final class SavedTag {
    private static final MapCodec<CompoundTag> CONTENTS = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private SavedTag() {
    }

    record Reader(CompoundTag tag, DynamicOps<Tag> ops) implements SaveReader {
        @Override
        public Set<String> names() {
            return tag.keySet();
        }

        @Override
        public OptionalLong getLong(String name) {
            return tag.get(name) instanceof NumericTag number ? OptionalLong.of(number.longValue()) : OptionalLong.empty();
        }

        @Override
        public Optional<String> getString(String name) {
            return tag.get(name) instanceof StringTag text ? Optional.of(text.value()) : Optional.empty();
        }

        @Override
        public Optional<CrossItemStack> getStack(String name) {
            return tag.get(name) instanceof CompoundTag saved
                    ? ItemStack.CODEC.parse(ops, saved).result().map(PlatformStack::new)
                    : Optional.empty();
        }

        @Override
        public Optional<SaveReader> child(String name) {
            return tag.get(name) instanceof CompoundTag child ? Optional.of(new Reader(child, ops)) : Optional.empty();
        }
    }

    record Writer(ValueOutput output) implements SaveWriter {
        @Override
        public void putLong(String name, long value) {
            output.putLong(name, value);
        }

        @Override
        public void putString(String name, String value) {
            output.putString(name, value);
        }

        @Override
        public void putStack(String name, CrossItemStack stack) {
            output.store(name, ItemStack.CODEC, ((PlatformStack) stack).stack());
        }

        @Override
        public SaveWriter child(String name) {
            return new Writer(output.child(name));
        }

        @Override
        public void copy(SaveReader source) {
            output.store(CONTENTS, ((Reader) source).tag());
        }
    }
}
