package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.Beam;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityHandler;
import net.reiga7953.crossforge2.api.blockentity.CacheKey;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.blockentity.EnergyDef;
import net.reiga7953.crossforge2.api.blockentity.PortMode;
import net.reiga7953.crossforge2.api.blockentity.PortRule;
import net.reiga7953.crossforge2.api.blockentity.SlotsDef;
import net.reiga7953.crossforge2.api.blockentity.SideLevel;
import net.reiga7953.crossforge2.api.blockentity.TankDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.screen.ButtonHandler;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.SimpleBlockEntity.Access;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.BeamQuads;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityHost;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPort;
import net.reiga7953.crossforge2.spi.TankPort;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.ToLongFunction;

/** ブロックエンティティ 1 つの中身。保存の形は設計書 26 章。 */
final class BlockEntityInstance implements BlockEntityCore {
    private static final long VERSION = 1;
    /** 枠に入らず、次の tick に落とすのを待っているもの。落とす前に保存されたときの置き場所で、MOD が使えない名前にしてある。 */
    private static final String OVERFLOW = "-overflow";

    /** 送る内容の中の、光線の置き場所。MOD が使えない名前にしてある。 */
    private static final String BEAMS = "-beams";

    final BlockEntityType type;
    final BlockEntityHost host;
    private final Map<DataField<?>, Object> values = new HashMap<>();
    private final Map<CacheKey<?>, Object> caches = new HashMap<>();
    private final List<Inventory> inventories = new ArrayList<>();
    /** 蓄えないブロックなら null。 */
    private final EnergyBuffer energy;
    private final List<FluidTank> tanks = new ArrayList<>();
    private final List<CrossItemStack> overflow = new ArrayList<>();
    /** 面ごとの口。初めて聞かれたときに作り、使い回す。 */
    private final SlotPort[] ports = new SlotPort[Direction.values().length];
    private final AmountPort[] energyPorts = new AmountPort[ports.length];
    private final TankPort[] fluidPorts = new TankPort[ports.length];
    /** 面と、{@link BlockEntityType#portRules} の番号ごとの扱い。まだ誰も聞いていなければ null。 */
    private PortMode[][] modes;
    /** 面ごとに出している信号。信号を出さないものと、まだ計算していなければ null。 */
    private int[] levels;
    /** {@link #modes} か {@link #levels} を決めるときに、MOD の規則が読んだデータ。ほかのデータが変わっても、結果は変わらない。 */
    private final Set<DataField<?>> ruleInputs = new HashSet<>();
    /** 新しい版の CrossForge が書いた内容。あれば何もせず、そのまま保存し直す。 */
    private SaveReader unreadable;
    /** このブロックの画面を開いている人の分。 */
    final Set<ScreenSession> viewers = new HashSet<>();
    /** 出している光線の、{@link Beams} の送る形。クライアント側では、描く形も持つ。 */
    private String beams = "";
    private List<BeamQuads> quads = List.of();
    private boolean started;
    private boolean neighborChanged;
    private boolean closed;
    private boolean removed;
    /** 中身を新しいブロックに渡すので、壊れても落とさない。 */
    private boolean replacing;

    BlockEntityInstance(BlockEntityType type, BlockEntityHost host) {
        this.type = type;
        this.host = host;
        type.def.dataFields().forEach(field -> values.put(field, field.defaultValue()));
        type.def.itemSlots().forEach(slots -> inventories.add(new Inventory(this, slots)));
        energy = type.def.energyDef().map(def -> new EnergyBuffer(this, def)).orElse(null);
        type.def.tanks().forEach(tank -> tanks.add(new FluidTank(this, tank)));
    }

    /** 中身を読み書きしてよいか。壊れたか外れたあとに変えると、増えるか消える。 */
    boolean isUsable() {
        return !closed && unreadable == null;
    }

    // ---- 保存

    @Override
    public void load(SaveReader in) {
        overflow.clear();
        inventories.forEach(Inventory::clear);
        load(in, false);
    }

    /** @param kept アイテムのデータなら true。keptOnItem を付けたものだけを読む */
    private void load(SaveReader in, boolean kept) {
        List<String> problems = new ArrayList<>();
        OptionalLong version = in.names().contains("version") ? in.getLong("version") : OptionalLong.of(VERSION);
        if (version.isPresent() && version.getAsLong() == VERSION) {
            unreadable = null;
            SaveReader data = in.child("data").orElse(null);
            type.def.dataFields().stream().filter(field -> !kept || field.isKeptOnItem()).forEach(field -> values.put(field, read(field, data, problems)));
            if (!kept) {
                in.child("items").ifPresent(items -> loadItems(items, problems));
            }
            if (energy != null && (!kept || energy.def.isKeptOnItem())) {
                energy.set(readEnergy(energy.def, in.child("energy").orElse(null), problems));
            }
            SaveReader fluids = in.child("fluids").orElse(null);
            tanks.stream().filter(tank -> !kept || tank.def.isKeptOnItem()).forEach(tank -> loadTank(tank, fluids, problems));
        } else {
            unreadable = in;
            problems.add("知らない版の内容なので、読まずに残しました");
        }
        if (modes != null) {
            modes = null;
            host.portsChanged();
        }
        if (levels != null) {
            levels = null;
            host.redstoneChanged();
        }
        if (!problems.isEmpty()) {
            type.warnings.warn("CF2402", this + " に保存された内容を直しました: " + String.join("、", problems),
                    "MOD か CrossForge の版を戻したときや、コマンドで書き換えたときに起きます。覚えが無ければ、ワールドのバックアップと比べます");
        }
    }

    /** @param data 無ければ null */
    static <T> T read(DataField<T> field, SaveReader data, List<String> problems) {
        if (data == null || !data.names().contains(field.name())) {
            return field.defaultValue();
        }
        Object value = read(field.type(), field.name(), data);
        if (value != null && field.isValid(field.type().javaType().cast(value))) {
            return field.type().javaType().cast(value);
        }
        problems.add("データ " + field + " を既定値に戻しました");
        return field.defaultValue();
    }

    /** 無いか、型が違えば null。 */
    static Object read(DataType<?> type, String name, SaveReader data) {
        if (type == DataType.STRING) {
            return data.getString(name).filter(SimpleDataKey::fits).orElse(null);
        }
        OptionalLong number = data.getLong(name);
        return number.isPresent() ? fromLong(type, number.getAsLong()) : null;
    }

    static void write(SaveWriter data, String name, Object value) {
        if (value instanceof String text) {
            data.putString(name, text);
        } else if (value instanceof Boolean flag) {
            data.putLong(name, flag ? 1 : 0);
        } else {
            data.putLong(name, ((Number) value).longValue());
        }
    }

    /** @param saved 無ければ null */
    private static long readEnergy(EnergyDef def, SaveReader saved, List<String> problems) {
        if (saved == null || !saved.names().contains(def.name())) {
            return 0;
        }
        OptionalLong number = saved.getLong(def.name());
        long amount = Math.max(0, Math.min(number.orElse(0), def.capacity()));
        if (!number.isPresent() || number.getAsLong() != amount) {
            problems.add("エネルギー " + def + " を " + amount + " にしました");
        }
        return amount;
    }

    /** @param fluids 無ければ null */
    private void loadTank(FluidTank tank, SaveReader fluids, List<String> problems) {
        String name = tank.def.name();
        SaveReader saved = fluids == null ? null : fluids.child(name).orElse(null);
        tank.load(FluidTank.Contents.EMPTY, null);
        if (saved == null) {
            if (fluids != null && fluids.names().contains(name)) {
                problems.add("タンク " + name + " を空にしました");
            }
            return;
        }
        String fluid = saved.getString("id").orElse(null);
        OptionalLong number = saved.getLong("amount");
        if (fluid == null || !number.isPresent()) {
            problems.add("タンク " + name + " を空にしました");
            return;
        }
        FluidTable.Known known = type.fluids.find(fluid);
        if (known == null) {
            tank.load(FluidTank.Contents.EMPTY, new FluidTank.Unusable(fluid, number.getAsLong()));
            problems.add("タンク " + name + " の液体 " + fluid + " は使えないので、読まずに残しました");
            return;
        }
        int amount = (int) Math.max(0, Math.min(number.getAsLong(), tank.def.capacity()));
        if (amount != number.getAsLong()) {
            problems.add("タンク " + name + " の量を " + amount + " にしました");
        }
        tank.load(amount == 0 ? FluidTank.Contents.EMPTY : new FluidTank.Contents(known.id(), amount), null);
    }

    /** 型に入らない数なら null。 */
    private static Object fromLong(DataType<?> type, long number) {
        if (type == DataType.LONG) {
            return number;
        }
        if (type == DataType.INT) {
            return number == (int) number ? (int) number : null;
        }
        return number == 0 || number == 1 ? number == 1 : null;
    }

    private void loadItems(SaveReader items, List<String> problems) {
        for (String name : items.names()) {
            Inventory inventory = inventories.stream().filter(known -> known.def.name().equals(name)).findFirst().orElse(null);
            SaveReader slots = items.child(name).orElse(null);
            if (slots == null) {
                problems.add("インベントリ " + name + " を読めません");
                continue;
            }
            for (String key : slots.names()) {
                CrossItemStack stack = slots.getStack(key).orElse(type.empty());
                if (stack.isEmpty()) {
                    problems.add("インベントリ " + name + " の枠 " + key + " のアイテムを読めません");
                    continue;
                }
                int slot = inventory == null ? -1 : slotNumber(key, inventory.def.size());
                int placed = slot < 0 ? 0 : Math.min(stack.count(), inventory.limit(slot, stack));
                if (placed > 0) {
                    inventory.set(slot, type.stacks.copy(stack, placed));
                }
                if (placed < stack.count()) {
                    int size = Math.max(1, type.stacks.maxStackSize(stack));
                    for (int left = stack.count() - placed; left > 0; left -= size) {
                        overflow.add(type.stacks.copy(stack, Math.min(left, size)));
                    }
                    if (!name.equals(OVERFLOW)) {
                        problems.add("インベントリ " + name + " の枠 " + key + " に入らない " + stack.itemId() + " を "
                                + (stack.count() - placed) + " 個落とします");
                    }
                }
            }
        }
    }

    /** 書いたとおりの形の、範囲の中の番号でなければ -1。"01" のような別の書き方を許すと、同じ枠を 2 回読んでしまう。 */
    private static int slotNumber(String key, int size) {
        for (int slot = 0; slot < size; slot++) {
            if (key.equals(Integer.toString(slot))) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public void save(SaveWriter out) {
        if (unreadable != null) {
            out.copy(unreadable);
            return;
        }
        out.putLong("version", VERSION);
        SaveWriter data = out.child("data");
        values.forEach((field, value) -> write(data, field.name(), value));
        SaveWriter items = out.child("items");
        inventories.forEach(inventory -> saveStacks(items.child(inventory.def.name()), Arrays.asList(inventory.contents())));
        if (!overflow.isEmpty()) {
            saveStacks(items.child(OVERFLOW), overflow);
        }
        if (energy != null) {
            out.child("energy").putLong(energy.def.name(), energy.stored());
        }
        saveTanks(out, tanks);
    }

    /** 空のタンクは書かない。 */
    private static void saveTanks(SaveWriter out, List<FluidTank> tanks) {
        SaveWriter fluids = null;
        for (FluidTank tank : tanks) {
            if (isEmpty(tank)) {
                continue;
            }
            fluids = fluids == null ? out.child("fluids") : fluids;
            SaveWriter saved = fluids.child(tank.def.name());
            saved.putString("id", tank.unusable() != null ? tank.unusable().fluid() : tank.contents().fluid().toString());
            saved.putLong("amount", tank.unusable() != null ? tank.unusable().amount() : tank.contents().amount());
        }
    }

    private static boolean isEmpty(FluidTank tank) {
        return tank.contents().isEmpty() && tank.unusable() == null;
    }

    // ---- 落ちるアイテムに写すもの

    /** 初めの値と違う、keptOnItem を付けたデータ。 */
    private List<DataField<?>> keptData() {
        List<DataField<?>> kept = new ArrayList<>();
        for (DataField<?> field : type.def.dataFields()) {
            if (field.isKeptOnItem() && !values.get(field).equals(field.defaultValue())) {
                kept.add(field);
            }
        }
        return kept;
    }

    private boolean keepsEnergy() {
        return energy != null && energy.def.isKeptOnItem() && energy.stored() > 0;
    }

    private List<FluidTank> keptTanks() {
        List<FluidTank> kept = new ArrayList<>(tanks);
        kept.removeIf(tank -> !tank.def.isKeptOnItem() || isEmpty(tank));
        return kept;
    }

    /** 初めの値のままのものは写さない。使っていないブロックは、新品と重なる。 */
    @Override
    public boolean hasKept() {
        return unreadable != null || !keptData().isEmpty() || keepsEnergy() || !keptTanks().isEmpty();
    }

    @Override
    public void saveKept(SaveWriter out) {
        if (unreadable != null) {
            out.copy(unreadable);
            return;
        }
        out.putLong("version", VERSION);
        List<DataField<?>> fields = keptData();
        if (!fields.isEmpty()) {
            SaveWriter data = out.child("data");
            fields.forEach(field -> write(data, field.name(), values.get(field)));
        }
        if (keepsEnergy()) {
            out.child("energy").putLong(energy.def.name(), energy.stored());
        }
        saveTanks(out, keptTanks());
    }

    @Override
    public void loadKept(SaveReader in) {
        if (isUsable()) {
            load(in, true);
            host.markChanged();
        }
    }

    @Override
    public void saveSynced(SaveWriter out) {
        if (unreadable == null) {
            values.forEach((field, value) -> {
                if (field.isSynced()) {
                    write(out, field.name(), value);
                }
            });
            if (type.hasBeams()) {
                // 無くなったことも書く。内容が空だと、backend は何も送らない
                out.putString(BEAMS, beams);
            }
        }
    }

    @Override
    public void loadSynced(SaveReader in) {
        List<String> problems = new ArrayList<>();
        type.def.dataFields().stream().filter(DataField::isSynced).forEach(field -> values.put(field, read(field, in, problems)));
        String sent = in.getString(BEAMS).orElse("");
        if (!sent.equals(beams)) {
            beams = sent;
            quads = type.hasBeams() ? Beams.read(sent) : null;
            if (quads == null) {
                quads = List.of();
                problems.add("光線を消しました");
            }
        }
        if (!problems.isEmpty()) {
            type.warnings.warn("CF2301", "サーバーから届いた " + this + " の値を読めません: " + String.join("、", problems),
                    "サーバーとクライアントに、同じ版の MOD を入れます");
        }
    }

    void setBeams(List<Beam> given) {
        if (!type.hasBeams()) {
            throw new CrossForgeException("CF2204", type.id + " の定義に無い光線を出そうとしました", "BlockEntityDef.beams() を付けます");
        }
        String changed = Beams.write(host.position(), given);
        if (isUsable() && !changed.equals(beams)) {
            beams = changed;
            host.sendToClients();
        }
    }

    @Override
    public List<BeamQuads> beams() {
        return quads;
    }

    private static void saveStacks(SaveWriter out, List<CrossItemStack> stacks) {
        for (int slot = 0; slot < stacks.size(); slot++) {
            if (!stacks.get(slot).isEmpty()) {
                out.putStack(Integer.toString(slot), stacks.get(slot));
            }
        }
    }

    // ---- 呼ばれる時期

    @Override
    public void serverTick() {
        if (!isUsable()) {
            return;
        }
        if (!overflow.isEmpty()) {
            List<CrossItemStack> drops = List.copyOf(overflow);
            overflow.clear();
            drops.forEach(host::drop);
            host.markChanged();
        }
        if (!started) {
            started = true;
            // 読み込んだときに出していた強さ。覚えておかないと、変わったことを隣に知らせられない
            startLevels();
            call(type.def.loadHandler());
        }
        if (neighborChanged) {
            neighborChanged = false;
            call(type.def.neighborHandler());
        }
        call(type.def.serverTickHandler());
    }

    /** 前の処理が自分のブロックを壊していたら、呼ばない。 */
    private void call(BlockEntityHandler handler) {
        if (handler != null && isUsable()) {
            call(handler, Access.ALL);
        }
    }

    private void call(BlockEntityHandler handler, Access access) {
        try (EventScope scope = type.scopes.get()) {
            handler.handle(SimpleBlockEntity.create(this, scope, access));
        }
    }

    /** 画面に出す値を計算する。 */
    long[] read(List<ToLongFunction<CrossBlockEntity>> functions) {
        try (EventScope scope = type.scopes.get()) {
            CrossBlockEntity be = SimpleBlockEntity.create(this, scope, Access.ALL);
            return functions.stream().mapToLong(function -> function.applyAsLong(be)).toArray();
        }
    }

    /** 在庫の一覧の値を、values に入れる。 */
    void read(StockPart stock, StockPart.View view, long[] values) {
        try (EventScope scope = type.scopes.get()) {
            stock.read(SimpleBlockEntity.create(this, scope, Access.ALL), view, values);
        }
    }

    /** 画面のボタンの処理を呼ぶ。 */
    void press(ButtonHandler handler, CrossPlayer player) {
        try (EventScope scope = type.scopes.get()) {
            handler.press(SimpleBlockEntity.create(this, scope, Access.ALL), scope.bind(CrossPlayer.class, player));
        }
    }

    @Override
    public void neighborChanged() {
        neighborChanged = type.def.neighborHandler() != null;
    }

    @Override
    public void placed(CrossPlayer placer) {
        if (type.def.placedHandler() != null && isUsable()) {
            try (EventScope scope = type.scopes.get()) {
                type.def.placedHandler().handle(SimpleBlockEntity.create(this, scope, Access.ALL), scope.bind(CrossPlayer.class, placer));
            }
        }
    }

    @Override
    public void stateChanged() {
        if (modes != null && isUsable()) {
            updateModes();
        }
        if (levels != null && isUsable()) {
            updateLevels();
        }
    }

    @Override
    public void unloaded() {
        if (closed) {
            return;
        }
        closed = true;
        if (started && type.def.unloadHandler() != null) {
            call(type.def.unloadHandler(), Access.UNLOAD);
        }
        caches.clear();
    }

    @Override
    public List<CrossItemStack> removed() {
        unloaded();
        if (removed || replacing || unreadable != null) {
            return List.of();
        }
        removed = true;
        List<CrossItemStack> drops = new ArrayList<>(overflow);
        overflow.clear();
        inventories.forEach(inventory -> drops.addAll(inventory.clear()));
        return drops;
    }

    /** 替える途中で壊れたことになるので、その間だけ落とすのを止め、新しいほうに直接渡す。 */
    boolean replaceBlock(CrossBlockState state) {
        CrossWorld world = host.world();
        BlockEntityType next = type.siblings.get(state.block());
        if (!isUsable() || !viewers.isEmpty() || world.isClient() || next == null || next != type && !fits(next.def)) {
            return false;
        }
        if (next == type) {
            return world.setBlockState(host.position(), state);
        }
        replacing = true;
        world.setBlockState(host.position(), state);
        if (!closed) {
            // ゲームが替えるのを断った
            replacing = false;
            return false;
        }
        BlockEntityInstance placed = next.find(world, host.position()).orElse(null);
        if (placed == null) {
            // 替えた直後に、ほかの MOD がさらに別のブロックに替えた
            replacing = false;
            removed().forEach(host::drop);
        } else {
            placed.takeOver(this);
        }
        return true;
    }

    /** 中身がすべて、同じ名前の同じ番号の枠に入るか。 */
    private boolean fits(BlockEntityDef next) {
        for (Inventory inventory : inventories) {
            SlotsDef slots = next.itemSlots().stream().filter(def -> def.name().equals(inventory.def.name())).findFirst().orElse(null);
            if (slots == null || slots.size() < inventory.def.size()) {
                return false;
            }
            for (int slot = 0; slot < inventory.def.size(); slot++) {
                if (inventory.contents()[slot].count() > slots.limit(slot)) {
                    return false;
                }
            }
        }
        for (FluidTank tank : tanks) {
            if (!isEmpty(tank) && next.tanks().stream().noneMatch(def -> def.name().equals(tank.def.name()) && def.capacity() >= tank.contents().amount())) {
                return false;
            }
        }
        return energy == null || energy.stored() == 0
                || next.energyDef().filter(def -> def.name().equals(energy.def.name()) && def.capacity() >= energy.stored()).isPresent();
    }

    /** {@link #fits} を確かめた、壊れたあとの from から、中身を移す。 */
    private void takeOver(BlockEntityInstance from) {
        startLevels();
        for (DataField<?> field : type.def.dataFields()) {
            from.values.forEach((old, value) -> {
                if (old.name().equals(field.name()) && old.type() == field.type() && isValid(field, value)) {
                    values.put(field, value);
                }
            });
        }
        for (Inventory old : from.inventories) {
            Inventory inventory = inventory(old.def.name());
            // 置いた直後に、もう何か入っていることがある
            overflow.addAll(inventory.clear());
            for (int slot = 0; slot < old.def.size(); slot++) {
                inventory.set(slot, old.contents()[slot]);
            }
            old.clear();
        }
        overflow.addAll(from.overflow);
        from.overflow.clear();
        if (energy != null && from.energy != null && from.energy.def.name().equals(energy.def.name())) {
            energy.set(Math.min(energy.def.capacity(), energy.stored() + from.energy.stored()));
        }
        for (FluidTank old : from.tanks) {
            tanks.stream().filter(tank -> !isEmpty(old) && tank.def.name().equals(old.def.name())).forEach(tank -> tank.load(old.contents(), old.unusable()));
        }
        stateChanged();
        host.markChanged();
        host.sendToClients();
    }

    private static <T> boolean isValid(DataField<T> field, Object value) {
        return field.isValid(field.type().javaType().cast(value));
    }

    // ---- 面ごとの口

    @Override
    public Optional<SlotPort> itemPort(Direction side) {
        if (!isUsable() || inventories.isEmpty()) {
            return Optional.empty();
        }
        if (side == null) {
            return Optional.of(new InventoryPort(this, inventories, number -> PortMode.NONE, false));
        }
        if (modes == null) {
            updateModes();
        }
        int index = side.ordinal();
        if (Arrays.stream(modes[index], 0, inventories.size()).allMatch(mode -> mode == PortMode.NONE)) {
            return Optional.empty();
        }
        if (ports[index] == null) {
            ports[index] = new InventoryPort(this, inventories, number -> modes == null ? PortMode.NONE : modes[index][number], false);
        }
        return Optional.of(ports[index]);
    }

    @Override
    public Optional<AmountPort> energyPort(Direction side) {
        if (!isUsable() || energy == null) {
            return Optional.empty();
        }
        if (side == null) {
            return Optional.of(new EnergyBufferPort(energy, () -> PortMode.NONE));
        }
        if (modes == null) {
            updateModes();
        }
        int index = side.ordinal();
        int number = inventories.size();
        if (modes[index][number] == PortMode.NONE) {
            return Optional.empty();
        }
        if (energyPorts[index] == null) {
            energyPorts[index] = new EnergyBufferPort(energy, () -> modes == null ? PortMode.NONE : modes[index][number]);
        }
        return Optional.of(energyPorts[index]);
    }

    @Override
    public Optional<TankPort> fluidPort(Direction side) {
        if (!isUsable() || tanks.isEmpty()) {
            return Optional.empty();
        }
        if (side == null) {
            return Optional.of(new FluidTankPort(this, tanks, number -> PortMode.NONE));
        }
        if (modes == null) {
            updateModes();
        }
        int index = side.ordinal();
        int first = type.portRules.size() - tanks.size();
        if (Arrays.stream(modes[index], first, first + tanks.size()).allMatch(mode -> mode == PortMode.NONE)) {
            return Optional.empty();
        }
        if (fluidPorts[index] == null) {
            fluidPorts[index] = new FluidTankPort(this, tanks, number -> modes == null ? PortMode.NONE : modes[index][first + number]);
        }
        return Optional.of(fluidPorts[index]);
    }

    private record Snapshot(CrossItemStack[][] items, long energy, FluidTank.Contents[] fluids) {
    }

    @Override
    public Object snapshot() {
        return new Snapshot(inventories.stream().map(Inventory::contents).toArray(CrossItemStack[][]::new), energy == null ? 0 : energy.stored(),
                tanks.stream().map(FluidTank::contents).toArray(FluidTank.Contents[]::new));
    }

    @Override
    public void restore(Object snapshot) {
        Snapshot before = (Snapshot) snapshot;
        for (int number = 0; number < inventories.size(); number++) {
            inventories.get(number).restore(before.items()[number]);
        }
        if (energy != null) {
            energy.set(before.energy());
        }
        for (int number = 0; number < tanks.size(); number++) {
            tanks.get(number).restore(before.fluids()[number]);
        }
    }

    /** 出し入れの途中で MOD を呼ばないよう、すべての面の扱いを先に計算しておく。 */
    private void updateModes() {
        PortMode[][] changed = new PortMode[ports.length][type.portRules.size()];
        try (EventScope scope = type.scopes.get()) {
            CrossBlockEntity be = SimpleBlockEntity.create(this, scope, Access.PORT_RULE);
            for (int number = 0; number < type.portRules.size(); number++) {
                PortRule rule = type.portRules.get(number).orElse(null);
                for (Direction side : Direction.values()) {
                    changed[side.ordinal()][number] = rule == null ? PortMode.BOTH
                            : Objects.requireNonNull(rule.mode(be, side), "PortRule が null を返しました");
                }
            }
        }
        boolean notify = modes != null && !Arrays.deepEquals(modes, changed);
        modes = changed;
        if (notify) {
            host.portsChanged();
        }
    }

    // ---- レッドストーンの出力

    @Override
    public int redstoneOutput(Direction side) {
        if (!isUsable()) {
            return 0;
        }
        startLevels();
        return levels == null ? 0 : levels[side.ordinal()];
    }

    private void startLevels() {
        if (levels == null && type.emitsRedstone()) {
            updateLevels();
        }
    }

    private void updateLevels() {
        SideLevel rule = type.def.redstoneOutput().get();
        int[] changed = new int[ports.length];
        try (EventScope scope = type.scopes.get()) {
            CrossBlockEntity be = SimpleBlockEntity.create(this, scope, Access.PORT_RULE);
            for (Direction side : Direction.values()) {
                int level = rule.level(be, side);
                if (level < 0 || level > 15) {
                    throw new IllegalStateException(this + " の redstoneOutput が、0 から 15 の外の値を返しました: " + level);
                }
                changed[side.ordinal()] = level;
            }
        }
        boolean notify = levels != null && !Arrays.equals(levels, changed);
        // 知らせている途中で聞き返されるので、先に替える
        levels = changed;
        if (notify) {
            host.redstoneChanged();
        }
    }

    // ---- 窓口から使うもの

    <T> T getForPortRule(DataField<T> field) {
        ruleInputs.add(field);
        return get(field);
    }

    @SuppressWarnings("unchecked")
    <T> T get(DataField<T> field) {
        Object value = values.get(field);
        if (value == null) {
            throw undeclared("データ '" + field + "'", "BlockEntityDef.data");
        }
        return (T) value;
    }

    <T> void set(DataField<T> field, T value) {
        SimpleDataKey.check(type.id, value);
        if (get(field).equals(value)) {
            return;
        }
        startLevels();
        values.put(field, value);
        host.markChanged();
        if (field.isSynced()) {
            host.sendToClients();
        }
        if (ruleInputs.contains(field)) {
            stateChanged();
        }
    }

    @SuppressWarnings("unchecked")
    <T> T cache(CacheKey<T> key) {
        // initial の中で別のキーを使えるように、computeIfAbsent は使わない
        Object value = caches.get(key);
        if (value == null) {
            value = key.create();
            caches.put(key, value);
        }
        return (T) value;
    }

    Inventory inventory(SlotsDef slots) {
        // 機械が毎 tick 何度も呼ぶので、stream は使わない
        for (Inventory inventory : inventories) {
            if (inventory.def == slots) {
                return inventory;
            }
        }
        throw undeclared("インベントリ '" + slots + "'", "BlockEntityDef.items");
    }

    EnergyBuffer energy(EnergyDef def) {
        if (energy == null || energy.def != def) {
            throw undeclared("エネルギー '" + def + "'", "BlockEntityDef.energy");
        }
        return energy;
    }

    FluidTank tank(TankDef def) {
        for (FluidTank tank : tanks) {
            if (tank.def == def) {
                return tank;
            }
        }
        throw undeclared("タンク '" + def + "'", "BlockEntityDef.tank");
    }

    /** @param name 画面の配置に載せた名前なので、必ずある */
    Inventory inventory(String name) {
        return inventories.stream().filter(inventory -> inventory.def.name().equals(name)).findFirst().get();
    }

    private CrossForgeException undeclared(String what, String method) {
        return new CrossForgeException("CF2204", type.id + " の定義に無い" + what + " を使いました",
                method + " に渡します。渡しているなら、static final の定数に置いた同じ実体を使います");
    }

    @Override
    public String toString() {
        return type.id + " " + host.position();
    }
}
