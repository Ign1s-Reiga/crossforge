package net.reiga7953.crossforge2.api.blockentity;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;

/** 登録済みのブロックエンティティの種類。 */
public interface CrossBlockEntityType {
    Id id();

    /** その場所にある、この種類のブロックエンティティ。違う種類か、読み込まれていなければ空。 */
    Optional<CrossBlockEntity> at(CrossWorld world, BlockPosition pos);
}
