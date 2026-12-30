package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.screen.ButtonHandler;
import net.reiga7953.crossforge2.api.screen.ScreenDef.PlacedStock;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 在庫の一覧。クライアントが送るのは押した場所の番号だけで、ページ、選んだ物、数は、画面を開いている人ごとにサーバーが持つ。
 *
 * @param first 1 つ目の値の番号
 */
record StockPart(PlacedStock def, int first, ScreenBackend backend, StackBackend stacks) {
    private static final int CELL_WIDTH = 18;
    /** 枠と、その下の数。 */
    private static final int CELL_HEIGHT = 27;
    private static final int ROW_HEIGHT = 18;
    private static final int BUTTON_HEIGHT = 16;
    static final int MAX_AMOUNT = 9999;
    private static final String NUMBER_KEY = "crossforge2.stock.number";
    private static final String PAGE_KEY = "crossforge2.stock.page";
    private static final String ORDER_KEY = "crossforge2.stock.order";
    /** 数を変えるボタン。負のものは数の左、残りは右に並べる。 */
    private static final int[] STEPS = {-64, -1, 1, 64};
    private static final int[] STEP_X = {0, 25, 81, 100};
    private static final int[] STEP_WIDTHS = {24, 18, 18, 24};
    private static final int ORDER_X = 126;
    private static final int SELECTED = 0xFFFFD75E;

    /** 初めの値の番号。このあとに、枠ごとのアイテムの番号と数が続く。 */
    private static final int PAGE = 0;
    private static final int PAGES = 1;
    /** このページの、選んだ枠の番号に 1 を足したもの。無ければ 0。 */
    private static final int CHOSEN = 2;
    private static final int ITEM = 3;
    private static final int COUNT = 4;
    private static final int AMOUNT = 5;
    private static final int CELLS = 6;

    /** 1 人が見ているもの。 */
    static final class View {
        private int page;
        /** 選んだ物。無ければ null。 */
        private Id item;
        private int amount = 1;
        /** この人に最後に送ったページの並び。 */
        private List<Id> shown = List.of();
    }

    /** 押せる範囲。処理は、押した人が見ているものから選ぶ。 */
    record Area(int x, int y, int width, int height, Function<View, ButtonHandler> handler) {
    }

    int x() {
        return def.x();
    }

    int y() {
        return def.y();
    }

    int width() {
        return def.columns() * CELL_WIDTH;
    }

    int height() {
        return def.rows() * CELL_HEIGHT + 2 * ROW_HEIGHT;
    }

    private int cells() {
        return def.columns() * def.rows();
    }

    /** 値の数。 */
    int size() {
        return CELLS + 2 * cells();
    }

    void read(CrossBlockEntity be, View view, long[] values) {
        Map<Id, Long> stock = def.stock().apply(be);
        List<Id> ids = List.copyOf(stock.keySet());
        int pages = Math.max(1, (ids.size() + cells() - 1) / cells());
        view.page = Math.max(0, Math.min(view.page, pages - 1));
        view.shown = ids.subList(view.page * cells(), Math.min(ids.size(), (view.page + 1) * cells()));
        if (view.item != null && !stock.containsKey(view.item)) {
            view.item = null;
        }
        values[first + PAGE] = view.page;
        values[first + PAGES] = pages;
        values[first + CHOSEN] = view.item == null ? 0 : view.shown.indexOf(view.item) + 1;
        values[first + ITEM] = view.item == null ? 0 : number(view.item);
        values[first + COUNT] = view.item == null ? 0 : stock.get(view.item);
        values[first + AMOUNT] = view.amount;
        for (int cell = 0; cell < view.shown.size(); cell++) {
            values[first + CELLS + 2 * cell] = number(view.shown.get(cell));
            values[first + CELLS + 2 * cell + 1] = stock.get(view.shown.get(cell));
        }
    }

    private int number(Id item) {
        return stacks.create(item, 1).map(backend::itemNumber).orElse(0);
    }

    /** 枠、ページの前と次、数を変えるボタン、頼むボタンの順。 */
    List<Area> areas() {
        List<Area> areas = new ArrayList<>();
        for (int cell = 0; cell < cells(); cell++) {
            int index = cell;
            areas.add(new Area(cellX(cell), cellY(cell), CELL_WIDTH, CELL_HEIGHT, view -> (be, player) -> {
                Id item = index < view.shown.size() ? view.shown.get(index) : null;
                // 登録に無い ID は、空の枠に見えている
                view.item = item == null || number(item) == 0 ? null : item;
            }));
        }
        areas.add(new Area(x(), pageY(), 18, BUTTON_HEIGHT, view -> (be, player) -> view.page--));
        areas.add(new Area(x() + 72, pageY(), 18, BUTTON_HEIGHT, view -> (be, player) -> view.page++));
        for (int i = 0; i < STEPS.length; i++) {
            int step = STEPS[i];
            areas.add(new Area(x() + STEP_X[i], amountY(), STEP_WIDTHS[i], BUTTON_HEIGHT, view -> (be, player) -> {
                // 初めの 1 個から 64 を足したら、65 ではなく 64 にする
                view.amount = view.amount == 1 && step > 1 ? step : Math.max(1, Math.min(view.amount + step, MAX_AMOUNT));
            }));
        }
        areas.add(new Area(x() + ORDER_X, amountY(), width() - ORDER_X, BUTTON_HEIGHT, view -> (be, player) -> order(be, player, view)));
        return areas;
    }

    /** 画面に出してから、物が無くなっているかもしれない。 */
    private void order(CrossBlockEntity be, CrossPlayer player, View view) {
        if (view.item != null && def.stock().apply(be).containsKey(view.item)) {
            def.handler().order(be, player, view.item, view.amount);
        }
    }

    private int cellX(int cell) {
        return x() + cell % def.columns() * CELL_WIDTH;
    }

    private int cellY(int cell) {
        return y() + cell / def.columns() * CELL_HEIGHT;
    }

    private int pageY() {
        return y() + def.rows() * CELL_HEIGHT + 1;
    }

    private int amountY() {
        return pageY() + ROW_HEIGHT;
    }

    void paint(ScreenPainter painter, ScreenView view) {
        long[] values = view.values();
        for (int cell = 0; cell < cells(); cell++) {
            int left = cellX(cell);
            int top = cellY(cell);
            int item = SimpleScreen.itemNumber(values[first + CELLS + 2 * cell]);
            SimpleScreen.paintSlot(painter, left + 1, top + 1, values[first + CHOSEN] == cell + 1 ? SELECTED
                    : SimpleScreen.isOver(view, left, top, CELL_WIDTH, CELL_HEIGHT) ? SimpleScreen.SLOT_HOVERED : SimpleScreen.SLOT);
            if (item != 0) {
                painter.item(item, left + 1, top + 1);
                text(painter, NUMBER_KEY, left + CELL_WIDTH / 2, top + 19, true, shortNumber(values[first + CELLS + 2 * cell + 1]));
            }
        }
        button(painter, view, 0, pageY(), 18, "<");
        text(painter, PAGE_KEY, x() + 45, SimpleScreen.textY(pageY(), BUTTON_HEIGHT), true,
                SimpleScreen.number(values[first + PAGE] + 1), SimpleScreen.number(values[first + PAGES]));
        button(painter, view, 72, pageY(), 18, ">");
        int item = SimpleScreen.itemNumber(values[first + ITEM]);
        if (item != 0) {
            painter.item(item, x() + 96, pageY());
            text(painter, NUMBER_KEY, x() + 115, SimpleScreen.textY(pageY(), BUTTON_HEIGHT), false, SimpleScreen.number(values[first + COUNT]));
        }
        for (int i = 0; i < STEPS.length; i++) {
            button(painter, view, STEP_X[i], amountY(), STEP_WIDTHS[i], (STEPS[i] > 0 ? "+" : "") + STEPS[i]);
        }
        text(painter, NUMBER_KEY, x() + 62, SimpleScreen.textY(amountY(), BUTTON_HEIGHT), true, SimpleScreen.number(values[first + AMOUNT]));
        SimpleScreen.paintButton(painter, view, x() + ORDER_X, amountY(), width() - ORDER_X, BUTTON_HEIGHT);
        text(painter, ORDER_KEY, x() + ORDER_X + (width() - ORDER_X) / 2, SimpleScreen.textY(amountY(), BUTTON_HEIGHT), true);
    }

    private void button(ScreenPainter painter, ScreenView view, int offset, int top, int width, String label) {
        SimpleScreen.paintButton(painter, view, x() + offset, top, width, BUTTON_HEIGHT);
        text(painter, NUMBER_KEY, x() + offset + width / 2, SimpleScreen.textY(top, BUTTON_HEIGHT), true, label);
    }

    private static void text(ScreenPainter painter, String key, int x, int y, boolean centered, String... args) {
        painter.text(new ScreenText(key, List.of(args)), x, y, SimpleScreen.TEXT, centered);
    }

    /** 枠の幅に収まる 3 文字まで。端数は切り捨てる。正しい数は、選ぶと出る。 */
    static String shortNumber(long count) {
        return count < 1000 ? String.valueOf(count) : count < 100_000 ? count / 1000 + "K"
                : count < 1_000_000 ? "." + count / 100_000 + "M" : Math.min(99, count / 1_000_000) + "M";
    }

    /** マウスの重なった物の番号。無ければ 0。 */
    int hovered(ScreenView view) {
        for (int cell = 0; cell < cells(); cell++) {
            if (SimpleScreen.isOver(view, cellX(cell), cellY(cell), CELL_WIDTH, CELL_HEIGHT)) {
                return SimpleScreen.itemNumber(view.values()[first + CELLS + 2 * cell]);
            }
        }
        return 0;
    }
}
