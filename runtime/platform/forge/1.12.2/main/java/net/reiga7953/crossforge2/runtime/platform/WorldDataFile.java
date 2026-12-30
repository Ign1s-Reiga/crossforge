package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.WorldSavedData;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.function.Function;

/** 保存の 1 つのファイル。中身の形は共通部が決める。この版のゲームは、名前だけを渡すコンストラクタを自分で呼び、すぐに読み込ませる。 */
public final class WorldDataFile extends WorldSavedData {
    static final String NAME = "crossforge2_owners";

    /** {@link #core} が作られるまで持っておく、読み込んだ中身。 */
    private NBTTagCompound saved = new NBTTagCompound();
    private WorldDataCore core;

    public WorldDataFile(String name) {
        super(name);
    }

    WorldDataCore core(Function<Runnable, WorldDataCore> create) {
        if (core == null) {
            core = create.apply(this::markDirty);
            core.load(new SavedTag.Reader(saved));
            saved = null;
        }
        return core;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        saved = tag;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        if (core == null) {
            return saved;
        }
        core.save(new SavedTag.Writer(tag));
        return tag;
    }
}
