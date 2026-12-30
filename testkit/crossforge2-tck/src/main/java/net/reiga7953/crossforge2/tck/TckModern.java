package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;

import java.util.LinkedHashMap;
import java.util.Map;

/** crossforge2-modern の手順。提供しているターゲットだけで実行し、modern.json に書き出す。 */
final class TckModern {
    private static PlayerAttachment<Integer> mana;
    private static PlayerAttachment<Long> souls;
    private static PlayerAttachment<String> title;
    private static PlayerAttachment<Boolean> flag;

    private TckModern() {
    }

    static void register(Attachments attachments) {
        mana = attachments.player("mana", AttachmentDef.create(DataType.INT, 20));
        souls = attachments.player("souls", AttachmentDef.create(DataType.LONG, 0L));
        title = attachments.player("title", AttachmentDef.create(DataType.STRING, "none").keepOnDeath());
        flag = attachments.player("flag", AttachmentDef.create(DataType.BOOL, false));
    }

    static boolean isAvailable() {
        return mana != null;
    }

    static Map<String, Object> run(TckHost host) {
        Map<String, Object> seen = new LinkedHashMap<>();
        seen.put("attachment.default", describe(host));
        TckMod.onUse = use -> {
            mana.set(use.player(), -5);
            souls.set(use.player(), -5_000_000_000L);
            title.set(use.player(), "日本語");
            flag.set(use.player(), true);
        };
        host.holdNew(TckMod.PROBE);
        host.rightClick();
        seen.put("attachment.set", describe(host));
        seen.put("attachment.stored", host.storedAttachment(Id.of(TckMod.MOD_ID, "mana")) + " " + host.storedAttachment(Id.of(TckMod.MOD_ID, "souls"))
                + " " + host.storedAttachment(Id.of(TckMod.MOD_ID, "title"))
                + " " + host.storedAttachment(Id.of(TckMod.MOD_ID, "flag")));
        host.reloadPlayer();
        seen.put("attachment.saved", describe(host));
        host.respawnPlayer(true);
        seen.put("attachment.returned", describe(host));
        host.respawnPlayer(false);
        seen.put("attachment.respawned", describe(host));
        TckMod.onUse = use -> title.remove(use.player());
        host.holdNew(TckMod.PROBE);
        host.rightClick();
        seen.put("attachment.removed", describe(host));
        return seen;
    }

    /** MOD と同じように、イベントで渡されたプレイヤーから読む。 */
    private static String describe(TckHost host) {
        String[] values = new String[1];
        TckMod.onUse = use -> values[0] = mana.get(use.player()) + " / " + souls.get(use.player()) + " / " + title.get(use.player()) + " / " + flag.get(use.player());
        host.holdNew(TckMod.PROBE);
        host.rightClick();
        TckMod.onUse = use -> { };
        return values[0];
    }
}
