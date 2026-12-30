package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.FakeGame.FakeBlock;
import net.reiga7953.crossforge2.runtime.FakeGame.Player;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;
import net.reiga7953.crossforge2.spi.SlotPlace;
import net.reiga7953.crossforge2.spi.SlotPort;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static net.reiga7953.crossforge2.runtime.FakeGame.stack;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenTest {
    private static final BlockProperty<Boolean> ACTIVE = BlockProperty.bool("active");
    private static final BlockPosition POS = BlockPosition.of(0, 0, 0);
    /** 面はすべて閉じている。画面には関係ない。 */
    private static final SlotsDef SLOTS = SlotsDef.create("slots", 3).output(2).accept(0, id -> id.path().equals("iron"))
            .connect((be, side) -> PortMode.NONE);

    /** int に入らない量。 */
    private static final EnergyDef ENERGY = EnergyDef.create("energy", 5_000_000_000L);

    private static final TankDef TANK = TankDef.create("tank", 8000);

    private final FakeGame game = new FakeGame();
    private Handle<CrossBlock> block;
    private Handle<CrossBlockEntityType> type;
    private Handle<CrossScreen> screen;

    private CrossForgeRuntime runtime;

    private void register(ScreenDef def) {
        runtime = new CrossForgeRuntime(game, false);
        runtime.initialize("examplemod", "2.0", ctx -> {
            block = ctx.module(Registrar.class).block("machine", BlockDef.create(BlockMaterial.METAL).property(ACTIVE));
            type = ctx.module(BlockEntities.class).attach(block, BlockEntityDef.create().items(SLOTS).energy(ENERGY).tank(TANK));
            Screens screens = ctx.module(Screens.class);
            screen = screens.screen(type, def);
            assertEquals("CF2102", assertThrows(CrossForgeException.class, () -> screens.screen(type, def)).code());
            assertEquals("CF2106", assertThrows(CrossForgeException.class,
                    () -> screens.screen(new DeferredHandle<>(Id.of("examplemod", "missing")), def)).code());
        });
    }

    @Test
    void laysOutSlots() {
        register(ScreenDef.create(176, 166).playerInventory(8, 84).slot(SLOTS, 2, 100, 20).slots(SLOTS, 0, 1, 2, 8, 18));
        ScreenLayout layout = game.screens.get(block.id());
        List<SlotPlace> slots = layout.slots();
        assertEquals(39, slots.size());
        assertEquals(List.of(new SlotPlace("slots", 2, 100, 20), new SlotPlace("slots", 0, 8, 18), new SlotPlace("slots", 1, 8, 36)), slots.subList(0, 3));
        assertEquals(new SlotPlace(SlotPlace.PLAYER, 9, 8, 84), slots.get(3));
        assertEquals(new SlotPlace(SlotPlace.PLAYER, 35, 152, 120), slots.get(29));
        assertEquals(new SlotPlace(SlotPlace.PLAYER, 0, 8, 142), slots.get(30));
        assertEquals(new SlotPlace(SlotPlace.PLAYER, 8, 152, 142), slots.get(38));
        paintInside(layout);
    }

    private static void paintInside(ScreenLayout layout, long... values) {
        paint(layout, (x, y, width, height, argb) -> assertTrue(x >= 0 && y >= 0 && width > 0 && height > 0
                && x + width <= layout.width() && y + height <= layout.height() && argb >>> 24 == 0xFF, x + ", " + y + ", " + width + ", " + height),
                new ScreenView(values, 0, 0));
    }

    private interface Filler {
        void fill(int x, int y, int width, int height, int argb);
    }

    /** @return 描いた文字とアイテム。文字は "キー[引数] x,y" の形で、中央にそろえるものは最後に c が付く */
    private static List<String> paint(ScreenLayout layout, Filler filler, ScreenView view) {
        List<String> texts = new ArrayList<>();
        layout.paint(new ScreenPainter() {
            @Override
            public void fill(int x, int y, int width, int height, int argb) {
                filler.fill(x, y, width, height, argb);
            }

            @Override
            public void text(ScreenText text, int x, int y, int argb, boolean centered) {
                texts.add(text.key() + text.args() + " " + x + "," + y + (centered ? "c" : ""));
            }

            @Override
            public void item(int number, int x, int y) {
                texts.add("item " + number + " " + x + "," + y);
            }
        }, view);
        return texts;
    }

    /** 矢印の、塗られた列の数。 */
    private static int filled(ScreenLayout layout, long value, long max) {
        int[] columns = {0};
        // 枠の無い画面で、幅 1 で白いのは矢印だけ
        paint(layout, (x, y, width, height, argb) -> columns[0] += width == 1 && argb == 0xFFFFFFFF ? 1 : 0, new ScreenView(new long[] {value, max}, 0, 0));
        return columns[0];
    }

    @Test
    void paintsArrows() {
        register(ScreenDef.create(22, 15).arrow(0, 0, be -> 0, be -> 0));
        ScreenLayout layout = game.screens.get(block.id());
        assertEquals(2, layout.values());
        paintInside(layout, 1, 2);
        assertEquals(0, filled(layout, 0, 10));
        assertEquals(11, filled(layout, 5, 10));
        assertEquals(21, filled(layout, 999, 1000), "満ちるまでは、先を残す");
        assertEquals(22, filled(layout, 10, 10));
        assertEquals(22, filled(layout, 20, 10));
        assertEquals(0, filled(layout, 5, 0), "最大値が 0");
        assertEquals(0, filled(layout, -5, 10));
        assertEquals(0, filled(layout, 5, -10));
        assertEquals(11, filled(layout, Long.MAX_VALUE / 2, Long.MAX_VALUE), "掛け算であふれない");
    }

    @Test
    void paintsEnergyBars() {
        register(ScreenDef.create(18, 62).energyBar(1, 1, ENERGY));
        ScreenLayout layout = game.screens.get(block.id());
        assertEquals(1, layout.values());
        paintInside(layout, 2_500_000_000L);
        assertEquals("", energyFill(layout, 0));
        assertEquals("1,31 16x30", energyFill(layout, 2_500_000_000L), "下半分");
        assertEquals("1,46 16x15", energyFill(layout, 1_250_000_000L));
        assertEquals("1,2 16x59", energyFill(layout, 4_999_999_999L), "満ちるまでは、上を残す");
        assertEquals("1,1 16x60", energyFill(layout, 5_000_000_000L));
        assertEquals("1,1 16x60", energyFill(layout, 6_000_000_000L));
        assertEquals("", energyFill(layout, -1));

        assertEquals(Optional.of(new ScreenText("crossforge2.energy", List.of("2,500,000,000", "5,000,000,000"))), layout.tooltip(new ScreenView(new long[] {2_500_000_000L}, 1, 1)));
        assertEquals(Optional.of(new ScreenText("crossforge2.energy", List.of("0", "5,000,000,000"))), layout.tooltip(new ScreenView(new long[1], 16, 60)));
        for (int[] outside : new int[][] {{0, 1}, {1, 0}, {17, 1}, {1, 61}}) {
            assertEquals(Optional.empty(), layout.tooltip(new ScreenView(new long[1], outside[0], outside[1])));
        }
    }

    /** 棒の、塗られた四角の位置と大きさ。 */
    private static String energyFill(ScreenLayout layout, long stored) {
        List<String> filled = new ArrayList<>();
        paint(layout, (x, y, width, height, argb) -> {
            if (argb == 0xFFFF6A3D) {
                filled.add(x + "," + y + " " + width + "x" + height);
            }
        }, new ScreenView(new long[] {stored}, 0, 0));
        return String.join(" ", filled);
    }

    @Test
    void paintsTanks() {
        register(ScreenDef.create(18, 62).tank(1, 1, TANK));
        ScreenLayout layout = game.screens.get(block.id());
        assertEquals(2, layout.values());
        String[][] cases = {{"0", "0", "", "empty"}, {"1", "4000", "1,31 16x30 3F76E4", "water"}, {"2", "8000", "1,1 16x60 E2661A", "lava"},
                {"3", "0", "", "empty"}, {"-1", "0", "", "empty"}};
        for (String[] one : cases) {
            ScreenView view = new ScreenView(new long[] {Long.parseLong(one[0]), Long.parseLong(one[1])}, 1, 1);
            List<String> filled = new ArrayList<>();
            paint(layout, (x, y, width, height, argb) -> {
                if (argb == 0xFF3F76E4 || argb == 0xFFE2661A) {
                    filled.add(x + "," + y + " " + width + "x" + height + " " + Integer.toHexString(argb & 0xFFFFFF).toUpperCase());
                }
            }, view);
            assertEquals(one[2], String.join(" ", filled));
            assertEquals(Optional.of(new ScreenText("crossforge2.tank." + one[3], List.of(String.format("%,d", Long.parseLong(one[1])), "8,000"))), layout.tooltip(view));
        }
        FakeBlock placed = game.place(block, POS);
        assertArrayEquals(new long[] {0, 0}, ((BlockEntityInstance) placed.core).read(((SimpleScreen) screen.get()).values));
        type.get().at(game.world, POS).get().tank(TANK).fill(Id.of("minecraft", "lava"), 5);
        assertArrayEquals(new long[] {2, 5}, ((BlockEntityInstance) placed.core).read(((SimpleScreen) screen.get()).values));
    }

    @Test
    void paintsTextsAndButtons() {
        register(ScreenDef.create(100, 60).text(5, 6, "a", List.of(be -> 1234567, be -> -8)).choice(5, 16, List.of("off", "on"), be -> 1)
                .button(10, 30, 40, 13, List.of("push"), be -> 0, (be, player) -> { }).tooltip(5, 6, 10, 10, "why", List.of(be -> 9000)));
        ScreenLayout layout = game.screens.get(block.id());
        long[] values = {0, 1234567, -8, 1, 0, 9000};
        assertEquals(values.length, layout.values());
        paintInside(layout, values);
        assertEquals(List.of("a[1,234,567, -8] 5,6", "on[] 5,16", "push[] 30,33c"), paint(layout, (x, y, width, height, argb) -> { }, new ScreenView(values, 0, 0)));
        for (long outside : new long[] {-1, 2, Long.MAX_VALUE}) {
            values[3] = outside;
            values[4] = outside;
            assertEquals(1, paint(layout, (x, y, width, height, argb) -> { }, new ScreenView(values, 0, 0)).size(), "範囲の外なら、文字を出さない");
        }
        assertEquals(Optional.of(new ScreenText("why", List.of("9,000"))), layout.tooltip(new ScreenView(values, 14, 15)));
        assertEquals(Optional.empty(), layout.tooltip(new ScreenView(values, 15, 15)));
    }

    // ---- ボタン

    private final List<String> pressed = new ArrayList<>();

    private Player openButtons() {
        register(ScreenDef.create(100, 60).button(10, 30, 40, 12, List.of("a"), be -> 0, (be, player) -> pressed.add("a " + be.position() + " " + player.name()))
                .button(50, 30, 40, 12, List.of("b"), be -> 0, (be, player) -> pressed.add("b")));
        game.place(block, POS);
        Player player = new Player(game.world, POS.center());
        screen.get().open(player, POS);
        player.number = 7;
        game.side = Side.CLIENT;
        return player;
    }

    private void press(Player player, int number, int button) {
        // 正しいクライアントが送るものの、最後にある 2 つの番号だけを書き換える
        game.screens.get(block.id()).click(0, new ScreenView(new long[2], 10, 30));
        byte[] sent = game.sentToServer.remove(0);
        ByteBuffer.wrap(sent).putInt(sent.length - 8, number).putInt(sent.length - 4, button);
        runtime.receiveFromClient(sent, player, game.world);
    }

    @Test
    void sendsThePressedButton() {
        Player player = openButtons();
        ScreenLayout layout = game.screens.get(block.id());
        for (int[] outside : new int[][] {{9, 30}, {10, 29}, {90, 30}, {10, 42}}) {
            assertFalse(layout.click(7, new ScreenView(new long[2], outside[0], outside[1])));
        }
        assertTrue(game.sentToServer.isEmpty());
        assertTrue(layout.click(7, new ScreenView(new long[2], 49, 41)) && layout.click(7, new ScreenView(new long[2], 50, 30)));
        game.sentToServer.forEach(data -> runtime.receiveFromClient(data, player, game.world));
        assertEquals(List.of("a " + POS + " player", "b"), pressed);
    }

    @Test
    void ignoresButtonsThatCannotBePressed() {
        Player player = openButtons();
        press(player, 7, 1);
        assertEquals(List.of("b"), pressed);
        for (int[] bad : new int[][] {{8, 1}, {7, 2}, {7, -1}, {7, Integer.MAX_VALUE}, {7, Integer.MIN_VALUE}, {-1, 0}}) {
            press(player, bad[0], bad[1]);
        }
        player.position = Position.of(0.5, 8.6, 0.5);
        press(player, 7, 1);
        player.position = POS.center();
        player.spectator = true;
        press(player, 7, 1);
        player.spectator = false;
        player.world = game.new World();
        press(player, 7, 1);
        player.world = game.world;
        FakeBlock placed = game.blocks.remove(POS);
        press(player, 7, 1);
        game.blocks.put(POS, placed);
        assertEquals(List.of("b"), pressed);
        press(player, 7, 1);
        assertEquals(List.of("b", "b"), pressed);
        game.opened.closed();
        press(player, 7, 1);
        assertEquals(List.of("b", "b"), pressed, "閉じたあと");
        assertEquals(List.of(), game.warnings, "正常でも起きるので、警告しない");
    }

    @Test
    void limitsThePressesPerTick() {
        Player player = openButtons();
        for (int tick = 1; tick <= 3; tick++) {
            for (int i = 0; i < 100; i++) {
                press(player, 7, 1);
            }
            assertEquals(tick * SimpleScreenSession.MAX_PRESSES, pressed.size());
            game.opened.serverTick(player, 7);
        }
    }

    // ---- 見本の枠

    private Optional<Id> shown = Optional.empty();

    /** ボタンを挟んで、見本の枠を 31 個並べる。番号はボタンが先。 */
    private Player openSamples() {
        ScreenDef def = ScreenDef.create(180, 90);
        for (int index = 0; index < 31; index++) {
            int number = index;
            def.sample(1 + index % 10 * 18, 1 + index / 10 * 18, be -> number == 0 ? shown : Optional.of(Id.of("test", number == 1 ? "missing" : "gold")),
                    (be, player, item) -> pressed.add(number + " " + be.position() + " " + player.name() + " " + item.map(Id::toString).orElse("empty")));
            if (index == 15) {
                def.button(100, 70, 20, 12, List.of("a"), be -> 0, (be, player) -> pressed.add("button"));
            }
        }
        register(def);
        game.place(block, POS);
        Player player = new Player(game.world, POS.center());
        screen.get().open(player, POS);
        player.number = 7;
        game.shownNumber = 7;
        game.shown = new long[32];
        return player;
    }

    @Test
    void setsSamplesToTheCarriedItem() {
        Player player = openSamples();
        game.side = Side.CLIENT;
        ScreenLayout layout = game.screens.get(block.id());
        ScreenView view = new ScreenView(new long[32], 0, 0);
        assertTrue(layout.click(7, view) && layout.click(7, view));
        assertTrue(layout.click(7, new ScreenView(new long[32], 18, 0)));
        assertTrue(layout.click(7, new ScreenView(new long[32], 0, 71)) && layout.click(7, new ScreenView(new long[32], 100, 70)));
        assertFalse(layout.click(7, new ScreenView(new long[32], 18, 72)), "枠の外");
        assertEquals(5, game.sentToServer.size());
        // 1 tick に処理する数の上限があるので、間に tick を挟む。カーソルは、届いたときのものを使う
        for (byte[] data : game.sentToServer) {
            player.carried = pressed.isEmpty() ? stack("iron", 5) : stack("air", 0);
            runtime.receiveFromClient(data, player, game.world);
            assertEquals(pressed.size() == 1 ? "5 iron" : "-", player.carried.toString(), "減らない");
            game.opened.serverTick(player, 7);
        }
        assertEquals(List.of("0 " + POS + " player test:iron", "0 " + POS + " player empty", "1 " + POS + " player empty",
                "30 " + POS + " player empty", "button"), pressed);
        assertEquals(List.of(), layout.slots(), "ゲームの枠としては足さない");
        pressed.clear();
        game.sentToServer.clear();
        press(player, 7, 32);
        assertEquals(List.of(), pressed, "ボタンと見本の枠を合わせた数より大きい番号");
        press(player, 7, 31);
        assertEquals(List.of("30 " + POS + " player empty"), pressed);
    }

    @Test
    void paintsSamples() {
        Player player = openSamples();
        ScreenLayout layout = game.screens.get(block.id());
        shown = Optional.of(Id.of("test", "iron"));
        game.opened.serverTick(player, 7);
        receive(player);
        assertEquals(1, game.shown[1]);
        assertEquals(0, game.shown[2], "登録に無い ID");
        List<String> painted = paint(layout, (x, y, width, height, argb) -> { }, new ScreenView(game.shown, 0, 0));
        assertEquals("item 1 1,1", painted.get(1));
        assertEquals("item 2 37,1", painted.get(2));
        assertEquals(1, layout.hoveredItem(new ScreenView(game.shown, 17, 17)));
        assertEquals(0, layout.hoveredItem(new ScreenView(game.shown, 18, 17)), "空の枠");
        assertEquals(0, layout.hoveredItem(new ScreenView(game.shown, 100, 85)));
        for (long bad : new long[] {-1, Long.MIN_VALUE, 1L << 32 | 1, Integer.MAX_VALUE + 1L}) {
            game.shown[1] = bad;
            assertEquals("item 2 37,1", paint(layout, (x, y, width, height, argb) -> { }, new ScreenView(game.shown, 0, 0)).get(1));
            assertEquals(0, layout.hoveredItem(new ScreenView(game.shown, 1, 1)));
        }
        shown = Optional.empty();
        game.opened.serverTick(player, 7);
        receive(player);
        assertEquals(0, game.shown[1]);
    }

    // ---- 在庫の一覧

    private final Map<Id, Long> stock = new LinkedHashMap<>();
    /** 格子の左上から、ページの前、次、数の -64、-1、+1、+64、頼むボタンの、順に 1 つずつの場所。 */
    private static final int PREVIOUS = 9;
    private static final int NEXT = 10;
    private static final int MINUS_64 = 11;
    private static final int MINUS = 12;
    private static final int PLUS = 13;
    private static final int PLUS_64 = 14;
    private static final int ORDER = 15;
    /** 値の番号。矢印の 2 つのあとに続く。 */
    private static final int PAGE = 2;
    private static final int CHOSEN = 4;
    private static final int COUNT = 6;
    private static final int AMOUNT = 7;

    private Player openStock() {
        if (screen == null) {
            register(ScreenDef.create(176, 80).arrow(0, 0, be -> 3, be -> 4)
                    .stock(7, 16, 9, 1, be -> stock, (be, player, item, count) -> pressed.add(player.name() + " " + item + " " + count + " " + be.position())));
            game.place(block, POS);
        }
        Player player = new Player(game.world, POS.center());
        screen.get().open(player, POS);
        player.number = 7;
        game.opened.serverTick(player, 7);
        return player;
    }

    /** tick を挟んで 1 回押し、そのあとに送られるはずの値を返す。 */
    private long[] pressStock(Player player, int... buttons) {
        for (int button : buttons) {
            ((SimpleScreenSession) game.opened).press(player, button);
            game.opened.serverTick(player, 7);
        }
        game.shownNumber = 7;
        game.shown = new long[8 + 2 * 9];
        game.sent.forEach(message -> runtime.receiveFromServer(message, player, game.world));
        return game.shown;
    }

    @Test
    void ordersFromTheStock() {
        stock.put(Id.of("test", "iron"), 12_345L);
        stock.put(Id.of("test", "missing"), 5L);
        for (int i = 0; i < 9; i++) {
            stock.put(Id.of("test", "missing" + i), 1L);
        }
        stock.put(Id.of("test", "gold"), 0L);
        Player player = openStock();
        long[] values = pressStock(player, ORDER);
        assertArrayEquals(new long[] {3, 4, 0, 2, 0, 0, 0, 1, 1, 12_345, 0, 5}, Arrays.copyOf(values, 12));
        pressStock(player, 1, ORDER);
        assertEquals(List.of(), pressed, "選んでいないか、登録に無い物");
        values = pressStock(player, 0, PLUS_64, PLUS, MINUS, PLUS_64, MINUS_64, PLUS, ORDER);
        assertEquals(List.of("player test:iron 65 " + POS), pressed);
        assertEquals("1 12345 65", values[CHOSEN] + " " + values[COUNT] + " " + values[AMOUNT]);

        values = pressStock(player, NEXT, NEXT);
        assertEquals("1 0", values[PAGE] + " " + values[CHOSEN], "選んだ物は、違うページにある");
        values = pressStock(player, 2, ORDER);
        assertEquals("player test:gold 65 " + POS, pressed.get(1), "0 個の物も頼める");
        assertEquals("3 0", values[CHOSEN] + " " + values[COUNT]);
        // 一覧から消えた物は頼めない。見ているページも、あるところまで戻る
        stock.remove(Id.of("test", "gold"));
        ((SimpleScreenSession) game.opened).press(player, ORDER);
        stock.keySet().removeIf(id -> !id.path().equals("iron"));
        values = pressStock(player, ORDER, PREVIOUS, MINUS_64);
        assertEquals(2, pressed.size());
        assertEquals("0 0 1", values[PAGE] + " " + values[CHOSEN] + " " + values[AMOUNT]);
        for (int i = 0; i < 200; i++) {
            values = pressStock(player, PLUS_64);
        }
        assertEquals(StockPart.MAX_AMOUNT, values[AMOUNT]);
        pressStock(player, ORDER + 1, -1, Integer.MIN_VALUE);
        assertEquals(2, pressed.size());
    }

    @Test
    void stockIsSeparateForEachViewer() {
        stock.put(Id.of("test", "iron"), 1L);
        Player first = openStock();
        ScreenSession firstScreen = game.opened;
        pressStock(first, 0, PLUS);
        game.sent.clear();
        long[] second = pressStock(openStock());
        assertEquals("0 1", second[CHOSEN] + " " + second[AMOUNT]);
        game.opened = firstScreen;
        pressStock(first, ORDER);
        assertEquals(List.of("player test:iron 2 " + POS), pressed);
    }

    @Test
    void paintsTheStock() {
        stock.put(Id.of("test", "iron"), 12_345L);
        stock.put(Id.of("test", "gold"), 0L);
        long[] values = pressStock(openStock(), 0);
        ScreenLayout layout = game.screens.get(block.id());
        paintInside(layout, values);
        List<String> painted = paint(layout, (x, y, width, height, argb) -> { }, new ScreenView(values, 0, 0));
        assertEquals(List.of("item 1 8,17", "crossforge2.stock.number[12K] 16,35c", "item 2 26,17", "crossforge2.stock.number[0] 34,35c"), painted.subList(0, 4));
        assertTrue(painted.containsAll(List.of("crossforge2.stock.page[1, 1] 52,48c", "item 1 103,44", "crossforge2.stock.number[12,345] 122,48")), painted.toString());
        assertEquals(1, layout.hoveredItem(new ScreenView(values, 7, 16)));
        assertEquals(2, layout.hoveredItem(new ScreenView(values, 42, 42)));
        assertEquals(0, layout.hoveredItem(new ScreenView(values, 43, 16)));
        // 頼むボタンが、いちばん後ろの番号
        game.side = Side.CLIENT;
        assertTrue(layout.click(7, new ScreenView(values, 168, 77)));
        assertEquals(ORDER, ByteBuffer.wrap(game.sentToServer.get(0)).getInt(game.sentToServer.get(0).length - 4));
        assertEquals(List.of("999", "1K", "99K", ".1M", ".9M", "1M", "99M"), java.util.stream.LongStream.of(999, 1000, 99_999, 100_000, 999_999, 1_000_000, Long.MAX_VALUE)
                .mapToObj(StockPart::shortNumber).toList());
    }

    @Test
    void sendsStoredEnergy() {
        register(ScreenDef.create(176, 166).energyBar(8, 17, ENERGY).arrow(79, 34, be -> 3, be -> 4));
        FakeBlock placed = game.place(block, POS);
        Player player = new Player(game.world, POS.center());
        screen.get().open(player, POS);
        game.shownNumber = 7;
        game.shown = new long[3];
        assertEquals(4_000_000_000L, ((BlockEntityInstance) placed.core).energy(ENERGY).insert(4_000_000_000L, false));
        game.opened.serverTick(player, 7);
        receive(player);
        assertArrayEquals(new long[] {3, 4, 4_000_000_000L}, game.shown);
        game.opened.serverTick(player, 7);
        assertTrue(game.sent.isEmpty(), "変わっていない");
    }

    @Test
    void sendsOnlyChangedValues() {
        long[] progress = {5_000_000_000L, 10};
        register(ScreenDef.create(176, 166).arrow(0, 0, be -> progress[0], be -> progress[1]).arrow(0, 20, be -> 3, be -> 4));
        FakeBlock placed = game.place(block, POS);
        Player player = new Player(game.world, POS.center());
        screen.get().open(player, POS);
        game.shownNumber = 7;
        game.shown = new long[4];

        game.opened.serverTick(player, 7);
        receive(player);
        assertArrayEquals(new long[] {5_000_000_000L, 10, 3, 4}, game.shown);
        game.opened.serverTick(player, 7);
        assertTrue(game.sent.isEmpty(), "変わっていない");

        progress[1] = 20;
        game.shown = new long[4];
        game.opened.serverTick(player, 7);
        byte[] message = game.sent.get(0);
        receive(player);
        assertArrayEquals(new long[] {0, 20, 0, 0}, game.shown);

        game.shown = new long[4];
        game.shownNumber = 8;
        runtime.receiveFromServer(message, player, game.world);
        assertArrayEquals(new long[4], game.shown, "番号の違う画面");
        game.shownNumber = 7;
        game.shown = new long[1];
        runtime.receiveFromServer(message, player, game.world);
        assertArrayEquals(new long[1], game.shown, "画面に無い値");
        game.shown = new long[4];
        runtime.receiveFromServer(Arrays.copyOf(message, message.length - 1), player, game.world);
        runtime.receiveFromClient(message, player, game.world);
        assertArrayEquals(new long[4], game.shown, "途中で切れたものと、クライアントから届いたもの");

        placed.core.unloaded();
        progress[0] = 0;
        game.opened.serverTick(player, 7);
        assertTrue(game.sent.isEmpty(), "外れたあとは、値を読まない");
    }

    private void receive(Player player) {
        assertEquals(1, game.sent.size());
        runtime.receiveFromServer(game.sent.remove(0), player, game.world);
    }

    @Test
    void rejectsBadLayouts() {
        for (ScreenDef bad : List.of(
                ScreenDef.create(176, 166).slot(SlotsDef.create("slots", 3), 0, 8, 18),
                ScreenDef.create(176, 166).slot(SLOTS, 3, 8, 18),
                ScreenDef.create(176, 166).slot(SLOTS, -1, 8, 18),
                ScreenDef.create(176, 166).slot(SLOTS, 0, 8, 18).slot(SLOTS, 0, 40, 18),
                ScreenDef.create(176, 166).playerInventory(8, 84).playerInventory(8, 8),
                ScreenDef.create(176, 166).slot(SLOTS, 0, 0, 18),
                ScreenDef.create(176, 166).slot(SLOTS, 0, 160, 18),
                ScreenDef.create(176, 166).slot(SLOTS, 0, 8, 150),
                ScreenDef.create(176, 166).arrow(-1, 0, be -> 0, be -> 0),
                ScreenDef.create(176, 166).arrow(155, 0, be -> 0, be -> 0),
                ScreenDef.create(176, 166).arrow(0, 152, be -> 0, be -> 0),
                ScreenDef.create(176, 166).energyBar(8, 17, EnergyDef.create("energy", 5_000_000_000L)),
                ScreenDef.create(176, 166).energyBar(0, 17, ENERGY),
                ScreenDef.create(176, 166).energyBar(8, 0, ENERGY),
                ScreenDef.create(176, 166).energyBar(160, 17, ENERGY),
                ScreenDef.create(176, 166).energyBar(8, 106, ENERGY),
                ScreenDef.create(176, 166).tank(8, 17, TankDef.create("tank", 8000)),
                ScreenDef.create(176, 166).tank(0, 17, TANK),
                ScreenDef.create(176, 166).tank(8, 106, TANK),
                ScreenDef.create(176, 166).text(176, 0, "a", List.of()),
                ScreenDef.create(176, 166).choice(0, -1, List.of("a"), be -> 0),
                ScreenDef.create(176, 166).button(0, 0, 0, 10, List.of("a"), be -> 0, (be, player) -> { }),
                ScreenDef.create(176, 166).button(157, 0, 20, 10, List.of("a"), be -> 0, (be, player) -> { }),
                ScreenDef.create(176, 166).button(Integer.MAX_VALUE, 0, 20, 10, List.of("a"), be -> 0, (be, player) -> { }),
                ScreenDef.create(176, 166).sample(0, 1, be -> Optional.empty(), (be, player, item) -> { }),
                ScreenDef.create(176, 166).sample(1, 150, be -> Optional.empty(), (be, player, item) -> { }),
                ScreenDef.create(176, 166).stock(15, 0, 9, 1, be -> Map.of(), (be, player, item, count) -> { }),
                ScreenDef.create(176, 166).stock(0, 104, 9, 1, be -> Map.of(), (be, player, item, count) -> { }),
                ScreenDef.create(176, 166).tooltip(0, 160, 10, 7, "a", List.of()))) {
            assertEquals("CF2106", assertThrows(CrossForgeException.class, () -> register(bad)).code());
        }
        assertThrows(IllegalArgumentException.class, () -> ScreenDef.create(300, 200).stock(0, 0, 8, 1, be -> Map.of(), (be, player, item, count) -> { }));
        assertThrows(IllegalStateException.class, () -> ScreenDef.create(300, 200).stock(0, 0, 9, 1, be -> Map.of(), (be, player, item, count) -> { })
                .stock(0, 80, 9, 1, be -> Map.of(), (be, player, item, count) -> { }));
        assertThrows(IllegalArgumentException.class, () -> ScreenDef.create(321, 100));
        assertThrows(IllegalArgumentException.class, () -> ScreenDef.create(100, 289));
        assertThrows(IllegalArgumentException.class, () -> ScreenDef.create(100, 100).slots(SLOTS, 0, 0, 1, 8, 8));
    }

    @Test
    void opensAndCloses() {
        register(ScreenDef.create(176, 166).slots(SLOTS, 0, 3, 1, 8, 18));
        FakeBlock placed = game.place(block, POS);
        Player player = new Player(game.world, Position.of(0.5, 8.5, 0.5));
        assertTrue(screen.get().open(player, POS), "中心からちょうど 8 ブロック");
        assertTrue(game.opened.canStay(player));

        player.position = Position.of(0.5, 8.6, 0.5);
        assertFalse(game.opened.canStay(player), "離れた");
        assertFalse(screen.get().open(player, POS));
        player.position = POS.center();
        player.spectator = true;
        assertFalse(game.opened.canStay(player), "観戦モード");
        player.spectator = false;
        player.world = game.new World();
        assertFalse(game.opened.canStay(player), "別のワールド");
        player.world = game.world;
        assertTrue(game.opened.canStay(player));

        game.world.client = true;
        assertFalse(screen.get().open(player, POS), "クライアント側");
        game.world.client = false;
        assertFalse(screen.get().open(player, BlockPosition.of(1, 0, 0)), "ブロックが無い");
        game.place(block, POS);
        assertFalse(game.opened.canStay(player), "壊して置き直した、別のブロックエンティティ");
        game.blocks.put(POS, placed);
        placed.core.unloaded();
        assertFalse(game.opened.canStay(player), "外れた");
    }

    @Test
    void playersTakeFromAnySlotAndPutIntoNormalOnes() {
        register(ScreenDef.create(176, 166).slots(SLOTS, 0, 3, 1, 8, 18));
        FakeBlock placed = game.place(block, POS);
        screen.get().open(new Player(game.world, POS.center()), POS);
        SlotPort slots = game.opened.storage("slots");
        assertEquals(64, slots.limit(0, stack("iron", 1)));
        assertEquals(0, slots.limit(0, stack("gold", 1)));
        assertEquals(0, slots.limit(2, stack("iron", 1)));
        assertEquals(5, slots.insert(0, stack("iron", 5), false));
        assertEquals(2, slots.extract(0, 2, false), "output でない枠からも取り出せる");

        // メニューは、output の枠から半分を取ったときも、残りを書き戻す
        int changes = placed.changes;
        game.opened.write("slots", 2, stack("plate", 3));
        assertEquals("3 plate", slots.get(2).toString());
        assertEquals(changes + 1, placed.changes);

        assertEquals("[3 iron, 3 plate]", placed.core.removed().toString());
        game.opened.write("slots", 1, stack("iron", 1));
        assertTrue(slots.get(1).isEmpty());
        assertEquals(0, slots.limit(0, stack("iron", 1)), "壊れたあとに置くと消えてしまう");
    }

    @Test
    void openScreensKeepTheBlockFromBeingReplaced() {
        register(ScreenDef.create(176, 166).slots(SLOTS, 0, 3, 1, 8, 18));
        game.place(block, POS);
        Player player = new Player(game.world, POS.center());
        screen.get().open(player, POS);
        ScreenSession first = game.opened;
        screen.get().open(player, POS);
        assertFalse(replace());
        first.closed();
        first.closed();
        assertFalse(replace(), "もう 1 人が開いている");
        game.opened.closed();
        game.refusesScreens = true;
        assertFalse(screen.get().open(player, POS));
        assertTrue(replace(), "開けなかった画面は数えない");
    }

    private boolean replace() {
        return type.get().at(game.world, POS).get().replaceBlock(block.get().defaultState().with(ACTIVE, true));
    }
}
