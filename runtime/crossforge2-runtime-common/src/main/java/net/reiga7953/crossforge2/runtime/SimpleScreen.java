package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.network.MessageToClient;
import net.reiga7953.crossforge2.api.network.MessageToServer;
import net.reiga7953.crossforge2.api.screen.ButtonHandler;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.ScreenDef.PlacedButton;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenPainter;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;
import net.reiga7953.crossforge2.spi.SlotPlace;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

/** 登録済みの画面。MOD から見た窓口と、backend に渡す配置を兼ねる。 */
final class SimpleScreen implements CrossScreen, ScreenLayout {
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int SHADOW = 0xFF555555;
    static final int SLOT = 0xFF8B8B8B;
    /** ゲームが、マウスの重なった枠を明るくしたときの色。 */
    static final int SLOT_HOVERED = 0xFFC5C5C5;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int ARROW_WIDTH = 22;
    private static final int ARROW_HEIGHT = 15;
    /** 矢印の、三角の部分の幅。 */
    private static final int ARROW_HEAD = 8;
    private static final int BAR_WIDTH = 16;
    private static final int BAR_HEIGHT = 60;
    private static final int ENERGY = 0xFFFF6A3D;
    /** 空のタンクの説明の翻訳キー。前提MODの assets/crossforge2/lang にある。 */
    private static final String EMPTY_TANK_KEY = "crossforge2.tank.empty";
    private static final String ENERGY_KEY = "crossforge2.energy";
    /** バニラの題名と同じ色。 */
    static final int TEXT = 0xFF404040;
    private static final int BUTTON_HOVERED = 0xFFA0A0C0;

    final BlockEntityType owner;
    final ScreenBackend backend;
    private final StackBackend stacks;
    final MessageToClient<ScreenValues> channel;
    private final MessageToServer<ScreenButton> buttonChannel;
    /** 押せる範囲。ボタン、見本の枠の順。番号は、サーバーに送るものと同じ。在庫の一覧の範囲は、このあとに続く。 */
    final List<PlacedButton> buttons;
    /** 値を読む関数。サーバーでだけ呼ぶ。番号は、クライアントに届く値と同じ。在庫の一覧の値は、このあとに続く。 */
    final List<ToLongFunction<CrossBlockEntity>> values = new ArrayList<>();
    /** 値を表す部品。届いた値から描く。 */
    private final List<BiConsumer<ScreenPainter, ScreenView>> parts = new ArrayList<>();
    /** マウスを重ねると説明を出す部品。重なっていなければ null を返す。 */
    private final List<Function<ScreenView, ScreenText>> tooltips = new ArrayList<>();
    /** 見本の枠。マウスが重なっているもののアイテムの番号を返す。重なっていないか、空なら 0。 */
    private final List<ToIntFunction<ScreenView>> samples = new ArrayList<>();
    private final int width;
    private final int height;
    private final List<SlotPlace> slots;
    /** 在庫の一覧。無ければ null。 */
    final StockPart stock;
    private final List<StockPart.Area> stockAreas;

    SimpleScreen(BlockEntityType owner, ScreenDef def, ScreenBackend backend, StackBackend stacks, MessageToClient<ScreenValues> channel,
            MessageToServer<ScreenButton> buttonChannel) {
        this.owner = owner;
        this.backend = backend;
        this.stacks = stacks;
        this.channel = channel;
        this.buttonChannel = buttonChannel;
        this.buttons = new ArrayList<>(def.placedButtons());
        this.width = def.width();
        this.height = def.height();
        List<SlotPlace> storage = new ArrayList<>();
        List<SlotPlace> player = new ArrayList<>();
        Set<String> placed = new HashSet<>();
        for (ScreenDef.PlacedSlot slot : def.placedSlots()) {
            boolean isPlayer = slot.slots() == null;
            String name = isPlayer ? SlotPlace.PLAYER : slot.slots().name();
            String what = isPlayer ? "プレイヤーの持ち物" : "インベントリ '" + name + "'";
            if (!isPlayer && owner.def.itemSlots().stream().noneMatch(declared -> declared == slot.slots())) {
                throw invalid(what + "は、ブロックエンティティの定義にありません", "BlockEntityDef.items に渡したものと同じ実体を置きます");
            }
            if (!isPlayer && (slot.index() < 0 || slot.index() >= slot.slots().size())) {
                throw invalid(what + "に、枠 " + slot.index() + " はありません", "枠は 0 から " + (slot.slots().size() - 1) + " の番号で指定します");
            }
            if (!placed.add(name + " " + slot.index())) {
                throw invalid(what + "の枠 " + slot.index() + " を 2 回置いています", "1 つの枠は 1 回だけ置きます");
            }
            // 枠の縁を含めた 18 × 18 が画面に収まるか
            if (slot.x() < 1 || slot.y() < 1 || slot.x() > width - 17 || slot.y() > height - 17) {
                throw invalid(what + "の枠 " + slot.index() + " が画面からはみ出しています: " + slot.x() + ", " + slot.y(),
                        "画面の大きさは " + width + " × " + height + " で、枠 1 つに縁を含めて 18 × 18 が要ります");
            }
            (isPlayer ? player : storage).add(new SlotPlace(name, slot.index(), slot.x(), slot.y()));
        }
        storage.addAll(player);
        this.slots = List.copyOf(storage);
        for (ScreenDef.PlacedArrow arrow : def.placedArrows()) {
            if (arrow.x() < 0 || arrow.y() < 0 || arrow.x() > width - ARROW_WIDTH || arrow.y() > height - ARROW_HEIGHT) {
                throw invalid("矢印が画面からはみ出しています: " + arrow.x() + ", " + arrow.y(),
                        "画面の大きさは " + width + " × " + height + " で、矢印は " + ARROW_WIDTH + " × " + ARROW_HEIGHT + " です");
            }
            int first = add(List.of(arrow.value(), arrow.max()));
            parts.add((painter, view) -> paintArrow(painter, arrow.x(), arrow.y(), view.values()[first], view.values()[first + 1]));
        }
        def.placedEnergyBars().forEach(this::addEnergyBar);
        def.placedTanks().forEach(this::addTank);
        for (ScreenDef.PlacedText text : def.placedTexts()) {
            requireInside("文字 " + text.keys(), text.x(), text.y(), 1, 1);
            int index = add(List.of(text.index()));
            int args = add(text.args());
            parts.add((painter, view) -> paintText(painter, text.keys(), view.values()[index], arguments(view, args, text.args().size()), text.x(), text.y(), false));
        }
        def.placedButtons().forEach(this::addButton);
        def.placedSamples().forEach(this::addSample);
        for (ScreenDef.PlacedTooltip area : def.placedTooltips()) {
            requireInside("説明 " + area.key() + " の範囲", area.x(), area.y(), area.width(), area.height());
            int args = add(area.args());
            tooltips.add(view -> isOver(view, area.x(), area.y(), area.width(), area.height())
                    ? new ScreenText(area.key(), arguments(view, args, area.args().size())) : null);
        }
        stock = def.placedStock().map(part -> new StockPart(part, values.size(), backend, stacks)).orElse(null);
        stockAreas = stock == null ? List.of() : stock.areas();
        if (stock != null) {
            requireInside("在庫の一覧", stock.x(), stock.y(), stock.width(), stock.height());
            parts.add(stock::paint);
            samples.add(stock::hovered);
        }
    }

    /** 押したときの処理。無い番号なら null。 */
    ButtonHandler handler(int button, StockPart.View view) {
        int area = button - buttons.size();
        if (area < 0) {
            return button < 0 ? null : buttons.get(button).handler();
        }
        return area < stockAreas.size() ? stockAreas.get(area).handler().apply(view) : null;
    }

    /** @return 足した 1 つ目の値の番号 */
    private int add(List<ToLongFunction<CrossBlockEntity>> functions) {
        int first = values.size();
        values.addAll(functions);
        return first;
    }

    private void requireInside(String what, int x, int y, int partWidth, int partHeight) {
        if (partWidth < 1 || partHeight < 1 || x < 0 || y < 0 || x > width - partWidth || y > height - partHeight) {
            throw invalid(what + " が画面からはみ出しています: " + x + ", " + y, "画面の大きさは " + width + " × " + height + " で、置いたものは "
                    + partWidth + " × " + partHeight + " です");
        }
    }

    static boolean isOver(ScreenView view, int x, int y, int width, int height) {
        return view.mouseX() >= x && view.mouseX() < x + width && view.mouseY() >= y && view.mouseY() < y + height;
    }

    private static List<String> arguments(ScreenView view, int first, int count) {
        List<String> arguments = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            arguments.add(number(view.values()[first + i]));
        }
        return arguments;
    }

    static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    /** index が範囲の外なら、何も出さない。 */
    private static void paintText(ScreenPainter painter, List<String> keys, long index, List<String> args, int x, int y, boolean centered) {
        if (index >= 0 && index < keys.size()) {
            painter.text(new ScreenText(keys.get((int) index), args), x, y, TEXT, centered);
        }
    }

    private void addButton(PlacedButton button) {
        requireInside("ボタン " + button.keys(), button.x(), button.y(), button.width(), button.height());
        int index = add(List.of(button.index()));
        parts.add((painter, view) -> {
            paintButton(painter, view, button.x(), button.y(), button.width(), button.height());
            paintText(painter, button.keys(), view.values()[index], List.of(), button.x() + button.width() / 2, textY(button.y(), button.height()), true);
        });
    }

    static void paintButton(ScreenPainter painter, ScreenView view, int x, int y, int width, int height) {
        painter.fill(x, y, width, height, BLACK);
        if (width > 4 && height > 4) {
            painter.fill(x + 1, y + 1, width - 2, height - 2, SHADOW);
            painter.fill(x + 1, y + 1, width - 3, height - 3, WHITE);
            painter.fill(x + 2, y + 2, width - 4, height - 4, isOver(view, x, y, width, height) ? BUTTON_HOVERED : PANEL);
        }
    }

    /** ボタンの中央に置く文字の y。文字の高さは、下に出る部分を除いて 7。 */
    static int textY(int y, int height) {
        return y + (height - 7) / 2;
    }

    /** 押せる範囲は、ゲームの枠と同じく、縁を含む。 */
    private void addSample(ScreenDef.PlacedSample sample) {
        int x = sample.x();
        int y = sample.y();
        requireInside("見本の枠（縁を含む）", x - 1, y - 1, 18, 18);
        int index = add(List.of(be -> sample.shown().apply(be).flatMap(id -> stacks.create(id, 1)).map(backend::itemNumber).orElse(0)));
        parts.add((painter, view) -> {
            paintSlot(painter, x, y, isOver(view, x - 1, y - 1, 18, 18) ? SLOT_HOVERED : SLOT);
            int item = itemNumber(view.values()[index]);
            if (item != 0) {
                painter.item(item, x, y);
            }
        });
        samples.add(view -> isOver(view, x - 1, y - 1, 18, 18) ? itemNumber(view.values()[index]) : 0);
        buttons.add(new PlacedButton(x - 1, y - 1, 18, 18, List.of(), be -> 0, (be, player) -> {
            CrossItemStack carried = backend.carried((CrossPlayer) EventScope.unwrap(player));
            sample.handler().set(be, player, carried.isEmpty() ? Optional.empty() : Optional.of(carried.itemId()));
        }));
    }

    /** 届いたアイテムの番号。ありえない値なら、空と同じ 0。 */
    static int itemNumber(long received) {
        return received > 0 && received <= Integer.MAX_VALUE ? (int) received : 0;
    }

    private void addTank(ScreenDef.PlacedTank bar) {
        TankDef tank = bar.tank();
        String what = "タンク '" + tank.name() + "' ";
        if (owner.def.tanks().stream().noneMatch(declared -> declared == tank)) {
            throw invalid(what + "は、ブロックエンティティの定義にありません", "BlockEntityDef.tank に渡したものと同じ実体を置きます");
        }
        requireInside(what + "の棒（縁を含む）", bar.x() - 1, bar.y() - 1, BAR_WIDTH + 2, BAR_HEIGHT + 2);
        int first = add(List.of(be -> owner.fluids.number(be.tank(tank).fluid().orElse(null)), be -> be.tank(tank).amount()));
        parts.add((painter, view) -> {
            FluidTable.Known fluid = owner.fluids.find(view.values()[first]);
            paintBar(painter, bar.x(), bar.y(), view.values()[first + 1], tank.capacity(), fluid == null ? SLOT_SHADOW : fluid.argb());
        });
        tooltips.add(view -> {
            if (!isOver(view, bar.x(), bar.y(), BAR_WIDTH, BAR_HEIGHT)) {
                return null;
            }
            FluidTable.Known fluid = owner.fluids.find(view.values()[first]);
            String amount = number(view.values()[first + 1]);
            String capacity = number(tank.capacity());
            return fluid == null ? new ScreenText(EMPTY_TANK_KEY, List.of(amount, capacity))
                    : fluid.name() == null ? new ScreenText(fluid.tankKey(), List.of(amount, capacity))
                    : new ScreenText(fluid.tankKey(), List.of(fluid.name(), amount, capacity), true);
        });
    }

    private void addEnergyBar(ScreenDef.PlacedEnergyBar bar) {
        EnergyDef energy = bar.energy();
        String what = "エネルギー '" + energy.name() + "' ";
        if (owner.def.energyDef().orElse(null) != energy) {
            throw invalid(what + "は、ブロックエンティティの定義にありません", "BlockEntityDef.energy に渡したものと同じ実体を置きます");
        }
        requireInside(what + "の棒（縁を含む）", bar.x() - 1, bar.y() - 1, BAR_WIDTH + 2, BAR_HEIGHT + 2);
        int index = add(List.of(be -> be.energy(energy).stored()));
        parts.add((painter, view) -> paintBar(painter, bar.x(), bar.y(), view.values()[index], energy.capacity(), ENERGY));
        tooltips.add(view -> isOver(view, bar.x(), bar.y(), BAR_WIDTH, BAR_HEIGHT)
                ? new ScreenText(ENERGY_KEY, List.of(number(view.values()[index]), number(energy.capacity()))) : null);
    }

    private CrossForgeException invalid(String problem, String help) {
        return new CrossForgeException("CF2106", owner.id + " の画面の定義が不正です。" + problem, help);
    }

    @Override
    public Id id() {
        return owner.id;
    }

    @Override
    public boolean open(CrossPlayer player, BlockPosition pos) {
        CrossPlayer user = (CrossPlayer) EventScope.unwrap(player);
        CrossWorld world = backend.world(user);
        if (world.isClient()) {
            return false;
        }
        return owner.find(world, pos).map(be -> new SimpleScreenSession(this, be))
                .filter(session -> session.canStay(user) && session.open(user)).isPresent();
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public List<SlotPlace> slots() {
        return slots;
    }

    @Override
    public int values() {
        return values.size() + (stock == null ? 0 : stock.size());
    }

    /** 単色の四角だけで描く。画像を使わないので、どの版でも同じ見た目になる。 */
    @Override
    public void paint(ScreenPainter painter, ScreenView view) {
        painter.fill(0, 0, width, height, BLACK);
        painter.fill(1, 1, width - 2, height - 2, PANEL);
        painter.fill(1, 1, width - 2, 2, WHITE);
        painter.fill(1, 1, 2, height - 2, WHITE);
        painter.fill(1, height - 3, width - 2, 2, SHADOW);
        painter.fill(width - 3, 1, 2, height - 2, SHADOW);
        for (SlotPlace slot : slots) {
            paintSlot(painter, slot.x(), slot.y(), SLOT);
        }
        parts.forEach(part -> part.accept(painter, view));
    }

    static void paintSlot(ScreenPainter painter, int x, int y, int argb) {
        painter.fill(x - 1, y - 1, 18, 18, SLOT_SHADOW);
        painter.fill(x, y, 17, 17, WHITE);
        painter.fill(x, y, 16, 16, argb);
    }

    @Override
    public Optional<ScreenText> tooltip(ScreenView view) {
        return tooltips.stream().map(tooltip -> tooltip.apply(view)).filter(Objects::nonNull).findFirst();
    }

    @Override
    public int hoveredItem(ScreenView view) {
        return samples.stream().mapToInt(sample -> sample.applyAsInt(view)).filter(item -> item != 0).findFirst().orElse(0);
    }

    /** 重なっているボタンは、あとに置いたほうが上に見えるので、後ろから調べる。 */
    @Override
    public boolean click(int number, ScreenView view) {
        for (int index = stockAreas.size() - 1; index >= 0; index--) {
            StockPart.Area area = stockAreas.get(index);
            if (isOver(view, area.x(), area.y(), area.width(), area.height())) {
                buttonChannel.send(new ScreenButton(number, buttons.size() + index));
                return true;
            }
        }
        for (int index = buttons.size() - 1; index >= 0; index--) {
            PlacedButton button = buttons.get(index);
            if (isOver(view, button.x(), button.y(), button.width(), button.height())) {
                buttonChannel.send(new ScreenButton(number, index));
                return true;
            }
        }
        return false;
    }

    /** 塗る長さ。満ちるまでは、最後の 1 ドットを残す。long の掛け算はあふれるので、先に割る。 */
    private static int filled(long value, long max, int length) {
        return value <= 0 || max <= 0 ? 0 : value >= max ? length : (int) ((double) value / max * length);
    }

    /** 縁は枠と同じ。中は、下から塗る。 */
    private static void paintBar(ScreenPainter painter, int x, int y, long value, long max, int argb) {
        int filled = filled(value, max, BAR_HEIGHT);
        painter.fill(x - 1, y - 1, BAR_WIDTH + 2, BAR_HEIGHT + 2, SLOT_SHADOW);
        painter.fill(x, y, BAR_WIDTH + 1, BAR_HEIGHT + 1, WHITE);
        painter.fill(x, y, BAR_WIDTH, BAR_HEIGHT, SLOT_SHADOW);
        if (filled > 0) {
            painter.fill(x, y + BAR_HEIGHT - filled, BAR_WIDTH, filled, argb);
        }
    }

    /** 縦 1 列ずつ描く。左から、進んだ分だけ白くする。 */
    private static void paintArrow(ScreenPainter painter, int x, int y, long value, long max) {
        int filled = filled(value, max, ARROW_WIDTH);
        for (int column = 0; column < ARROW_WIDTH; column++) {
            int half = column < ARROW_WIDTH - ARROW_HEAD ? 1 : ARROW_WIDTH - 1 - column;
            painter.fill(x + column, y + ARROW_HEIGHT / 2 - half, 1, 2 * half + 1, column < filled ? WHITE : SLOT);
        }
    }
}
