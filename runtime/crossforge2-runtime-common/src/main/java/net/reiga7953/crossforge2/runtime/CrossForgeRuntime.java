package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.event.BlockUseHandler;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.ItemUseHandler;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.network.MessageCodec;
import net.reiga7953.crossforge2.api.network.MessageHandler;
import net.reiga7953.crossforge2.api.network.MessageToClient;
import net.reiga7953.crossforge2.api.network.MessageToServer;
import net.reiga7953.crossforge2.api.network.Networking;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ターゲットに依存しないランタイムの中心。生成された @Mod クラスが {@link #initialize} を呼び、
 * ターゲット別のランタイムがレジストリの確定時に {@link #freeze} を呼ぶ。
 */
public final class CrossForgeRuntime {
    /** 登録できる名前。どのターゲットでも、ファイル名や翻訳キーの一部として使える形に限る。 */
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]+(/[a-z0-9_]+)*");
    /** 生成器が MOD の JAR に書く、2 個以上を作るレシピの結果の一覧。古い CLI で作った MOD には無い。 */
    static final String RECIPE_RESULTS = "META-INF/crossforge/%s/recipe-results.properties";
    /** {@link #RECIPE_RESULTS} の値。作るアイテムと個数を空白で区切る。 */
    private static final Pattern RECIPE_RESULT = Pattern.compile("(\\S+)\\s+([0-9]{1,9})(\\s.*)?");

    private static CrossForgeRuntime instance;

    private final CrossForgeBackend backend;
    private final CapabilityTable capabilities;
    private final RuntimeWarnings warnings;
    private final boolean checksWrappers;
    private final MessageTable messages;
    private final Set<String> registered = new HashSet<>();
    private final Map<Id, DataKey<?>> dataKeys = new HashMap<>();
    /** 登録したアイテムの、1 つの枠に重ねられる数。 */
    private final Map<Id, Integer> stackLimits = new HashMap<>();
    private final List<String> checkedRecipes = new ArrayList<>();
    /** {@link #checkRecipeResults()} を待っている、バニラのアイテムを作るレシピ。 */
    private final List<RecipeResult> vanillaResults = new ArrayList<>();
    private boolean frozen;

    CrossForgeRuntime(CrossForgeBackend backend, boolean strict) {
        if (backend.spiLevel() != CrossForgeBackend.SPI_LEVEL) {
            throw new CrossForgeException("CF2001", "SPI の版が一致しません（ランタイム共通部 "
                    + CrossForgeBackend.SPI_LEVEL + "、" + backend.target() + " " + backend.spiLevel() + "）",
                    "CrossForge のランタイムを、配布されている 1 つの JAR に入れ直します");
        }
        this.backend = backend;
        this.capabilities = new CapabilityTable(backend.target());
        this.warnings = new RuntimeWarnings(backend::warn, strict);
        this.checksWrappers = strict || backend.isDevelopment();
        this.messages = new MessageTable(backend, warnings, this::newScope);
    }

    public static synchronized CrossForgeRuntime get() {
        if (instance == null) {
            List<CrossForgeBackend> found = new ArrayList<>();
            ServiceLoader.load(CrossForgeBackend.class, CrossForgeRuntime.class.getClassLoader()).forEach(found::add);
            if (found.size() != 1) {
                throw new CrossForgeException("CF2003", "backend は 1 つだけ必要ですが、" + found.size() + " 個見つかりました: " + found,
                        "mods フォルダに入れる CrossForge のランタイムを、この Minecraft 用の 1 つだけにします");
            }
            instance = new CrossForgeRuntime(found.get(0), Boolean.getBoolean(RuntimeWarnings.STRICT_PROPERTY));
        }
        return instance;
    }

    public CrossForgeBackend backend() {
        return backend;
    }

    /** 実行中のターゲットの Capability Matrix。 */
    CapabilityTable capabilities() {
        return capabilities;
    }

    /**
     * MOD の共通コードを初期化する。NeoForge は MOD を並列に構築するため、ここで直列化する。
     *
     * @param apiVersion MOD がビルドされた API のバージョン（crossforge.toml の api）
     */
    public synchronized void initialize(String modId, String apiVersion, ModInitializer mod) {
        try {
            if (!isCompatible(apiVersion, capabilities.apiVersion())) {
                throw new CrossForgeException("CF2002", "MOD '" + modId + "' は API " + apiVersion
                        + " 向けですが、このランタイムが実装するのは API " + capabilities.apiVersion() + " です",
                        "API " + apiVersion + " を実装した CrossForge のランタイムに入れ替えます");
            }
            ModRegistrar registrar = new ModRegistrar(modId);
            // 機能モジュールを足すときは、入口をここに加える
            Map<Class<?>, Object> modules = new HashMap<>();
            modules.put(Registrar.class, registrar);
            modules.put(Networking.class, registrar);
            if (backend.attachments().isPresent()) {
                modules.put(Attachments.class, registrar);
            }
            mod.onInitialize(new RuntimeModContext(this, modId, modules));
            readRecipeResults(modId, mod);
        } catch (CrossForgeException e) {
            throw backend.startupFailure(e);
        }
    }

    /**
     * バニラのアイテムを作るレシピの結果を調べる。バニラのアイテムの上限は、26.2 ではサーバーがデータパックを読み込むまで決まらないので、
     * ターゲット別のランタイムが、上限を読めるようになった時点で呼ぶ。何度呼んでもよい。
     * 失敗したレシピは残すので、シングルプレイで別のワールドを開いても、また止める。
     */
    public synchronized void checkRecipeResults() {
        try {
            for (RecipeResult result : vanillaResults) {
                result.check(backend.stacks().maxStackSize(result.item));
            }
        } catch (CrossForgeException e) {
            throw backend.startupFailure(e);
        }
        vanillaResults.clear();
    }

    /**
     * 1 つの枠に重ねられる数を超えて作るレシピを拒む。ゲームはそのようなレシピを正しく扱わないので、起動を止めて知らせる。
     * MOD のアイテムは、上限がコードで決まり生成器には分からないので、登録が済んだここで調べる。バニラのアイテムは
     * {@link #checkRecipeResults()} まで待つ。
     */
    private void readRecipeResults(String modId, ModInitializer mod) {
        Properties results = new Properties();
        try (InputStream in = mod.getClass().getClassLoader().getResourceAsStream(String.format(RECIPE_RESULTS, modId))) {
            if (in == null) {
                return;
            }
            results.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (String recipe : new TreeSet<>(results.stringPropertyNames())) {
            // 読めない行は飛ばす。後の版の CLI が項目を足しても、起動は止めない
            Matcher line = RECIPE_RESULT.matcher(results.getProperty(recipe).trim());
            if (!line.matches()) {
                continue;
            }
            Id item;
            try {
                // rc.3 までの CLI は、MOD のアイテムを名前空間なしで書いた
                item = line.group(1).indexOf(':') < 0 ? Id.of(modId, line.group(1)) : Id.parse(line.group(1));
            } catch (IllegalArgumentException e) {
                continue;
            }
            RecipeResult result = new RecipeResult(modId, recipe, item, Integer.parseInt(line.group(2)));
            if (item.namespace().equals(modId)) {
                result.check(stackLimits.getOrDefault(item, 0));
            } else {
                vanillaResults.add(result);
            }
        }
    }

    /** レシピが作るアイテムと個数。 */
    private final class RecipeResult {
        final String modId;
        final String recipe;
        final Id item;
        final int count;

        RecipeResult(String modId, String recipe, Id item, int count) {
            this.modId = modId;
            this.recipe = recipe;
            this.item = item;
            this.count = count;
        }

        /** @param limit 上限。分からなければ 0 */
        void check(int limit) {
            checkedRecipes.add(modId + ":" + recipe + " " + item + " " + count + "/" + limit);
            if (limit > 0 && count > limit) {
                throw new CrossForgeException("CF2104", "レシピ '" + recipe + "' は " + item + " を " + count
                        + " 個作りますが、1 つの枠に重ねられるのは " + limit + " 個までです",
                        "src/common/resources/crossforge/recipes/" + recipe + ".json の count を " + limit + " 以下にします。耐久を持つアイテムは 1 です");
            }
        }
    }

    /** アイテムの使用を MOD に渡す。渡した窓口は、このメソッドが戻るまで有効。 */
    public UseResult useItem(ItemUseHandler handler, CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world) {
        try (EventScope scope = newScope()) {
            return handler.use(new SimpleItemUseContext(scope, player, stack, hand, world));
        }
    }

    /** ブロックの使用を MOD に渡す。渡した窓口は、このメソッドが戻るまで有効。 */
    public UseResult useBlock(BlockUseHandler handler, CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world,
                              BlockPosition position) {
        try (EventScope scope = newScope()) {
            return handler.use(new SimpleBlockUseContext(scope, player, stack, hand, world, position));
        }
    }

    /** クライアントから届いたバイト列を渡す。メインスレッドで呼ぶ。 */
    public void receiveFromClient(byte[] data, CrossPlayer player, CrossWorld world) {
        messages.receiveFromClient(data, player, world);
    }

    /** サーバーから届いたバイト列を渡す。メインスレッドで呼ぶ。 */
    public void receiveFromServer(byte[] data, CrossPlayer player, CrossWorld world) {
        messages.receiveFromServer(data, player, world);
    }

    private EventScope newScope() {
        return new EventScope(checksWrappers ? warnings : null);
    }

    /** 世代が同じで、ランタイム側のマイナー版が同じか新しければ動く（設計書 12 章）。 */
    static boolean isCompatible(String required, String provided) {
        String[] r = required.split("\\.");
        String[] p = provided.split("\\.");
        return r.length == 2 && r[0].equals(p[0]) && Integer.parseInt(r[1]) <= Integer.parseInt(p[1]);
    }

    /** これ以降の登録を拒否する。プラットフォームが登録を始める直前に呼ぶ。何度呼んでもよい。 */
    public synchronized void freeze() {
        frozen = true;
    }

    /** 起動時に結果の個数を調べたレシピ。"MOD ID:レシピ アイテム 個数/上限" の形。適合性テストと診断のために公開する。 */
    public synchronized List<String> checkedRecipes() {
        return new ArrayList<>(checkedRecipes);
    }

    /** 登録済みのデータキー。無ければ null。適合性テストと診断のために公開する。 */
    public synchronized DataKey<?> dataKey(Id id) {
        return dataKeys.get(id);
    }

    /** 1 つの MOD から見た登録の入口。名前空間は MOD ID に固定する。 */
    private final class ModRegistrar implements Registrar, Networking, Attachments {
        private final String modId;

        ModRegistrar(String modId) {
            this.modId = modId;
        }

        @Override
        public Handle<CrossItem> item(String path, ItemDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("item", path);
                stackLimits.put(id, def.maxStackSize());
                return backend.registry().registerItem(id, def.copy());
            }
        }

        @Override
        public Handle<CrossBlock> block(String path, BlockDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                // 置くためのアイテムも同じ ID で登録されるので、アイテム側の重複もここで調べる
                claim("item", path);
                return backend.registry().registerBlock(claim("block", path), def.copy());
            }
        }

        @Override
        public Handle<CrossSound> sound(String path) {
            synchronized (CrossForgeRuntime.this) {
                return backend.registry().registerSound(claim("sound", path));
            }
        }

        @Override
        public <T> DataKey<T> dataKey(String path, DataType<T> type, T defaultValue) {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(defaultValue, "defaultValue");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("data", path);
                DataKey<T> key = backend.registry().registerDataKey(id, type, defaultValue);
                dataKeys.put(id, key);
                return key;
            }
        }

        @Override
        public <T> MessageToServer<T> toServer(String path, MessageCodec<T> codec, MessageHandler<T> handler) {
            Objects.requireNonNull(codec, "codec");
            Objects.requireNonNull(handler, "handler");
            synchronized (CrossForgeRuntime.this) {
                return messages.toServer(claim("message", path), codec, handler);
            }
        }

        @Override
        public <T> MessageToClient<T> toClient(String path, MessageCodec<T> codec, MessageHandler<T> handler) {
            Objects.requireNonNull(codec, "codec");
            Objects.requireNonNull(handler, "handler");
            synchronized (CrossForgeRuntime.this) {
                return messages.toClient(claim("message", path), codec, handler);
            }
        }

        @Override
        public <T> PlayerAttachment<T> player(String path, AttachmentDef<T> def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("attachment", path);
                SimpleDataKey.check(id, def.defaultValue());
                return new CheckedAttachment<>(backend.attachments().get().registerPlayerAttachment(id, def));
            }
        }

        private Id claim(String kind, String path) {
            if (path == null || !NAME.matcher(path).matches()) {
                throw new CrossForgeException("CF2103", "登録できない名前です: " + path,
                        "小文字、数字、アンダースコアと、区切りの / だけを使います。例: tools/copper_hammer");
            }
            Id id = Id.of(modId, path);
            if (frozen) {
                throw new CrossForgeException("CF2101", "登録が締め切られたあとに登録しようとしました: " + id,
                        "登録はすべて ModInitializer.onInitialize の中で行います");
            }
            if (!registered.add(kind + " " + id)) {
                throw new CrossForgeException("CF2102", "同じ ID が 2 回登録されました: " + id,
                        "片方の名前を変えます。ブロックは同じ名前のアイテムも登録します");
            }
            return id;
        }
    }
}
