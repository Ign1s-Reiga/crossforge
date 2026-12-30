package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.values.ValueRow;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.Services;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.SaveWriter;
import net.reiga7953.crossforge2.spi.ScreenBackend;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * mods/ の MOD 1 つの検査。MOD のそばのモジュール（{@code <MOD ID>-tck}）が継承し、META-INF/services に書く。
 * 見つかったら、ランタイムの手順の代わりに実行する。手順は観測したことを {@link #seen} に入れるだけで、期待値と比べるのはビルドの側。
 */
public abstract class TckSuite {
    /** 進める tick の数。長く動かす検査でなければ null。 */
    static final Integer SOAK = Integer.getInteger("crossforge.tck.soak");
    static final TckSuite FOUND = Services.load(TckSuite.class, TckSuite.class.getClassLoader()).stream().findFirst().orElse(null);

    // クライアントの手順の中では使えない
    protected TckHost host;
    protected TckWorld world;
    protected Map<String, Object> seen;
    /** {@link #count(TckSteps, String, BooleanSupplier)} で待った tick の数。 */
    protected int count;

    final TckSuite on(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.seen = seen;
        return this;
    }

    /** 新しいワールドでの手順。 */
    protected abstract void firstRun(TckSteps steps);

    /** 保存して止め、起動し直したあとの手順。 */
    protected abstract void afterRestart(TckSteps steps);

    /** 新しいワールドで長く動かす手順。 */
    protected abstract void soak(TckSteps steps, int ticks);

    /**
     * 実際のクライアントでの手順。同じ枠を続けて押すときは、10 tick 空ける。250 ms 以内だと、ゲームがダブルクリックとみなして、集める操作に変える。
     *
     * @param ask    サーバーの {@link #answer} に頼む
     * @param report サーバーの観測結果に足す
     */
    protected abstract void client(TckSteps steps, TckClient client, Consumer<String> ask, BiConsumer<String, String> report);

    /** クライアントの手順から頼まれた、サーバー側の準備と確認。 */
    protected abstract void answer(String question, String player);

    // ---- 手順で使う道具

    protected static BlockPosition at(BlockPosition from, int x, int y, int z) {
        return TckBlockEntities.at(from, x, y, z);
    }

    /** コマンドに書く形の座標。 */
    protected static String words(BlockPosition pos) {
        return TckWand.words(pos);
    }

    protected static CrossItemStack stack(String id, int count) {
        return TckBlockEntities.stack(id, count);
    }

    /** この版にあるアイテムか。 */
    protected static boolean exists(String id) {
        return CrossForgeRuntime.get().backend().stacks().create(Id.parse(TckNames.local(id)), 1).isPresent();
    }

    /** {@code cf:} のアイテムの、この版での ID。1.12.2 で種類の分かれている物は {@code minecraft:log/2} の形。 */
    protected static String itemId(String cfId) {
        return TckNames.local(cfId.replace("cf:", "minecraft:"));
    }

    /** 値の表の行。@param id この版でのアイテムの ID か、生き物の種類の ID */
    protected static Optional<ValueRow> valueRow(String table, String id, boolean living) {
        return CrossForgeRuntime.get().valueRow(Id.parse(table), Id.parse(id), living);
    }

    /** データを持つアイテム。number が違えば重ならない。 */
    protected static CrossItemStack probe(int number, int count) {
        return TckBlockEntities.probe(number, count);
    }

    /** MOD が登録したデータを、アイテムに付ける。 */
    @SuppressWarnings("unchecked")
    protected static <T> CrossItemStack with(CrossItemStack stack, String key, T value) {
        stack.set((DataKey<T>) CrossForgeRuntime.get().dataKey(Id.parse(key)), value);
        return stack;
    }

    protected static String describe(CrossItemStack stack) {
        return TckBlockEntities.describe(stack);
    }

    /** 作業台で 1 回だけ作り、できたものと、9 マスに残ったものを返す。 */
    protected final List<CrossItemStack> craftAndTake(BlockPosition table, CrossItemStack... grid) {
        return TckNature.craftAndTake(world, table, grid);
    }

    /** ホッパーやほかの MOD と同じ口。 */
    protected final TckPort port(BlockPosition pos) {
        return world.port(pos, Direction.UP).orElseThrow(() -> new IllegalStateException("口がありません: " + world.stateAt(pos)));
    }

    /**
     * 名前空間が mod のもの。タグの名前空間は {@code cf:} に直し、1.20.5 からのバニラが needs_ のタグから作る incorrect_for_ を除く。
     * 版によって、レジストリが無いか分け方の違う、アイテムのデータと液体も除く。
     * ores と ingots は、ローダーが ores/copper などを集めたもの。どれを集めるかが版によって違うので、これも除く。
     * washed_away_by_fluids は、26.3 からの、水に流されるもののタグ。流されることは plants.json で見る。
     */
    protected final List<String> registered(String mod) {
        return world.registered(mod).stream().filter(name -> !name.contains("#minecraft:incorrect_for_") && !name.contains("#minecraft:washed_away_by_fluids")
                        && !name.matches("\\S*:(data_component_type|fluid|fluid_type) .*")
                        && !name.matches(".* #(forge|c):(ores|ingots) .*"))
                .map(name -> name.replaceAll("#(forge|c):", "#cf:").replace("minecraft:soundevent ", "minecraft:sound_event ")).sorted().collect(Collectors.toList());
    }

    /** @param block 状態を付けてよい。例: {@code minecraft:hopper[facing=down]} */
    protected final void set(BlockPosition pos, String block) {
        world.command("setblock " + words(pos) + " " + block);
    }

    /** 上の口から入れる。すべて入らなければ例外を投げる。 */
    protected final void insert(BlockPosition pos, int slot, String item, int count) {
        int inserted = port(pos).insert(slot, stack(item, count), true);
        if (inserted != count) {
            throw new IllegalStateException(item + " が " + count + " 個のうち " + inserted + " 個しか入りません: " + world.stateAt(pos) + " " + contents(pos));
        }
    }

    protected final TckEnergyPort energy(BlockPosition pos) {
        return world.energyPort(pos, Direction.UP).orElseThrow(() -> new IllegalStateException("エネルギーの口がありません: " + world.stateAt(pos)));
    }

    /** 保存の形で、中身の一部を書き換える。例: {@code data:{progress:5}} */
    protected final void merge(BlockPosition pos, String data) {
        world.command("data merge block " + words(pos) + " {crossforge2:{" + data + "}}");
    }

    /** 条件に合うまでの tick を {@link #count} に数える。 */
    protected final void count(TckSteps steps, String what, BooleanSupplier done) {
        steps.then(() -> count = -1);
        steps.until(what, () -> {
            count++;
            return done.getAsBoolean();
        });
    }

    /** 初めの 1 回はいますぐ、残りは 1 tick ごと。終わりの 1 tick も待つ。 */
    protected static void repeat(TckSteps steps, int times, Runnable action) {
        int[] done = new int[1];
        for (int batch = 0; batch < times; batch += 500) {
            int end = Math.min(times, batch + 500);
            steps.until("くり返し", () -> {
                if (done[0] < end) {
                    action.run();
                    done[0]++;
                    return false;
                }
                return true;
            });
        }
    }

    /** 検査用の MOD（tckmachines）の命令を、このプレイヤーに実行させる。1 番目の手持ちを使う。 */
    protected static String ask(TckPlayer player, String command, BlockPosition pos, String... args) {
        return TckWand.ask(player, command, pos, args);
    }

    /** 偽のプレイヤーを進める。画面の下の文字は、進めるたびに忘れる。 */
    protected static void ticks(TckPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            player.tick();
        }
    }

    /** 枠ごとの中身。 */
    protected final String contents(BlockPosition pos) {
        return TckBlockEntities.contents(world, pos);
    }

    /** 落ちたものを取り除き、種類ごとの合計を並べる。横に 8、縦に 64 ブロックまで。 */
    protected final String drops(BlockPosition pos) {
        return TckBlockEntities.drops(world, pos);
    }

    /**
     * チャンクを読み込み、動かし続ける。CPU が混んでいると、読み込まれてから中のブロックが動き始めるまでに間が空くので、
     * 20 上に置いたホッパーがアイテムを送るまで待つ。
     */
    protected final void load(TckSteps steps, BlockPosition pos) {
        steps.then(() -> world.force(pos, true));
        steps.until("チャンクの読み込み " + pos, () -> world.isLoaded(pos));
        BlockPosition chest = at(pos, 0, 20, 0);
        BlockPosition hopper = at(pos, 0, 21, 0);
        steps.then(() -> {
            set(chest, "minecraft:chest");
            set(hopper, "minecraft:hopper");
            world.putItem(hopper, 0, "minecraft:stone", 1);
        });
        steps.until("チャンクが動き始める " + pos, () -> !port(chest).get(0).isEmpty());
        steps.then(() -> {
            port(chest).extract(0, 1, true);
            set(hopper, "minecraft:air");
            set(chest, "minecraft:air");
        });
    }

    /** バニラのかまどを 1 つおきに 8 列で並べ、1 つずつ焼いて、できたものを残す。1.12.2 では、かまどのレシピを {@link #registered} で見られない。 */
    protected final void smelt(TckSteps steps, String name, BlockPosition from, List<String> inputs) {
        steps.then(() -> {
            for (int n = 0; n < inputs.size(); n++) {
                BlockPosition furnace = at(from, n % 8 * 2, 0, n / 8 * 2);
                set(furnace, "minecraft:furnace");
                world.putItem(furnace, 0, inputs.get(n), 1);
                world.putItem(furnace, 1, "minecraft:coal", 1);
            }
        });
        steps.ticks(210);
        steps.then(() -> {
            List<String> results = new ArrayList<>();
            for (int n = 0; n < inputs.size(); n++) {
                BlockPosition furnace = at(from, n % 8 * 2, 0, n / 8 * 2);
                results.add(inputs.get(n) + " " + world.port(furnace, null).map(port -> describe(port.get(2))).orElse("none"));
            }
            seen.put(name, results);
        });
    }

    /** 鉱石を調べるワールドに実際に置かれた鉱石を、共通部の計算と比べる。計算した数、計算に無い場所の数、8 割以上が置かれたかを残す。 */
    protected final void ores(String name, String block) {
        TckContent.ores(world, block, name, seen);
    }

    /** 画面の枠、カーソル、持ち物。 */
    protected static String state(TckPlayer player) {
        return TckScreens.state(player);
    }

    /** 真上から見下ろして、上の面を右クリックする。lookedAtBlock を使う MOD のために、視線も合わせる。 */
    protected static void useOn(TckPlayer player, BlockPosition pos, CrossItemStack held) {
        player.stand(at(pos, 0, 1, 0));
        player.look(0, 90);
        player.setInventory(0, held);
        player.useOn(pos);
    }

    protected static void shiftClick(TckPlayer player, int slot) {
        player.click(slot, 0, "QUICK_MOVE");
    }

    /** 画面を閉じ、持ち物を空にする。 */
    protected static void clear(TckPlayer player) {
        TckScreens.clear(player);
    }

    /** クライアントが狙っているブロックの画面を開く。窓の切り替えと重なったクリックは消えるので、開くまで 1 秒ごとに押す。 */
    protected static void openScreen(TckSteps steps, TckClient client, String what) {
        int[] waited = new int[1];
        steps.until(what + " の画面が開く", () -> {
            boolean opened = !client.screenTitle().isEmpty();
            if (!opened && waited[0]++ % 20 == 0) {
                client.rightClick();
            }
            return opened;
        });
    }

    /** 改造したクライアントのように、画面に無い番号でも、ボタンを押したことにして送る。 */
    protected static void press(int screen, int button) {
        TckClientMachines.press(screen, button);
    }

    /** 偽のプレイヤーが、開いている画面のボタンを押す。クライアントから届いたのと同じ通信として渡す。1 回の {@link TckPlayer#tick} の間に押せるのは 4 回まで。 */
    protected static void press(TckPlayer player, int button) {
        Object[] found = inEvent(player);
        CrossPlayer user = (CrossPlayer) found[0];
        ScreenBackend screens = CrossForgeRuntime.get().backend().screens().orElseThrow(IllegalStateException::new);
        // 画面の番号は 1 から 100 をくり返す
        int screen = IntStream.rangeClosed(1, 100).filter(number -> screens.session(user, number).isPresent()).findFirst()
                .orElseThrow(() -> new IllegalStateException("画面が開いていません"));
        CrossForgeRuntime.get().receiveFromClient(TckPlayer.pressed(screen, button), user, (CrossWorld) found[1]);
    }

    /** プレイヤーとワールドの窓口。イベントの中でだけ手に入る。1 番目の手持ちを借りる。 */
    private static Object[] inEvent(TckPlayer player) {
        Object[] found = new Object[2];
        CrossItemStack held = player.inventory(0);
        player.setInventory(0, probe(0, 1));
        TckMod.onUse = use -> {
            found[0] = bare(use.player());
            found[1] = bare(use.world());
        };
        player.useItem();
        TckMod.onUse = use -> { };
        player.setInventory(0, held);
        return found;
    }

    /** このブロックから 1 ブロックの中の独自の生き物が、保存する値。いなければ空。 */
    protected static Map<String, String> mobData(TckPlayer player, BlockPosition pos) {
        Map<String, String> data = new TreeMap<>();
        CrossForgeBackend backend = CrossForgeRuntime.get().backend();
        SaveWriter writer = (SaveWriter) Proxy.newProxyInstance(TckSuite.class.getClassLoader(), new Class<?>[] {SaveWriter.class},
                (proxy, method, args) -> data.put((String) args[0], args[1].toString()));
        backend.entities().orElseThrow(IllegalStateException::new).living((CrossWorld) inEvent(player)[1], pos, 1).stream()
                .map(living -> backend.mobs().orElseThrow(IllegalStateException::new).core(living)).filter(Optional::isPresent).map(Optional::get)
                .findFirst().ifPresent(core -> core.save(writer));
        return data;
    }

    /** backend は自分の作った窓口しか受け取らないので、イベントの範囲を調べるために包んだものを外す。 */
    private static Object bare(Object wrapper) {
        if (!Proxy.isProxyClass(wrapper.getClass())) {
            return wrapper;
        }
        try {
            Object handler = Proxy.getInvocationHandler(wrapper);
            Field field = handler.getClass().getDeclaredField("wrapper");
            field.setAccessible(true);
            return field.get(handler);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- 画面と名前の手順（C7）

    /** クライアントに見せるブロックの、n 番目の場所。 */
    protected final BlockPosition shown(int n) {
        return BlockPosition.of(n * 2, world.ground(), 0);
    }

    /** n 番目のブロックを、南から狙える場所に立たせる。高さ 5/16 から 11/16 までの細いブロックにも、高さ 8/16 の台にも当たる。 */
    protected final void aim(String player, int n) {
        world.command("tp " + player + " " + n * 2 + ".5 " + world.ground() + " 3 180 22");
    }

    /** mod のすべてのアイテムを、ID の順に、first 番目からの場所に置いたチェストに入れる。チェスト 1 つに 27 個。 */
    protected final void showItems(String mod, int first) {
        List<String> items = world.registered(mod).stream().filter(name -> name.startsWith("minecraft:item " + mod + ":"))
                .map(name -> name.split(" ")[1]).collect(Collectors.toList());
        for (int n = 0; n < items.size(); n++) {
            BlockPosition pos = shown(first + n / 27);
            if (n % 27 == 0) {
                set(pos, "minecraft:chest[facing=south]");
            }
            world.putItem(pos, n % 27, items.get(n), 1);
        }
    }

    /** {@link #shown} のブロックの画面を順に開いて題名を残し、続くチェストでは、アイテムの名前を残す。サーバーには "aim n" を頼む。 */
    protected static void showScreens(TckSteps steps, TckClient client, Consumer<String> ask, BiConsumer<String, String> report, List<String> blocks, int chests) {
        for (int n = 0; n < blocks.size() + chests; n++) {
            String name = n < blocks.size() ? blocks.get(n) : "chest" + (n - blocks.size());
            String aim = "aim " + n;
            steps.then(() -> ask.accept(aim));
            steps.ticks(20);
            openScreen(steps, client, name);
            steps.ticks(10);
            steps.then(() -> {
                client.screenshot(name + ".png");
                if (name.startsWith("chest")) {
                    List<String> names = new ArrayList<>();
                    for (int slot = 0; slot < 27 && !client.slot(slot).isEmpty(); slot++) {
                        names.add(client.itemName(slot));
                    }
                    report.accept("C7.names." + name, names.toString());
                } else {
                    report.accept("C7.title." + name, client.screenTitle());
                }
                client.closeScreen();
            });
            steps.ticks(5);
        }
    }

    /** アイテムの種類ごとの合計。操作の前後で比べる。 */
    protected static final class Total {
        private final Map<String, Integer> counts = new TreeMap<>();

        /** 初めは空。 */
        public Total() {
        }

        public Total add(CrossItemStack stack) {
            if (!stack.isEmpty()) {
                counts.merge(describe(stack).replaceAll(" x\\d+$", ""), stack.count(), Integer::sum);
            }
            return this;
        }

        public Total add(TckPort port) {
            for (int slot = 0; slot < port.size(); slot++) {
                add(port.get(slot));
            }
            return this;
        }

        public Total add(List<CrossItemStack> stacks) {
            stacks.forEach(this::add);
            return this;
        }

        /** 持ち物とカーソル。 */
        public Total add(TckPlayer player) {
            for (int index = 0; index < 41; index++) {
                add(player.inventory(index));
            }
            return add(player.carried());
        }

        @Override
        public String toString() {
            return counts.toString();
        }
    }
}
