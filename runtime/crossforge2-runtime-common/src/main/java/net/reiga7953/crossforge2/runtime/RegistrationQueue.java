package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.spi.RegistryBackend;

import java.util.ArrayList;
import java.util.List;

/** ローダーが登録の時期を知らせるまで、登録内容をためておく。backend はこれを継承し、その時期にまとめて登録してハンドルを確定する。 */
public abstract class RegistrationQueue implements RegistryBackend {
    /** 登録待ちの要素。 */
    protected record Pending<D, T>(D def, DeferredHandle<T> handle) {
        public Id id() {
            return handle.id();
        }
    }

    protected final List<Pending<ItemDef, CrossItem>> items = new ArrayList<>();
    protected final List<Pending<BlockDef, CrossBlock>> blocks = new ArrayList<>();
    protected final List<DeferredHandle<CrossSound>> sounds = new ArrayList<>();

    @Override
    public Handle<CrossItem> registerItem(Id id, ItemDef def) {
        DeferredHandle<CrossItem> handle = new DeferredHandle<>(id);
        items.add(new Pending<>(def, handle));
        return handle;
    }

    @Override
    public Handle<CrossBlock> registerBlock(Id id, BlockDef def) {
        DeferredHandle<CrossBlock> handle = new DeferredHandle<>(id);
        blocks.add(new Pending<>(def, handle));
        return handle;
    }

    @Override
    public Handle<CrossSound> registerSound(Id id) {
        DeferredHandle<CrossSound> handle = new DeferredHandle<>(id);
        sounds.add(handle);
        return handle;
    }
}
