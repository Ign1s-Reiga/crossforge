package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API 1 との混在と、API 1 で保存したデータの引き継ぎ（設計書 24 章）。tckCompat が、同じワールドで 2 つのサーバーを順に起動する。
 * 1 回目は API 1 と API 2 の前提MODを並べ、API 1 版の carryover を使って保存する。2 回目は API 2 だけにして、API 2 版の carryover で読む。
 */
final class TckCompat {
    /** "save" か "load"。tckCompat 以外では null。 */
    static final String MODE = System.getProperty("crossforge.tck.compat");

    private static final Id TOKEN = Id.of("carryover", "token");
    private static final Id USES = Id.of("carryover", "uses");
    private static final Id MANA = Id.of("carryover", "mana");

    private TckCompat() {
    }

    static Map<String, Object> run(TckHost host) {
        return "save".equals(MODE) ? save(host) : load(host);
    }

    /** 両方の前提MODが同じゲームで動くことを確かめてから、API 1 版の carryover でデータを作って残す。 */
    private static Map<String, Object> save(TckHost host) {
        Map<String, Object> seen = new LinkedHashMap<>();
        seen.put("api1.registered", host.hasContent("ITEM", TOKEN.toString()));
        boolean[] used = {false};
        TckMod.onUse = use -> used[0] = true;
        host.holdNew(TckMod.PROBE);
        host.rightClick();
        seen.put("api2.used", used[0]);

        host.holdNew(TOKEN);
        host.drainSounds();
        host.rightClick();
        seen.put("api1.sounds", host.drainSounds());
        seen.put("api1.uses", host.storedComponent(USES));
        seen.put("api1.mana", host.storedAttachment(MANA));
        host.store(0);
        host.savePlayer();
        return seen;
    }

    /** API 1 が保存したアイテムのデータとプレイヤーのデータを、API 2 版の carryover が読み、続けて増やせることを確かめる。 */
    private static Map<String, Object> load(TckHost host) {
        Map<String, Object> seen = new LinkedHashMap<>();
        host.loadPlayer();
        seen.put("carried.mana", host.storedAttachment(MANA));
        seen.put("carried.restored", host.restore(0));
        seen.put("carried.uses", host.storedComponent(USES));
        host.drainSounds();
        host.rightClick();
        seen.put("carried.sounds", host.drainSounds());
        seen.put("carried.usesAfter", host.storedComponent(USES));
        seen.put("carried.manaAfter", host.storedAttachment(MANA));
        return seen;
    }
}
