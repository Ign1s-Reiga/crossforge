package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 検査用の MOD（machines/）に、API を使った命令を 1 つずつ実行させる。 */
final class TckWand {
    static final String MOD = "tckmachines";

    private final TckHost host;

    TckWand(TckHost host) {
        this.host = host;
    }

    /** 命令の一覧は、検査用の MOD の Machines#run にある。 */
    String ask(String command, BlockPosition pos, String... args) {
        host.hold(wand(command, pos, args));
        host.rightClick();
        return result(host.held());
    }

    /** このプレイヤーに実行させる。 */
    static String ask(TckPlayer player, String command, BlockPosition pos, String... args) {
        player.setInventory(0, wand(command, pos, args));
        player.useItem();
        return result(player.inventory(0));
    }

    static CrossItemStack wand(String command, BlockPosition pos, String... args) {
        CrossItemStack wand = TckBlockEntities.stack(MOD + ":wand", 1);
        wand.set(TckWand.<String>key("command"), command + " " + words(pos) + (args.length == 0 ? "" : " " + String.join(" ", args)));
        return wand;
    }

    static String result(CrossItemStack wand) {
        return wand.get(TckWand.<String>key("result"));
    }

    static String words(BlockPosition pos) {
        return pos.x() + " " + pos.y() + " " + pos.z();
    }

    @SuppressWarnings("unchecked")
    static <T> DataKey<T> key(String name) {
        return (DataKey<T>) CrossForgeRuntime.get().dataKey(Id.of(MOD, name));
    }
}
