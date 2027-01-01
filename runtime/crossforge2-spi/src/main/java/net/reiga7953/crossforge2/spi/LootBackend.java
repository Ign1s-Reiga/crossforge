package net.reiga7953.crossforge2.spi;


import net.reiga7953.crossforge2.api.Id;

import java.util.Map;

/** チェストの戦利品に足す。 */
public interface LootBackend {
    /** 登録が締め切られたときに 1 回だけ呼ばれる。使う MOD が無ければ呼ばれない。 */
    void listen(LootCore core);

    /**
     * {@link #listen} が呼ばれたあとで、前提MODの仮想のデータパックに足すファイル。{@link GearBackend#dropFiles()} と同じ名前のものは、
     * こちらで上書きされるので、両方の内容を入れる。
     *
     * @return 名前空間と {@code .json} を除いたパス → 中身
     */
    default Map<Id, String> lootFiles() {
        return Map.of();
    }
}
