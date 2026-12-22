package net.reiga7953.crossforge2.api.world;

import java.util.UUID;

/**
 * プレイヤーへの窓口。イベント 1 回の範囲でだけ有効で、保持してはいけない。
 */
public interface CrossPlayer {
    UUID uuid();

    String name();

    Position position();
}
