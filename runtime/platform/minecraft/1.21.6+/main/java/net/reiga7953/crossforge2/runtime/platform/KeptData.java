package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.SaveReader;

import java.util.Optional;

/** 落ちるアイテムに写した中身。minecraft:custom_data の中の crossforge2 に入れる。 */
final class KeptData {
    private KeptData() {
    }

    static void write(BlockEntityCore core, Level level, ItemStack stack) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        core.saveKept(new SavedTag.Writer(output));
        CompoundTag saved = output.buildResult();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(PlatformBlockEntity.ROOT, saved));
    }

    static Optional<SaveReader> read(Level level, ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().get(PlatformBlockEntity.ROOT) instanceof CompoundTag saved
                ? Optional.of(new SavedTag.Reader(saved, level.registryAccess().createSerializationContext(NbtOps.INSTANCE))) : Optional.empty();
    }
}
