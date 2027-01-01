package net.reiga7953.crossforge2.spi;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossWorld;

import java.util.Optional;

/**
 * ブロックエンティティの登録と、プラットフォームとの受け渡し。中身、保存、出し入れの計算は crossforge2-runtime-common が受け持つ。
 * 提供する backend は、{@link StackBackend} の追加分も実装する。
 */
public interface BlockEntityBackend {
    /** @param block 登録済みのブロックの ID。ブロックエンティティの登録名にもなる */
    void registerBlockEntity(Id block, BlockEntityFactory factory);

    /**
     * その場所にある、{@link #registerBlockEntity} で登録したブロックエンティティ。無いか、読み込まれていなければ空。読み込みは起こさない。
     *
     * @return 同じブロックエンティティには、いつも同じ実体
     */
    Optional<BlockEntityCore> find(CrossWorld world, BlockPosition position);
}
