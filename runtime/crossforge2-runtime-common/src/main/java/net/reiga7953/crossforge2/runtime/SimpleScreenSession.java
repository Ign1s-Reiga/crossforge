package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.screen.ButtonHandler;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPort;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 開いている 1 人分の画面。 */
final class SimpleScreenSession implements ScreenSession {
    /** バニラの距離は版によって違うので使わない。 */
    private static final double MAX_DISTANCE = 8;

    private final SimpleScreen screen;
    private final BlockEntityInstance be;
    /** 1 tick に処理するボタンの数。人が押せる速さより多く、改造したクライアントが続けて送っても、サーバーの仕事が増えすぎない数にする。 */
    static final int MAX_PRESSES = 4;

    /** 最後に送った値。まだ送っていなければ null。 */
    private long[] sent;
    /** 在庫の一覧で、この人が見ているもの。画面に一覧が無くても作る。 */
    final StockPart.View stock = new StockPart.View();
    /** 前の {@link #serverTick} のあとに処理したボタンの数。 */
    private int presses;

    SimpleScreenSession(SimpleScreen screen, BlockEntityInstance be) {
        this.screen = screen;
        this.be = be;
    }

    @Override
    public SlotPort storage(String name) {
        return new InventoryPort(be, List.of(be.inventory(name)), number -> PortMode.BOTH, true);
    }

    @Override
    public void write(String storage, int slot, CrossItemStack stack) {
        // 壊れたあとの枠の中身は、もう落としてある
        if (be.isUsable()) {
            be.inventory(storage).set(slot, stack);
            be.host.markChanged();
        }
    }

    @Override
    public void serverTick(CrossPlayer player, int number) {
        presses = 0;
        if (screen.values() == 0 || !be.isUsable()) {
            return;
        }
        long[] values = Arrays.copyOf(be.read(screen.values), screen.values());
        if (screen.stock != null) {
            be.read(screen.stock, stock, values);
        }
        Map<Integer, Long> changed = new LinkedHashMap<>();
        for (int index = 0; index < values.length; index++) {
            if (sent == null || sent[index] != values[index]) {
                changed.put(index, values[index]);
            }
        }
        if (!changed.isEmpty()) {
            screen.channel.send(player, new ScreenValues(number, changed));
        }
        sent = values;
    }

    /** クライアントが押したと言っているボタン。どの検査に合わなくても、正常でも起きうるので、黙って捨てる。 */
    void press(CrossPlayer player, int button) {
        ButtonHandler handler = screen.handler(button, stock);
        if (handler == null || presses >= MAX_PRESSES || !be.viewers.contains(this) || !canStay(player)) {
            return;
        }
        presses++;
        be.press(handler, player);
    }

    @Override
    public void closed() {
        be.viewers.remove(this);
    }

    /** 開いたままでは置き換えられないように、ブロックエンティティに覚えさせてから開く。 */
    boolean open(CrossPlayer player) {
        be.viewers.add(this);
        boolean opened = screen.backend.open(player, be.host.position(), screen.owner.id, this).isPresent();
        if (!opened) {
            closed();
        }
        return opened;
    }

    @Override
    public boolean canStay(CrossPlayer player) {
        CrossWorld world = screen.backend.world(player);
        if (!world.equals(be.host.world()) || screen.backend.isSpectator(player)
                || screen.owner.find(world, be.host.position()).orElse(null) != be) {
            return false;
        }
        Position from = player.position();
        Position center = be.host.position().center();
        double x = from.x() - center.x();
        double y = from.y() - center.y();
        double z = from.z() - center.z();
        return x * x + y * y + z * z <= MAX_DISTANCE * MAX_DISTANCE;
    }
}
