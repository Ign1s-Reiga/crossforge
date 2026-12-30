package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** タンクとレシピで使える液体。水と溶岩と、CrossForge の MOD が登録したもの。 */
final class FluidTable {
    /**
     * @param number  画面に送る番号
     * @param tankKey 画面のタンクの説明の翻訳キー。前提MODの assets/crossforge2/lang にある
     * @param name    名前の翻訳キー。tankKey の訳に名前が入っていれば null
     */
    record Known(Id id, long number, int argb, String tankKey, String name) {
    }

    private final Map<Id, Known> fluids = new HashMap<>();
    private final Map<Long, Known> numbers = new HashMap<>();

    FluidTable() {
        add(new Known(FluidTank.WATER, 1, 0xFF3F76E4, "crossforge2.tank.water", null));
        add(new Known(FluidTank.LAVA, 2, 0xFFE2661A, "crossforge2.tank.lava", null));
    }

    /** 登録の順番は、サーバーとクライアントで同じとは限らないので、画面に送る番号は ID から決める。 */
    void register(Id id, int rgb) {
        long number = UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8)).getMostSignificantBits();
        add(new Known(id, number, 0xFF000000 | rgb, "crossforge2.tank.fluid", "fluid." + id.namespace() + "." + id.path().replace('/', '.')));
    }

    private void add(Known fluid) {
        fluids.put(fluid.id(), fluid);
        numbers.put(fluid.number(), fluid);
    }

    boolean contains(Id fluid) {
        return fluids.containsKey(fluid);
    }

    /** 画面に送る番号。空なら 0。 */
    long number(Id fluid) {
        return fluid == null ? 0 : fluids.get(fluid).number();
    }

    /** 空か、知らない番号なら null。 */
    Known find(long number) {
        return numbers.get(number);
    }

    /** 保存されていた文字から探す。使えなければ null。 */
    Known find(String id) {
        return fluids.values().stream().filter(fluid -> fluid.id().toString().equals(id)).findFirst().orElse(null);
    }

    /** 並びは、どのターゲットでも同じ。 */
    List<String> names() {
        return fluids.keySet().stream().map(Id::toString).sorted().toList();
    }
}
