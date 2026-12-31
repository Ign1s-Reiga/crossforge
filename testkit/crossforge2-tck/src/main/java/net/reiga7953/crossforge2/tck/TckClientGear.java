package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 実際のクライアントで、性能がデータで決まる道具を使う手順。掘る速さは両側で計算するので、食い違うと、掘ったブロックが戻る。
 * 層ごとの色、耐久の棒、説明の攻撃力は、gear-*.png を人が見る。
 */
final class TckClientGear {
    /** 説明を見るための画面を開くブロック。ほかの手順のブロックから離す。 */
    private static final int CRATE = 52;
    /** 掘るブロック。crate の前に立ったまま届く。 */
    private static final int STONE = 54;
    /** crate の画面の、手持ちの 0 番の枠。 */
    private static final int SLOT_X = 16;
    private static final int SLOT_Y = 206;
    private static final int SLOT_SIZE = 18;
    /** 手持ちに並べる道具の種類と、性能の値と、減らす回数。 */
    private static final String[][] TOOLS = {{"pickaxe", "2", "100"}, {"pickaxe", "0", "0"}, {"pickaxe", "1", "0"}, {"pickaxe", "3", "0"}, {"pickaxe", "4", "0"},
            {"sword", "2", "0"}, {"sword", "0", "3"}, {"sword", "1", "2"}, {"sword", "3", "0"}};

    private final TckClient client;
    private final TckClientScreens screens;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientGear(TckClient client, TckClientScreens screens, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.screens = screens;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        if (TckGear.gear == null) {
            return;
        }
        steps.then(() -> ask.accept("prepare"));
        steps.ticks(20);
        // 明るさが変わりきるまで
        steps.then(() -> screens.aim(CRATE));
        steps.ticks(40);
        steps.then(() -> client.screenshot("gear-hand.png"));
        screens.open(steps, "gear-tools", CRATE, "Sample Crate");
        for (int slot : new int[] {0, 5, 6}) {
            steps.then(() -> client.hover(SLOT_X + slot * SLOT_SIZE, SLOT_Y));
            steps.ticks(5);
            steps.then(() -> client.screenshot("gear-tooltip-" + slot + ".png"));
        }
        // 画面を開いている間は、ゲームが、掘るのをやめさせない
        for (int level : new int[] {0, 2, 3, 4}) {
            mine(steps, level);
        }
        steps.then(client::closeScreen);
        steps.ticks(5);
    }

    private void mine(TckSteps steps, int level) {
        steps.then(() -> ask.accept("mine " + level));
        steps.ticks(20);
        int[] ticks = {0};
        steps.until("掘り終わる", () -> {
            ticks[0]++;
            return client.mine(BlockPosition.of(STONE, (int) Math.floor(client.position().y()), 0));
        });
        steps.then(() -> report.accept("client.mine." + level, ticks[0] + " ticks"));
        steps.ticks(20);
        steps.then(() -> ask.accept("mined " + level));
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        TckPlayer player = world.player(ctx.player().name());
        BlockPosition stone = BlockPosition.of(STONE, world.ground(), 0);
        String[] words = question.split(" ");
        switch (words[0]) {
            case "prepare":
                world.command("time set 6000");
                world.command("setblock " + CRATE + " " + world.ground() + " 0 " + TckWand.MOD + ":crate");
                for (int slot = TOOLS.length - 1; slot >= 0; slot--) {
                    // 減らせるのは利き手のものだけ
                    player.setInventory(0, TckGear.tool(TckWand.MOD + ":gear_" + TOOLS[slot][0], Integer.parseInt(TOOLS[slot][1])));
                    player.wear(Integer.parseInt(TOOLS[slot][2]));
                    player.setInventory(slot, TckBlockEntities.copy(player.inventory(0), 1));
                }
                break;
            case "mine":
                world.command("setblock " + TckWand.words(stone) + " minecraft:stone");
                player.setInventory(0, TckGear.tool(TckGear.PICKAXE, Integer.parseInt(words[1])));
                break;
            default:
                // 地面の高さは、版で違う
                seen.put("server.mine." + words[1], world.stateAt(stone).replaceFirst("\\[.*", "") + ", "
                        + TckGear.state(player.inventory(0)).replace(" " + stone, "").replace(ctx.player().name(), "me"));
        }
    }
}
