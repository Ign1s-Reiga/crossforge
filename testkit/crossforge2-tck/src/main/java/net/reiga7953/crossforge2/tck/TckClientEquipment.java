package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.network.MessageContext;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 実際のクライアントで、装備の説明と、エンチャントの名前と、掘る速さを調べる手順。掘る速さが両側で食い違うと、掘ったブロックが戻る。
 * 説明の見た目は、equipment-*.png を人が見る。
 */
final class TckClientEquipment {
    private static final int CRATE = 58;
    /** 掘るブロック。crate の前に立ったまま届く。 */
    private static final int STONE = 60;
    /** crate の画面の、手持ちの 0 番の枠。 */
    private static final int SLOT_X = 16;
    private static final int SLOT_Y = 206;

    private final TckClient client;
    private final TckClientScreens screens;
    private final Consumer<String> ask;
    private final BiConsumer<String, String> report;

    /** @param ask サーバーの {@link #answer} に命令を送る */
    TckClientEquipment(TckClient client, TckClientScreens screens, Consumer<String> ask, BiConsumer<String, String> report) {
        this.client = client;
        this.screens = screens;
        this.ask = ask;
        this.report = report;
    }

    // ---- クライアント

    void steps(TckSteps steps) {
        if (TckEquipment.equipment == null) {
            return;
        }
        steps.then(() -> ask.accept("prepare"));
        steps.ticks(20);
        screens.open(steps, "equipment", CRATE, "Oak Crate");
        steps.then(() -> client.hover(SLOT_X, SLOT_Y));
        steps.ticks(5);
        steps.then(() -> {
            client.screenshot("equipment-tooltip.png");
            report.accept("client.tooltip", client.tooltip(0).stream().filter(line -> line.startsWith("tooltip.tckmachines.power") || line.startsWith("enchantment.tckmachines."))
                    .collect(Collectors.joining(", ")));
        });
        steps.then(() -> client.hover(SLOT_X + 18, SLOT_Y));
        steps.ticks(5);
        steps.then(() -> client.screenshot("equipment-book.png"));
        steps.then(() -> ask.accept("mine"));
        steps.ticks(20);
        int[] ticks = {0};
        steps.until("掘り終わる", () -> {
            ticks[0]++;
            return client.mine(BlockPosition.of(STONE, (int) Math.floor(client.position().y()), 0));
        });
        steps.then(() -> report.accept("client.mine", ticks[0] + " ticks"));
        steps.ticks(20);
        steps.then(() -> ask.accept("mined"));
        steps.then(client::closeScreen);
        steps.ticks(5);
    }

    // ---- サーバー

    static void answer(TckHost host, Map<String, Object> seen, String question, MessageContext ctx) {
        TckWorld world = host.world();
        TckPlayer player = world.player(ctx.player().name());
        BlockPosition stone = BlockPosition.of(STONE, world.ground(), 0);
        switch (question) {
            case "prepare":
                world.command("setblock " + CRATE + " " + world.ground() + " 0 " + TckWand.MOD + ":crate");
                player.setInventory(0, TckEquipment.powered("minecraft:iron_sword", "ATTACK_DAMAGE=2"));
                world.command("enchant " + ctx.player().name() + " " + TckWand.MOD + ":keen 3");
                // 台で作った本。画面が次々に開かないように、実際のプレイヤーは使わない
                TckPlayer maker = world.join("TckBinder");
                BlockPosition table = BlockPosition.of(CRATE, world.ground(), 3);
                maker.stand(table.offset(Direction.UP));
                boolean found = false;
                for (int i = 0; i < 2_000 && !found; i++) {
                    found = TckEquipment.roll(world, maker, table, "minecraft:book").contains("enchantment." + TckWand.MOD + ".keen[]");
                }
                seen.put("book", found);
                player.setInventory(1, TckBlockEntities.copy(maker.inventory(0), 1));
                break;
            case "mine":
                world.command("setblock " + TckWand.words(stone) + " minecraft:stone");
                player.setInventory(0, TckEquipment.powered("minecraft:iron_pickaxe", "MINING_SPEED=1"));
                break;
            default:
                CrossItemStack tool = player.inventory(0);
                seen.put("server.mine", world.stateAt(stone) + ", damage " + tool.damage());
        }
    }
}
