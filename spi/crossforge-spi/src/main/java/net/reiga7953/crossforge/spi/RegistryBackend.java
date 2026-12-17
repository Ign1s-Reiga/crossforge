package net.reiga7953.crossforge.spi;

import net.reiga7953.crossforge.api.Handle;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.item.DataKey;
import net.reiga7953.crossforge.api.item.DataType;
import net.reiga7953.crossforge.api.registry.BlockDef;
import net.reiga7953.crossforge.api.registry.CrossBlock;
import net.reiga7953.crossforge.api.registry.CrossItem;
import net.reiga7953.crossforge.api.registry.ItemDef;
import net.reiga7953.crossforge.api.world.CrossSound;

/**
 * 定義を受け取り、適切な時期にプラットフォームへ登録する。
 * ID の重複と凍結後の呼び出しは crossforge-runtime-common が先に弾く。呼び出しは直列化される。
 */
public interface RegistryBackend {
    Handle<CrossItem> registerItem(Id id, ItemDef def);

    /** ブロックと、それを置くための同じ ID のアイテムを登録する。壊すと自分自身を落とすところまで backend が用意する。 */
    Handle<CrossBlock> registerBlock(Id id, BlockDef def);

    Handle<CrossSound> registerSound(Id id);

    <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue);
}
