package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.blockentity.BlockEntities;
import net.reiga7953.crossforge2.api.blockentity.BlockEntityDef;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntityType;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.enchantment.Enchantments;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.entity.Entities;
import net.reiga7953.crossforge2.api.entity.LivingUseHandler;
import net.reiga7953.crossforge2.api.entity.PlayerHandler;
import net.reiga7953.crossforge2.api.equipment.Equipment;
import net.reiga7953.crossforge2.api.event.BlockUseHandler;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.event.ItemUseHandler;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.fluid.CrossFluid;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.api.fluid.Fluids;
import net.reiga7953.crossforge2.api.gear.Gear;
import net.reiga7953.crossforge2.api.gear.GearDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.loot.Loot;
import net.reiga7953.crossforge2.api.mob.Mobs;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.network.MessageCodec;
import net.reiga7953.crossforge2.api.network.MessageHandler;
import net.reiga7953.crossforge2.api.network.MessageToClient;
import net.reiga7953.crossforge2.api.network.MessageToServer;
import net.reiga7953.crossforge2.api.network.Networking;
import net.reiga7953.crossforge2.api.projectile.Projectiles;
import net.reiga7953.crossforge2.api.recipe.RecipeKind;
import net.reiga7953.crossforge2.api.recipe.RecipeKindDef;
import net.reiga7953.crossforge2.api.recipe.Recipes;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.screen.CrossScreen;
import net.reiga7953.crossforge2.api.screen.ScreenDef;
import net.reiga7953.crossforge2.api.screen.Screens;
import net.reiga7953.crossforge2.api.values.ValueRow;
import net.reiga7953.crossforge2.api.values.ValueTable;
import net.reiga7953.crossforge2.api.values.Values;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.worlddata.ChunkData;
import net.reiga7953.crossforge2.api.worlddata.OwnerData;
import net.reiga7953.crossforge2.api.worlddata.WorldData;
import net.reiga7953.crossforge2.spi.BlockEntityBackend;
import net.reiga7953.crossforge2.spi.ChunkWriter;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.ProjectileBackend;
import net.reiga7953.crossforge2.spi.RecipeFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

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

    /** 生成器が MOD の JAR に書く、鉱石と草花の群れの一覧。 */
    static final String ORES = "META-INF/crossforge/%s/ores.properties";
    /** {@link #ORES} の値。ブロック、塊の大きさ、チャンクあたりの回数、高さの下限と上限。 */
    private static final Pattern ORE = Pattern.compile("(\\S+) ([0-9]{1,3}) ([0-9]{1,3}) ([0-9]{1,3}) ([0-9]{1,3})");
    /** 鉱脈の値。区画の 1 辺、割合、半径、厚さ、密度、高さの下限と上限、「ブロック*重み」の並び。割合と密度は {@link OreVein#ONE} を 1 とする。 */
    private static final Pattern VEIN = Pattern.compile("vein ([0-9]{1,4}) ([0-9]{1,7}) ([0-9]{1,2}) ([0-9]{1,2}) ([0-9]{1,7}) ([0-9]{1,3}) ([0-9]{1,3})((?: \\S+\\*[0-9]{1,4})+)");
    /** 草花の群れの値。ブロック、割合（{@link PlantPatches#ONE} を 1 とする）、群れ 1 つで置いてみる回数。 */
    private static final Pattern PATCH = Pattern.compile("patch (\\S+) ([0-9]{1,7}) ([0-9]{1,2})");
    /** 生成器が 1.12.2 の MOD の JAR に書く、かまどのレシピの一覧。 */
    static final String SMELTING = "META-INF/crossforge/%s/smelting.properties";
    private static final Pattern SMELTING_RECIPE = Pattern.compile("(\\S+) (\\S+) ([0-9]{1,6}(?:\\.[0-9]{1,6})?)");

    /** 1 つのブロックの状態の組み合わせの上限。現代版は、すべてを起動時に作る。 */
    private static final int MAX_STATES = 1024;
    /** ブロックエンティティが無くても保存できる組み合わせ。1.12.2 のメタデータの 4 ビットに合わせる。 */
    private static final int STATES_WITHOUT_BLOCK_ENTITY = 16;

    private static CrossForgeRuntime instance;

    private final CrossForgeBackend backend;
    private final CapabilityTable capabilities;
    private final RuntimeWarnings warnings;
    private final boolean checksWrappers;
    private final MessageTable messages;
    private final GroupTable groups;
    private final BlockTable vanillaBlocks;
    /** バニラのアイテムの中立ID と、このターゲットでの ID。 */
    private final Properties vanillaItems;
    private final FluidTable fluids = new FluidTable();
    /** 提供しないターゲットでは null。 */
    private final MachineRecipes recipes;
    /** 画面を提供しないターゲットでは null。 */
    private final MessageToClient<ScreenValues> screenValues;
    /** 画面を提供しないターゲットでは null。 */
    private final MessageToServer<ScreenButton> screenButton;
    private final Set<String> registered = new HashSet<>();
    private final Map<Id, DataKey<?>> dataKeys = new HashMap<>();
    /** 登録したアイテムの、1 つの枠に重ねられる数。 */
    private final Map<Id, Integer> stackLimits = new HashMap<>();
    private final List<String> checkedRecipes = new ArrayList<>();
    /** {@link #checkRecipeResults()} を待っている、バニラのアイテムを作るレシピ。 */
    private final List<RecipeResult> vanillaResults = new ArrayList<>();
    /** 付けた総称の、このターゲットでの名前と、付いているブロックとアイテム。 */
    private final Map<String, List<Id>> blockTags = new TreeMap<>();
    private final Map<String, List<Id>> itemTags = new TreeMap<>();
    private final List<SmeltingRecipe> smelting = new ArrayList<>();
    /** 鉱石の塊と鉱脈、草花の群れ。どのターゲットでも同じ順番になるように、名前の順に並べる。チャンクを作るスレッドから読むので、足すたびに作り直す。 */
    private volatile List<Ore> ores = List.of();
    /** 持ち主ごとの値の型。 */
    private final Map<Id, DataType<?>> ownerData = new HashMap<>();
    /** チャンクごとの値の型。 */
    private final Map<Id, DataType<?>> chunkData = new HashMap<>();
    /** 登録は起動中に終わる。サーバーのスレッドから読むので、足すたびに作り直す。 */
    private volatile List<PlayerInterval> playerIntervals = List.of();
    /** バニラの生き物の、このターゲットでの名前と、{@code cf:} の名前。 */
    private final Map<Id, Id> renamedEntities = new HashMap<>();
    /** アイテムごとの、生き物を右クリックしたときの処理。登録は起動中に終わる。 */
    private final Map<Id, List<LivingUseHandler>> livingUses = new HashMap<>();
    /** 登録された道具と武器。登録は起動中に終わる。 */
    private final Map<Id, GearType> gears = new HashMap<>();
    /** 登録された弾。登録は起動中に終わる。 */
    private final Map<String, ProjectileType> projectiles = new HashMap<>();
    /** 提供しないターゲットでは null。 */
    private final SimpleEquipment equipment;
    /** 提供しないターゲットでは null。 */
    private final SimpleLoot loot;
    /** 登録されたエンチャント。登録は起動中に終わる。 */
    private final Map<Id, EnchantmentDef> enchantments = new HashMap<>();
    /** 最後に受け取った、プレイヤーの実体の経過 tick。サーバーのスレッドだけが使う。 */
    private final Map<UUID, Integer> playerAges = new HashMap<>();
    /** スタックを作るときに、ほかのスレッドからも読む。 */
    private volatile boolean frozen;

    private record PlayerInterval(int ticks, PlayerHandler handler) {
    }

    CrossForgeRuntime(CrossForgeBackend backend, boolean strict) {
        if (backend.spiLevel() != CrossForgeBackend.SPI_LEVEL) {
            throw new CrossForgeException("CF2001", "SPI の版が一致しません（ランタイム共通部 "
                    + CrossForgeBackend.SPI_LEVEL + "、" + backend.target() + " " + backend.spiLevel() + "）",
                    "CrossForge のランタイムを、配布されている 1 つの JAR に入れ直します");
        }
        this.backend = backend;
        this.capabilities = new CapabilityTable(backend.target());
        this.groups = new GroupTable(backend.target());
        this.vanillaBlocks = new BlockTable(backend.target());
        this.vanillaItems = BlockTable.read("items", backend.target());
        BlockTable.read("entities", backend.target()).forEach((name, id) -> renamedEntities.put(Id.parse((String) id), Id.parse((String) name)));
        this.warnings = new RuntimeWarnings(backend::warn, strict);
        this.checksWrappers = strict || backend.isDevelopment();
        this.messages = new MessageTable(backend, warnings, this::newScope);
        this.recipes = backend.recipes().map(found -> new MachineRecipes(found, backend.stacks(), fluids, () -> new RuntimeWarnings(backend::warn, strict))).orElse(null);
        this.equipment = backend.equipment().map(found -> new SimpleEquipment(this, found)).orElse(null);
        this.loot = backend.loot().map(found -> new SimpleLoot(this, found)).orElse(null);
        this.screenValues = backend.screens().map(screens -> messages.toClient(Id.of("crossforge2", "screen_values"), ScreenValues.CODEC,
                (message, ctx) -> screens.values((CrossPlayer) EventScope.unwrap(ctx.player()), message.number()).ifPresent(message::applyTo)))
                .orElse(null);
        this.screenButton = backend.screens().map(screens -> messages.toServer(Id.of("crossforge2", "screen_button"), ScreenButton.CODEC, (message, ctx) -> {
            CrossPlayer player = (CrossPlayer) EventScope.unwrap(ctx.player());
            screens.session(player, message.number()).ifPresent(session -> ((SimpleScreenSession) session).press(player, message.button()));
        })).orElse(null);
    }

    public static synchronized CrossForgeRuntime get() {
        if (instance == null) {
            List<CrossForgeBackend> found = Services.load(CrossForgeBackend.class, CrossForgeRuntime.class.getClassLoader());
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
            if (backend.fluids().isPresent()) {
                modules.put(Fluids.class, registrar);
            }
            if (backend.blockEntities().isPresent()) {
                modules.put(BlockEntities.class, registrar);
            }
            if (backend.screens().isPresent()) {
                modules.put(Screens.class, registrar);
            }
            if (recipes != null) {
                modules.put(Recipes.class, registrar);
                modules.put(Values.class, registrar);
            }
            backend.entities().ifPresent(found -> modules.put(Entities.class, new SimpleEntities(this, found)));
            if (backend.worldData().isPresent()) {
                modules.put(WorldData.class, registrar);
            }
            SimpleMobs mobs = backend.mobs().map(found -> new SimpleMobs(this, found, warnings, readList(SimpleMobs.MODELS, modId, mod),
                    readList(SimpleMobs.SPAWNS, modId, mod), path -> registrar.claim("mob", path))).orElse(null);
            if (mobs != null) {
                modules.put(Mobs.class, mobs);
            }
            if (backend.gear().isPresent()) {
                modules.put(Gear.class, new SimpleGear(this, registrar::gear));
            }
            backend.projectiles().ifPresent(found -> modules.put(Projectiles.class, new SimpleProjectiles(this, found,
                    path -> registrar.claim("projectile", path), type -> projectiles.put(type.id.toString(), type))));
            if (equipment != null) {
                modules.put(Equipment.class, equipment);
            }
            if (loot != null) {
                modules.put(Loot.class, loot);
            }
            backend.enchantments().ifPresent(found -> modules.put(Enchantments.class,
                    new SimpleEnchantments(this, found, path -> registrar.claim("enchantment", path), enchantments)));
            mod.onInitialize(new RuntimeModContext(this, modId, modules));
            registrar.checkBlockStates();
            if (mobs != null) {
                mobs.checkSpawns();
            }
            readRecipeResults(modId, mod);
            readOres(modId, mod, registrar.blocks);
            readSmelting(modId, mod);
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
        for (Map.Entry<String, String> entry : readList(RECIPE_RESULTS, modId, mod).entrySet()) {
            String recipe = entry.getKey();
            // 読めない行は飛ばす。後の版の CLI が項目を足しても、起動は止めない
            Matcher line = RECIPE_RESULT.matcher(entry.getValue());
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

    /** 生成器が MOD の JAR に書いた一覧を、名前の順に読む。無ければ空。 */
    private static Map<String, String> readList(String path, String modId, ModInitializer mod) {
        Properties list = new Properties();
        try (InputStream in = mod.getClass().getClassLoader().getResourceAsStream(String.format(path, modId))) {
            if (in == null) {
                return Map.of();
            }
            list.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<String, String> sorted = new TreeMap<>();
        list.stringPropertyNames().forEach(name -> sorted.put(name, list.getProperty(name).trim()));
        return sorted;
    }

    /** 鉱石の一覧は生成器が検査しているが、手で書き換えた JAR でワールドを壊さないように、ここでも調べる。 */
    private void readOres(String modId, ModInitializer mod, Map<Id, Handle<CrossBlock>> blocks) {
        List<Ore> all = new ArrayList<>(ores);
        readList(ORES, modId, mod).forEach((name, value) -> {
            try {
                all.add(readOre(modId, Id.of(modId, name), value, blocks));
            } catch (IllegalArgumentException e) {
                boolean plant = value.startsWith("patch ");
                throw new CrossForgeException("CF2108", (plant ? "草花 '" : "鉱石 '") + name + "' を生成できません。" + e.getMessage(),
                        "src/common/resources/crossforge/" + (plant ? "plants/" : "ores/") + name + ".json の block を、Registrar.block に渡した名前と同じにして、ビルドし直します");
            }
        });
        all.sort(Comparator.comparing(ore -> ore.name().toString()));
        ores = List.copyOf(all);
    }

    private static Ore readOre(String modId, Id name, String value, Map<Id, Handle<CrossBlock>> blocks) {
        Matcher vein = VEIN.matcher(value);
        if (vein.matches()) {
            int[] numbers = IntStream.rangeClosed(1, 7).map(group -> Integer.parseInt(vein.group(group))).toArray();
            List<OreVein.Weighted> weighted = new ArrayList<>();
            for (String entry : vein.group(8).trim().split(" ")) {
                int star = entry.indexOf('*');
                weighted.add(new OreVein.Weighted(oreBlock(modId, entry.substring(0, star), blocks), Integer.parseInt(entry.substring(star + 1))));
            }
            return new OreVein(name, numbers[0], numbers[1], numbers[2], numbers[3], numbers[4], numbers[5], numbers[6], weighted);
        }
        Matcher patch = PATCH.matcher(value);
        if (patch.matches()) {
            return new PlantPatches(name, oreBlock(modId, patch.group(1), blocks), Integer.parseInt(patch.group(2)), Integer.parseInt(patch.group(3)));
        }
        Matcher line = ORE.matcher(value);
        if (!line.matches()) {
            throw new IllegalArgumentException("読めない値です: " + value);
        }
        return new OreBlobs(name, oreBlock(modId, line.group(1), blocks), Integer.parseInt(line.group(2)), Integer.parseInt(line.group(3)),
                Integer.parseInt(line.group(4)), Integer.parseInt(line.group(5)));
    }

    private static Supplier<CrossBlockState> oreBlock(String modId, String id, Map<Id, Handle<CrossBlock>> blocks) {
        Handle<CrossBlock> block = blocks.get(Id.parse(id));
        if (block == null) {
            throw new IllegalArgumentException("ブロック " + id + " を、MOD '" + modId + "' が登録していません");
        }
        return () -> block.get().defaultState();
    }

    private void readSmelting(String modId, ModInitializer mod) {
        readList(SMELTING, modId, mod).forEach((name, value) -> {
            // 読めない行は飛ばす。後の版の CLI が項目を足しても、起動は止めない
            Matcher line = SMELTING_RECIPE.matcher(value);
            if (line.matches()) {
                smelting.add(new SmeltingRecipe(Id.of(modId, name), Stream.of(line.group(1).split(",")).map(Id::parse).toList(), Id.parse(line.group(2)), Float.parseFloat(line.group(3))));
            }
        });
    }

    /** データファイルの代わりに、前提MODがゲームに登録するかまどのレシピ。生成器は、1.12.2 の MOD にだけ書く。 */
    public synchronized List<SmeltingRecipe> smeltingRecipes() {
        return List.copyOf(smelting);
    }

    /** 総称を付けたアイテム。キーはタグの ID で、1.12.2 では鉱石辞書の名前。ブロックを置くためのアイテムも入る。 */
    public synchronized Map<String, List<Id>> itemTags() {
        Map<String, List<Id>> copy = new TreeMap<>();
        itemTags.forEach((tag, ids) -> copy.put(tag, List.copyOf(ids)));
        return copy;
    }

    /**
     * 登録した内容から組み立てるデータパック。フォルダの名前は、1.20.6 までと 1.21 からで違う。
     *
     * @param lootTables {@code loot_tables} か {@code loot_table}
     * @param blockTags  {@code tags/blocks} か {@code tags/block}
     * @param tagItems   {@code tags/items} か {@code tags/item}
     */
    public synchronized BlockDataFiles dataFiles(Map<Id, BlockDef> blocks, String lootTables, String blockTags, String tagItems) {
        BlockDataFiles files = new BlockDataFiles(blocks, this.blockTags, itemTags, lootTables, blockTags, tagItems);
        if (gears.values().stream().anyMatch(GearType::changesDrops)) {
            backend.gear().get().dropFiles().forEach(files::add);
        }
        if (loot != null && loot.isUsed()) {
            backend.loot().get().lootFiles().forEach(files::add);
        }
        backend.enchantments().ifPresent(found -> SimpleEnchantments.files(found.files(), enchantments, tagItems).forEach(files::add));
        return files;
    }

    /**
     * オーバーワールドの新しいチャンクに、すべての MOD の鉱石と草花を書く。バニラの石と地面ができたあとに、チャンク 1 つにつき 1 回呼ぶ。
     * 書くのはそのチャンクの中だけで、ほかのチャンクは見ない。複数のスレッドから同時に呼んでよい。
     *
     * @param seed ワールドの種
     */
    public void generateOres(ChunkWriter chunk, long seed, int chunkX, int chunkZ) {
        for (Ore ore : ores) {
            ore.generate(chunk, seed, chunkX, chunkZ);
        }
    }

    /** 弾の実体の中身を作る。種類は、出すときか、読み込むときに決まる。 */
    public ProjectileBackend.Core projectile(ProjectileBackend.Host host) {
        return new ProjectileInstance(this, warnings, Objects.requireNonNull(host, "host"));
    }

    /** 弾の姿に使うアイテム。知らない種類なら空。クライアントに届いた文字列をそのまま渡してよい。 */
    public Optional<Id> projectileItem(String kind) {
        return Optional.ofNullable(projectiles.get(kind)).map(type -> type.def.item().id());
    }

    /** 知らない種類なら null。 */
    ProjectileType projectileType(String kind) {
        return projectiles.get(kind);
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

    /**
     * 機械のレシピと値の表を読み込む。{@code recipes()} を提供する backend が、起動のときと {@code /reload} のたびに、1 件も無くても呼ぶ。
     * アイテムのタグと、アイテムごとの重ねられる数が、読み込んだばかりのデータパックのものに替わったあとで呼ぶ。
     * サーバーが動いている間は、サーバーのメインスレッドで呼ぶ。
     *
     * <p>MOD の JAR の中のファイルに誤りがあれば、いままでのレシピを残して例外を投げる。
     *
     * @param files すべての名前空間の {@code data/<名前空間>/crossforge2_recipe/} の下の JSON。順番は問わない
     */
    public synchronized void reloadRecipes(List<RecipeFile> files) {
        try {
            recipes.reload(files);
        } catch (CrossForgeException e) {
            throw backend.startupFailure(e);
        }
    }

    /** レシピの確率の抽選を、決まった列にする。適合性テストのために公開する。 */
    public void seedRecipes(long seed) {
        recipes.random.setSeed(seed);
    }

    /** アイテムの使用を MOD に渡す。渡した窓口は、このメソッドが戻るまで有効。 */
    public UseResult useItem(ItemUseHandler handler, CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world) {
        try (EventScope scope = newScope()) {
            return handler.use(new SimpleItemUseContext(scope, player, stack, hand, world));
        }
    }

    /** @param what 登録しようとしたもの */
    void checkOpen(String what) {
        if (frozen) {
            throw new CrossForgeException("CF2101", "登録が締め切られたあとに、" + what + "を登録しようとしました",
                    "登録はすべて ModInitializer.onInitialize の中で行います");
        }
    }

    synchronized void addPlayerInterval(int ticks, PlayerHandler handler) {
        checkOpen("プレイヤーの処理");
        List<PlayerInterval> added = new ArrayList<>(playerIntervals);
        added.add(new PlayerInterval(ticks, handler));
        playerIntervals = List.copyOf(added);
    }

    synchronized void addLivingUse(Id item, LivingUseHandler handler) {
        if (frozen) {
            throw new CrossForgeException("CF2101", "登録が締め切られたあとに、生き物を右クリックしたときの処理を登録しようとしました: " + item,
                    "登録はすべて ModInitializer.onInitialize の中で行います");
        }
        List<LivingUseHandler> handlers = livingUses.computeIfAbsent(item, id -> new ArrayList<>());
        // バニラのアイテムは、いくつもの MOD が使ってよい
        if (!handlers.isEmpty() && !vanilla(item)) {
            throw new CrossForgeException("CF2102", "生き物を右クリックしたときの処理が、同じアイテムに 2 回登録されました: " + item,
                    "Entities.onItemUse は、アイテム 1 つにつき 1 回だけ呼びます");
        }
        handlers.add(handler);
    }

    private static boolean vanilla(Id item) {
        return item.namespace().equals("minecraft");
    }

    /** バニラのアイテムを持って、MOD の生き物を右クリックしたことを渡す。MOD のアイテムは、アイテムの側が渡すので、ここでは PASS。 */
    public UseResult useVanillaItemOnMob(CrossPlayer player, EntityBackend.LivingHost target, CrossItemStack stack, Hand hand, CrossWorld world) {
        return vanilla(stack.itemId()) ? useItemOnLiving(player, target, stack, hand, world) : UseResult.PASS;
    }

    /**
     * アイテムを持って生き物を右クリックしたことを MOD に渡す。処理の無いアイテムなら PASS。渡した窓口は、このメソッドが戻るまで有効。
     *
     * @param stack 手に持っている実物。クリエイティブモードでは、ゲームが写しを渡してくる
     */
    public UseResult useItemOnLiving(CrossPlayer player, EntityBackend.LivingHost target, CrossItemStack stack, Hand hand, CrossWorld world) {
        for (LivingUseHandler handler : livingUses.getOrDefault(stack.itemId(), List.of())) {
            try (EventScope scope = newScope()) {
                UseResult result = handler.use(new SimpleLivingUseContext(scope, player, living(scope, target), stack, hand, world));
                if (result != UseResult.PASS) {
                    return result;
                }
            }
        }
        return UseResult.PASS;
    }

    CrossLiving living(EventScope scope, EntityBackend.LivingHost host) {
        Id id = host.typeId();
        Id name = !id.namespace().equals("minecraft") ? id : renamedEntities.getOrDefault(id, Id.of("cf", id.path()));
        return scope.bind(CrossLiving.class, new SimpleEntities.Living(host, name, this, scope));
    }

    /** 渡された窓口と同じ範囲。検査していない窓口なら、返すものも検査しない。 */
    static EventScope scopeOf(Object wrapper) {
        EventScope scope = EventScope.of(wrapper);
        return scope == null ? new EventScope(null) : scope;
    }

    /** プレイヤーの定期の処理を登録した MOD があるか。無ければ、{@link #playerTick} を呼ばなくてよい。 */
    public boolean hasPlayerIntervals() {
        return !playerIntervals.isEmpty();
    }

    /** サーバーが止まったら呼ぶ。 */
    public void forgetPlayers() {
        playerAges.clear();
    }

    /**
     * プレイヤーの定期の処理を MOD に渡す。{@code player.interval} を提供するターゲットが、サーバー側で、プレイヤー 1 人につき毎 tick 1 回呼ぶ。
     *
     * @param age プレイヤーの実体の経過 tick。前と同じなら、何もしない。1.21.1 までは、離れた所へ移ったあと、地形を読み込むまで、
     *            実体が止まったまま、プレイヤーの tick だけが来る
     */
    public void playerTick(CrossWorld world, CrossPlayer player, int age) {
        Integer last = playerAges.put(player.uuid(), age);
        if (last != null && last == age) {
            return;
        }
        for (PlayerInterval interval : playerIntervals) {
            // 死んだことを知らせる画面を開いている間も、実体は tick を受ける
            if (age > 0 && age % interval.ticks() == 0 && backend.entities().get().living(player).health() > 0) {
                try (EventScope scope = newScope()) {
                    interval.handler().handle(scope.bind(CrossWorld.class, world), scope.bind(CrossPlayer.class, player));
                }
            }
        }
    }

    /** 登録を終えたアイテム。backend が、登録したときにハンドルへ入れる。 */
    public CrossItem registeredItem(Id id) {
        return new SimpleItem(id, this);
    }

    CrossItemStack createStack(Id item, int count) {
        // バニラのアイテムは、版によっては起動中でも作れる。一部のターゲットだけで動く MOD を作らせないため、どこでも断る
        if (!frozen) {
            throw new IllegalStateException("起動時の登録が終わるまで、スタックは作れません。イベントの中で作ります: " + item);
        }
        if (count < 0) {
            throw new IllegalArgumentException("スタックの個数は 0 以上です: " + item + " " + count);
        }
        CrossItemStack stack = backend.stacks().create(item, count)
                .orElseThrow(() -> new IllegalStateException("ゲームに登録されていないアイテムです: " + item));
        int limit = backend.stacks().maxStackSize(stack);
        if (count > limit) {
            throw new IllegalArgumentException("1 つの枠に重ねられる数を超えています: " + item + " " + count + "/" + limit);
        }
        return EventScope.bindToCurrent(CrossItemStack.class, stack);
    }

    /** ブロックの使用を MOD に渡す。渡した窓口は、このメソッドが戻るまで有効。 */
    public UseResult useBlock(BlockUseHandler handler, CrossPlayer player, CrossItemStack stack, Hand hand, CrossWorld world,
                              BlockPosition position) {
        try (EventScope scope = newScope()) {
            return handler.use(new SimpleBlockUseContext(scope, player, stack, hand, world, position));
        }
    }

    /** アイテムの説明に足す行。クライアントが、説明を出すたびに呼ぶ。 */
    public List<TranslatedText> tooltip(ItemDef def, CrossItemStack stack) {
        List<TranslatedText> lines = new ArrayList<>();
        try (EventScope scope = newScope()) {
            CrossItemStack shown = scope.bind(CrossItemStack.class, stack);
            def.tooltips().forEach((key, args) -> {
                List<Object> values = args.apply(shown);
                if (values != null) {
                    lines.add(new TranslatedText(key, values));
                }
            });
        }
        return lines;
    }

    /** どのアイテムの説明にも足す行。クライアントが、説明を出すたびに呼ぶ。例外を投げない。 */
    public List<TranslatedText> equipmentTooltip(CrossItemStack stack) {
        return equipment == null || stack.isEmpty() ? List.of() : equipment.tooltip(stack);
    }

    Optional<GearType> gear(Id item) {
        return Optional.ofNullable(gears.get(item));
    }

    /**
     * {@link ItemDef#colors} の色を、層の順に。色を決めていないアイテムと、色を決められないスタックでは空。
     * クライアントで、描画のたびに呼んでもよい。例外を投げない。
     */
    public int[] colors(ItemDef def, CrossItemStack stack) {
        return def.colors() == null ? new int[0] : readStack(stack.itemId(), "ItemDef.colors", stack,
                shown -> def.colors().apply(shown).stream().mapToInt(color -> color & 0xFFFFFF).toArray()).orElse(new int[0]);
    }

    /**
     * スタックから値を決める、MOD の関数を呼ぶ。データは、コマンドや改造したクライアントから、どんな値でも来る。
     * 描画と能力値の計算の中なので、例外を投げるとワールドに入れなくなる。例外と null は、空にして知らせる。
     */
    <T> Optional<T> readStack(Id item, String name, CrossItemStack stack, Function<CrossItemStack, T> function) {
        String problem;
        try (EventScope scope = newScope()) {
            T value = function.apply(scope.bind(CrossItemStack.class, stack));
            if (value != null) {
                return Optional.of(value);
            }
            problem = "null を返しました";
        } catch (RuntimeException | StackOverflowError e) {
            // 値ごとに違う文は入れない。同じ警告を 1 回だけにするため。深さの限界は、関数が maxDamage() を読むと来る
            problem = e.getClass().getSimpleName() + " を投げました" + (e.getStackTrace().length == 0 ? "" : "（" + e.getStackTrace()[0] + "）");
        }
        warnUnreadable(item, name + " が " + problem);
        return Optional.empty();
    }

    void warnUnreadable(Id item, String problem) {
        warnings.warn("CF2206", "アイテム " + item + " の " + problem, "どのデータの値でも、例外を投げずに答えるようにします。使えない値なら、stats は空、colors は白、bonuses は空の一覧を返します");
    }

    /** チェストの戦利品に足す下準備ができない。その表には足されない。 */
    public void warnChestLoot(String problem) {
        warnings.warn("CF2207", "チェストの戦利品に足す準備ができません: " + problem, "ゲームの JAR か、戦利品の表を変えるほかの MOD を調べます。そのままでも、元の戦利品は出ます");
    }

    /** サーバー側のワールドでないか、メインスレッドの外なら null。 */
    private OwnerValues ownerValues(CrossWorld world) {
        OwnerValues found = (OwnerValues) backend.worldData().get().find(world, changed -> new OwnerValues(ownerData, chunkData, changed, warnings)).orElse(null);
        if (found != null) {
            found.reportProblems();
        }
        return found;
    }

    /** クライアントから届いたバイト列を渡す。メインスレッドで呼ぶ。 */
    public void receiveFromClient(byte[] data, CrossPlayer player, CrossWorld world) {
        messages.receiveFromClient(data, player, world);
    }

    /** サーバーから届いたバイト列を渡す。メインスレッドで呼ぶ。 */
    public void receiveFromServer(byte[] data, CrossPlayer player, CrossWorld world) {
        messages.receiveFromServer(data, player, world);
    }

    EventScope newScope() {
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
        if (frozen) {
            return;
        }
        frozen = true;
        if (equipment != null) {
            equipment.listen();
        }
        if (loot != null) {
            loot.listen();
        }
    }

    /** 仮想のデータパックに入れるものが、ブロックとアイテムのほかにもあるか。{@link #freeze()} のあとに聞く。 */
    public synchronized boolean hasExtraDataFiles() {
        return !enchantments.isEmpty() || loot != null && loot.isUsed();
    }

    /** 起動時に結果の個数を調べたレシピ。"MOD ID:レシピ アイテム 個数/上限" の形。適合性テストと診断のために公開する。 */
    public synchronized List<String> checkedRecipes() {
        return new ArrayList<>(checkedRecipes);
    }

    /** 登録済みのデータキー。無ければ null。適合性テストと診断のために公開する。 */
    public synchronized DataKey<?> dataKey(Id id) {
        return dataKeys.get(id);
    }

    /** 値の表の、生き物かアイテムの行。適合性テストと診断のために公開する。 */
    public synchronized Optional<ValueRow> valueRow(Id table, Id id, boolean living) {
        return recipes.row(table, id, living);
    }

    /** 1 つの MOD から見た登録の入口。名前空間は MOD ID に固定する。 */
    private final class ModRegistrar implements Registrar, Networking, Attachments, Fluids, BlockEntities, Screens, Recipes, WorldData, Values {
        private final String modId;
        /** 状態の組み合わせが {@link #STATES_WITHOUT_BLOCK_ENTITY} を超えるブロック。 */
        private final Map<Id, Integer> manyStates = new TreeMap<>(Comparator.comparing(Id::toString));
        private final Map<Id, BlockEntityType> blockEntities = new HashMap<>();
        private final Map<Id, Handle<CrossBlock>> blocks = new HashMap<>();

        ModRegistrar(String modId) {
            this.modId = modId;
        }

        @Override
        public Handle<CrossItem> item(String path, ItemDef def) {
            return register(path, def, null);
        }

        Handle<CrossItem> gear(String path, ItemDef item, GearDef gear) {
            return register(path, item, gear);
        }

        /** @param gear ふつうのアイテムなら null */
        private Handle<CrossItem> register(String path, ItemDef def, GearDef gear) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("item", path);
                if (gear != null) {
                    GearType type = new GearType(id, gear, CrossForgeRuntime.this);
                    gears.put(id, type);
                    backend.gear().get().registerGear(id, type);
                }
                stackLimits.put(id, def.maxStackSize());
                tag(itemTags, def.tags(), id);
                return backend.registry().registerItem(id, def.copy());
            }
        }

        @Override
        public Handle<CrossItem> vanillaItem(String cfId) {
            String item = vanillaItems.getProperty(String.valueOf(cfId));
            if (item == null || item.isEmpty()) {
                throw new CrossForgeException("CF2107", "vanillaItem('" + cfId + "') は " + backend.target() + (item == null ? " の対応表にありません" : " で使えません"),
                        "対応表 items.toml にあり、このターゲットにもあるアイテムを、cf: から始めて書きます。例: cf:birch_planks");
            }
            Id id = Id.parse(item);
            return bound(id, registeredItem(id));
        }

        @Override
        public Handle<CrossBlock> block(String path, BlockDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                // 置くためのアイテムも同じ ID で登録されるので、アイテム側の重複もここで調べる
                if (def.hasItem()) {
                    claim("item", path);
                }
                Id id = claim("block", path);
                int states = countStates(id, def);
                if (states > STATES_WITHOUT_BLOCK_ENTITY) {
                    manyStates.put(id, states);
                }
                checkStates(id, def);
                if (def.hasItem()) {
                    tag(itemTags, def.tags(), id);
                }
                tag(blockTags, def.tags(), id);
                Handle<CrossBlock> handle = backend.registry().registerBlock(id, def.copy());
                blocks.put(id, handle);
                return handle;
            }
        }

        private void tag(Map<String, List<Id>> tags, List<String> names, Id id) {
            names.forEach(name -> tags.computeIfAbsent(groups.resolve(name), tag -> new ArrayList<>()).add(id));
        }

        /** 明るさと形は、ゲームがブロックを作るときにすべての状態で聞く。そこで例外にすると原因が分かりにくいので、先に全部調べる。 */
        private void checkStates(Id id, BlockDef def) {
            List<CrossBlockState> states = List.of(SimpleBlockState.initial(id, def.properties()));
            for (BlockProperty<?> property : def.properties()) {
                states = states.stream().flatMap(state -> withEach(state, property)).toList();
            }
            if (def.shape().isPresent()) {
                try {
                    // 使った項目が定義に無ければ、どの状態でも例外になる
                    def.shape().get().boxes(states.get(0));
                } catch (IllegalArgumentException e) {
                    throw new CrossForgeException("CF2106", "ブロック " + id + " の形を決められません。" + e.getMessage(),
                            "BlockShape.and には、BlockDef.property に渡したものと同じ実体を渡します");
                }
            }
            for (CrossBlockState state : states) {
                int light = def.light().applyAsInt(state);
                if (light < 0 || light > 15) {
                    throw new CrossForgeException("CF2106", "ブロックの状態 " + state + " の明るさが範囲の外です: " + light,
                            "BlockDef.light には、どの状態でも 0 から 15 を返すものを渡します");
                }
            }
        }

        private <T> Stream<CrossBlockState> withEach(CrossBlockState state, BlockProperty<T> property) {
            return property.values().stream().map(value -> state.with(property, value));
        }

        private int countStates(Id id, BlockDef def) {
            int states = 1;
            for (BlockProperty<?> property : def.properties()) {
                states *= property.values().size();
                if (states > MAX_STATES) {
                    throw new CrossForgeException("CF2106", "ブロック " + id + " の状態の組み合わせが " + MAX_STATES + " 通りを超えています",
                            "状態の項目か、項目の値を減らします。見た目に関わらない値は、BlockEntityDef.data に入れます");
                }
            }
            return states;
        }

        /** ブロックエンティティはブロックよりあとに付けるので、初期化が終わってから調べる。 */
        void checkBlockStates() {
            manyStates.keySet().removeAll(blockEntities.keySet());
            manyStates.forEach((id, states) -> {
                throw new CrossForgeException("CF2105", "ブロック " + id + " の状態は " + states + " 通りありますが、ブロックエンティティがありません",
                        "組み合わせを " + STATES_WITHOUT_BLOCK_ENTITY + " 通りまでに減らすか、BlockEntities.attach でブロックエンティティを付けます。"
                                + "1.12.2 のブロックには、これより多くの状態を保存できません");
            });
        }

        @Override
        public Handle<CrossFluid> fluid(String path, FluidDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("fluid", path);
                fluids.register(id, def.color());
                backend.fluids().get().registerFluid(id, def.copy());
                return bound(id, () -> id);
            }
        }

        @Override
        public Handle<CrossBlockEntityType> attach(Handle<CrossBlock> block, BlockEntityDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = block.id();
                if (!id.namespace().equals(modId) || !registered.contains("block " + id)) {
                    throw new CrossForgeException("CF2106", "MOD '" + modId + "' が登録していないブロックに、ブロックエンティティを付けようとしました: " + id,
                            "同じ MOD の Registrar.block が返したハンドルを渡します");
                }
                claim("blockentity", id.path());
                BlockEntityBackend target = backend.blockEntities().get();
                BlockEntityType type = new BlockEntityType(id, def.copy(), target, backend.stacks(), fluids, warnings, CrossForgeRuntime.this::newScope,
                        blockEntities);
                target.registerBlockEntity(id, type);
                blockEntities.put(id, type);
                return bound(id, type);
            }
        }

        @Override
        public Handle<CrossScreen> screen(Handle<CrossBlockEntityType> owner, ScreenDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = owner.id();
                if (!blockEntities.containsKey(id)) {
                    throw new CrossForgeException("CF2106", "MOD '" + modId + "' が登録していないブロックエンティティに、画面を付けようとしました: " + id,
                            "同じ MOD の BlockEntities.attach が返したハンドルを渡します");
                }
                claim("screen", id.path());
                SimpleScreen screen = new SimpleScreen(blockEntities.get(id), def, backend.screens().get(), backend.stacks(), screenValues, screenButton);
                backend.screens().get().registerScreen(id, screen);
                return bound(id, screen);
            }
        }

        @Override
        public Handle<RecipeKind> kind(String path, RecipeKindDef def) {
            Objects.requireNonNull(def, "def");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("recipe", path);
                return bound(id, recipes.register(id, def.copy()));
            }
        }

        @Override
        public ValueTable table(String path, String... names) {
            synchronized (CrossForgeRuntime.this) {
                return recipes.registerTable(claim("values", path), List.of(names));
            }
        }

        @Override
        public RecipeKind smelting() {
            return recipes.smelting;
        }

        @Override
        public int burnTime(CrossItemStack stack) {
            return recipes.burnTime((CrossItemStack) EventScope.unwrap(stack));
        }

        @Override
        public int burnTime(Id item) {
            return backend.stacks().create(item, 1).map(recipes::burnTime).orElse(0);
        }

        @Override
        public Optional<CrossItemStack> smeltingResult(CrossWorld world, CrossItemStack stack) {
            return recipes.smeltingResult((CrossWorld) EventScope.unwrap(world), (CrossItemStack) EventScope.unwrap(stack))
                    .map(result -> EventScope.bindToCurrent(CrossItemStack.class, result));
        }

        /** プラットフォームの実体を待たなくてよいものは、すぐに確定する。 */
        private <T> Handle<T> bound(Id id, T value) {
            DeferredHandle<T> handle = new DeferredHandle<>(id);
            handle.bind(value);
            return handle;
        }

        @Override
        public Handle<CrossBlock> vanillaBlock(String cfId) {
            CrossBlock block = vanillaBlocks.resolve(cfId);
            return bound(block.id(), block);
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

        @Override
        public <T> OwnerData<T> perOwner(String path, DataType<T> type, T defaultValue) {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(defaultValue, "defaultValue");
            synchronized (CrossForgeRuntime.this) {
                Id id = claim("ownerdata", path);
                ownerData.put(id, type);
                return new SimpleOwnerData<>(id, type, defaultValue, CrossForgeRuntime.this::ownerValues);
            }
        }

        @Override
        public <T> ChunkData<T> perChunk(String path, DataType<T> type, T defaultValue) {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(defaultValue, "defaultValue");
            synchronized (CrossForgeRuntime.this) {
                // 同じ保存に入るので、perOwner と同じ名前は使えない
                Id id = claim("ownerdata", path);
                chunkData.put(id, type);
                return new SimpleChunkData<>(id, type, defaultValue, CrossForgeRuntime.this::ownerValues, world -> backend.worldData().get().dimension(world));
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
