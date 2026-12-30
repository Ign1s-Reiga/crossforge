package net.reiga7953.crossforge2.api.values;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;

/** 値の表。中身はサーバーだけが持つので、クライアント側のワールドを渡すと、一人用でも空になる。 */
public interface ValueTable {
    Id id();

    /** アイテムの行。ID で書いた行が、総称で書いた行より先。{@code CrossItemStack.itemId()} の形の ID で引く。 */
    Optional<ValueRow> item(CrossWorld world, Id item);

    /** 生き物の行。{@code CrossLiving.typeId()} の形の ID で引く。 */
    Optional<ValueRow> living(CrossWorld world, Id type);
}
