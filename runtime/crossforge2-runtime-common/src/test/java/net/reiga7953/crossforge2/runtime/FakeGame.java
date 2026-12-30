package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.enchantment.EnchantmentDef;
import net.reiga7953.crossforge2.api.entity.LivingKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.fluid.FluidDef;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.registry.BlockDef;
import net.reiga7953.crossforge2.api.registry.BlockMaterial;
import net.reiga7953.crossforge2.api.registry.CrossBlock;
import net.reiga7953.crossforge2.api.registry.CrossItem;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.world.BlockHit;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.api.world.SoundCategory;
import net.reiga7953.crossforge2.spi.AmountPort;
import net.reiga7953.crossforge2.spi.BlockEntityBackend;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.BlockEntityFactory;
import net.reiga7953.crossforge2.spi.BlockEntityHost;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentCore;
import net.reiga7953.crossforge2.spi.EquipmentEvent;
import net.reiga7953.crossforge2.spi.FluidBackend;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.GearCore;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.LootCore;
import net.reiga7953.crossforge2.spi.MobBackend;
import net.reiga7953.crossforge2.spi.MobCore;
import net.reiga7953.crossforge2.spi.MobFactory;
import net.reiga7953.crossforge2.spi.MobHost;
import net.reiga7953.crossforge2.spi.NetworkBackend;
import net.reiga7953.crossforge2.spi.ProjectileBackend;
import net.reiga7953.crossforge2.spi.RecipeBackend;
import net.reiga7953.crossforge2.spi.RegistryBackend;
import net.reiga7953.crossforge2.spi.SaveReader;
import net.reiga7953.crossforge2.spi.SaveWriter;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenSession;
import net.reiga7953.crossforge2.spi.SlotPort;
import net.reiga7953.crossforge2.spi.StackBackend;
import net.reiga7953.crossforge2.spi.TankPort;
import net.reiga7953.crossforge2.spi.WorldDataBackend;
import net.reiga7953.crossforge2.spi.WorldDataCore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * ブロックを置いて壊せる、偽のゲーム。MOD の単体テストからも使う。{@link #start} で MOD を初期化し、{@link #world} を共通コードに渡す。
 * {@link #put} していない場所は、読み込まれていないものとみなす。
 */
public final class FakeGame implements CrossForgeBackend, RegistryBackend, StackBackend, BlockEntityBackend, ScreenBackend, RecipeBackend,
        EntityBackend, WorldDataBackend, FluidBackend, MobBackend, GearBackend, ProjectileBackend,
        EquipmentBackend, LootBackend, EnchantmentBackend {
    static final Id AIR = Id.of("minecraft", "air");
    /** 通信で使う番号の順。 */
    private static final List<String> ITEMS = List.of("air", "iron", "gold");

    final List<String> warnings = new ArrayList<>();
    /** 登録された独自の液体と、その色。 */
    final Map<Id, Integer> registeredFluids = new HashMap<>();
    /** 登録されたブロック。 */
    final Map<Id, Handle<CrossBlock>> registered = new HashMap<>();
    final Map<Id, BlockDef> defs = new HashMap<>();
    final Map<Id, ItemDef> itemDefs = new HashMap<>();
    /** 登録されたアイテム。使うテストが、登録のあとに確定させる。 */
    final Map<Id, DeferredHandle<CrossItem>> items = new HashMap<>();
    final Map<Id, BlockEntityFactory> factories = new HashMap<>();
    final Map<Id, ScreenLayout> screens = new HashMap<>();
    final Map<BlockPosition, FakeBlock> blocks = new HashMap<>();
    /** アイテムのタグ、かまどのレシピ、燃料。 */
    final Map<Id, Set<Id>> tags = new HashMap<>();
    final Map<Id, Smelting> smelting = new HashMap<>();
    final Map<Id, Integer> burnTimes = new HashMap<>();
    /** どこで聞いても同じ、レッドストーンの強さ。 */
    int redstone;
    /** レバーなど、すべての向きに信号を出しているブロックと、その強さ。 */
    final Map<BlockPosition, Integer> redstoneSources = new HashMap<>();
    /** かまどのレシピを聞かれた回数。 */
    int smeltingCalls;
    /** ブロックエンティティの無いブロック。 */
    private final Map<BlockPosition, CrossBlockState> terrain = new HashMap<>();
    public final World world = new World();
    /** ブロックを替えようとしても断る。 */
    boolean refusesBlocks;
    /** ブロックを替えた直後に、ほかの MOD がすること。 */
    Runnable afterReplacing = () -> { };
    boolean development;
    Side side = Side.DEDICATED_SERVER;
    /** 最後に開いた画面。 */
    ScreenSession opened;
    boolean refusesScreens;
    /** クライアントが開いている画面の番号と、届いた値。 */
    int shownNumber;
    long[] shown;
    /** サーバーに送ったもの。 */
    final List<byte[]> sentToServer = new ArrayList<>();
    /** ワールドにいるもの。並びは決まっていない。 */
    final List<Animal> animals = new ArrayList<>();
    final List<Dropped> dropped = new ArrayList<>();
    /** 登録された生き物と、ワールドにいる分。 */
    final Map<Id, MobFactory> mobTypes = new HashMap<>();
    final List<FakeMob> mobs = new ArrayList<>();
    /** 弾を飛ばすテストが使う。 */
    CrossForgeRuntime runtime;
    /** 飛んでいる弾。 */
    final List<Shot> shots = new ArrayList<>();
    /** 登録された道具と武器。 */
    final Map<Id, GearCore> gears = new HashMap<>();
    /** アイテムの名前ごとの、装備の種類。 */
    final Map<String, EquipmentKind> equipmentKinds = new HashMap<>();
    /** 聞くように頼まれた装備の処理。頼まれなければ null。 */
    Set<EquipmentEvent> equipmentNeeds;
    EquipmentCore equipment;
    LootCore loot;
    /** 登録されたエンチャントと、共通部に頼むファイル。 */
    final Map<Id, EnchantmentDef> enchantments = new HashMap<>();
    EnchantmentBackend.Files enchantmentFiles = EnchantmentBackend.Files.ALL;
    /** ワールドの保存。サーバーのメインスレッドの外なら null を返す。 */
    WorldDataCore worldData;
    /** 次に worldData を作るときに読む内容。 */
    Save savedWorldData;
    int worldDataChanges;
    boolean onServerThread = true;
    /** 出した粉の粒の数、置いてある液体、あと何回育つか。 */
    int dust;
    /** 最後に粉を出した場所。 */
    Position dustAt;
    final Map<BlockPosition, Id> fluids = new HashMap<>();
    final Map<BlockPosition, Integer> crops = new HashMap<>();
    /** プレイヤーに送ったもの。 */
    final List<byte[]> sent = new ArrayList<>();

    /** MOD を初期化した、新しいゲーム。 */
    public static FakeGame start(String modId, ModInitializer mod) {
        FakeGame game = new FakeGame();
        game.runtime = new CrossForgeRuntime(game, true);
        game.runtime.initialize(modId, "2.0", mod);
        return game;
    }

    /** ブロックエンティティの無いブロックを置く。 */
    public void put(BlockPosition pos, CrossBlockState state) {
        terrain.put(pos, state);
    }

    /** 読み込まれていない場所にして、あったブロックを返す。ブロックエンティティに知らせるのは、呼び出し側が行う。 */
    Map<BlockPosition, CrossBlockState> unload(BlockPosition... positions) {
        Map<BlockPosition, CrossBlockState> removed = new HashMap<>();
        for (BlockPosition pos : positions) {
            blocks.remove(pos);
            removed.put(pos, terrain.remove(pos));
        }
        return removed;
    }

    static CrossItemStack stack(String item, int count) {
        return new Stack(Id.of("test", item), count, "");
    }

    static CrossItemStack stack(String item, int count, String data) {
        return new Stack(Id.of("test", item), count, data);
    }

    /** ブロックを置く。ブロックエンティティの読み込みと tick は、呼び出し側が行う。 */
    FakeBlock place(Handle<CrossBlock> block, BlockPosition pos) {
        FakeBlock placed = new FakeBlock(pos, block.get().defaultState());
        placed.core = factories.get(block.id()).create(placed);
        blocks.put(pos, placed);
        return placed;
    }

    /** スタックの上限は、登録したアイテムなら定義のとおり。ほかは、名前が pearl なら 16、tool なら 1、残りは 64。 */
    @Override
    public int maxStackSize(Id item) {
        if (itemDefs.containsKey(item)) {
            return itemDefs.get(item).maxStackSize();
        }
        return item.path().equals("pearl") ? 16 : item.path().equals("tool") ? 1 : 64;
    }

    @Override
    public int maxStackSize(CrossItemStack stack) {
        return maxStackSize(stack.itemId());
    }

    @Override
    public Optional<CrossItemStack> create(Id item, int count) {
        return item.path().equals("missing") ? Optional.empty() : Optional.of(new Stack(item, item.equals(AIR) ? 0 : count, ""));
    }

    @Override
    public CrossItemStack copy(CrossItemStack stack, int count) {
        return ((Stack) stack).copy(count);
    }

    @Override
    public boolean sameItemAndData(CrossItemStack a, CrossItemStack b) {
        return a.itemId().equals(b.itemId()) && ((Stack) a).data.equals(((Stack) b).data) && ((Stack) a).values.equals(((Stack) b).values);
    }

    @Override
    public void registerBlockEntity(Id block, BlockEntityFactory factory) {
        factories.put(block, factory);
    }

    @Override
    public Optional<BlockEntityCore> find(CrossWorld world, BlockPosition position) {
        // backend が受け取れるのは、自分で作った窓口だけ
        return Optional.ofNullable(((World) world).blocks().get(position)).map(block -> block.core);
    }

    @Override
    public void registerScreen(Id id, ScreenLayout layout) {
        screens.put(id, layout);
    }

    @Override
    public OptionalInt open(CrossPlayer player, BlockPosition pos, Id screen, ScreenSession session) {
        if (refusesScreens) {
            return OptionalInt.empty();
        }
        opened = session;
        return OptionalInt.of(1);
    }

    @Override
    public Optional<ScreenSession> session(CrossPlayer player, int number) {
        return ((Player) player).number == number ? Optional.of(opened) : Optional.empty();
    }

    @Override
    public CrossItemStack carried(CrossPlayer player) {
        return ((Player) player).carried;
    }

    @Override
    public int itemNumber(CrossItemStack stack) {
        return ITEMS.indexOf(stack.itemId().path());
    }

    @Override
    public Optional<long[]> values(CrossPlayer player, int number) {
        return number == shownNumber ? Optional.of(shown) : Optional.empty();
    }

    @Override
    public CrossWorld world(CrossPlayer player) {
        return ((Player) player).world;
    }

    @Override
    public boolean isSpectator(CrossPlayer player) {
        return ((Player) player).spectator;
    }

    @Override
    public Optional<Smelting> smelting(CrossWorld world, CrossItemStack input) {
        smeltingCalls++;
        return Optional.ofNullable(smelting.get(input.itemId()));
    }

    @Override
    public int burnTime(CrossItemStack stack) {
        // backend が受け取れるのは、自分で作った窓口だけ
        return burnTimes.getOrDefault(((Stack) stack).itemId(), 0);
    }

    @Override
    public Set<Id> itemsInTag(Id tag) {
        return tags.getOrDefault(tag, Set.of());
    }

    @Override
    public List<LivingHost> living(CrossWorld world, BlockPosition center, int radius) {
        return List.copyOf(((World) world).animals());
    }

    @Override
    public List<DroppedItemHost> droppedItems(CrossWorld world, BlockPosition center, int radius) {
        ((World) world).animals();
        return List.copyOf(dropped);
    }

    @Override
    public LivingHost living(CrossPlayer player) {
        return animals.stream().filter(animal -> animal.uuid.equals(((Player) player).uuid())).findFirst().get();
    }

    @Override
    public Optional<WorldDataCore> find(CrossWorld world, Function<Runnable, WorldDataCore> create) {
        if (((World) world).client || !onServerThread) {
            return Optional.empty();
        }
        if (worldData == null) {
            worldData = create.apply(() -> worldDataChanges++);
            if (savedWorldData != null) {
                worldData.load(savedWorldData);
            }
        }
        return Optional.of(worldData);
    }

    @Override
    public String dimension(CrossWorld world) {
        return ((World) world).dimension;
    }

    void dropItem(int number, Position position, CrossItemStack stack) {
        dropped.add(new Dropped(number, position, stack));
    }

    @Override
    public void register(Id id, MobFactory factory) {
        mobTypes.put(id, factory);
    }

    @Override
    public Optional<MobCore> core(LivingHost living) {
        return mobs.stream().filter(mob -> mob.body == living).findFirst().map(mob -> mob.core);
    }

    /** 空気の所にだけ出せる。 */
    @Override
    public boolean spawn(CrossWorld world, Id type, Position feet, Consumer<MobCore> init) {
        BlockPosition at = BlockPosition.of((int) Math.floor(feet.x()), (int) Math.floor(feet.y()), (int) Math.floor(feet.z()));
        if (((World) world).blockState(at).filter(state -> state.block().equals(AIR)).isEmpty()) {
            return false;
        }
        FakeMob mob = new FakeMob(type, feet);
        init.accept(mob.core);
        add(mob);
        return true;
    }

    /** 読み込まれている場所を、動いているとみなす。 */
    @Override
    public boolean launch(CrossWorld world, Position from, double x, double y, double z, int ticks, Consumer<ProjectileBackend.Core> init) {
        Shot shot = new Shot(from, Position.of(x, y, z));
        for (int i = 0; i <= ticks; i++) {
            if (((World) world).blockState(blockAt(shot.at(i))).isEmpty()) {
                return false;
            }
        }
        init.accept(shot.core);
        shots.add(shot);
        return true;
    }

    static BlockPosition blockAt(Position at) {
        return BlockPosition.of((int) Math.floor(at.x()), (int) Math.floor(at.y()), (int) Math.floor(at.z()));
    }

    /** 弾 1 つ。軸に沿って飛ぶ分だけを、正しく扱う。 */
    final class Shot implements ProjectileBackend.Host {
        final ProjectileBackend.Core core = runtime.projectile(this);
        Position position;
        final Position speed;

        Shot(Position position, Position speed) {
            this.position = position;
            this.speed = speed;
        }

        private Position at(double ticks) {
            return Position.of(position.x() + speed.x() * ticks, position.y() + speed.y() * ticks, position.z() + speed.z() * ticks);
        }

        @Override
        public CrossWorld world() {
            return world;
        }

        @Override
        public boolean canAdvance() {
            return world.blockState(blockAt(at(1))).isPresent();
        }

        @Override
        public Optional<BlockHit> clip() {
            for (double part = 0; part <= 1; part += 1 / 64.0) {
                BlockPosition pos = blockAt(at(part));
                CrossBlockState state = world.blockState(pos).orElseThrow();
                BlockDef def = defs.get(state.block());
                if (!state.block().equals(AIR) && (def == null || def.material() != BlockMaterial.PLANT)) {
                    Direction side = speed.x() != 0 ? speed.x() > 0 ? Direction.WEST : Direction.EAST
                            : speed.y() != 0 ? speed.y() > 0 ? Direction.DOWN : Direction.UP : speed.z() > 0 ? Direction.NORTH : Direction.SOUTH;
                    return Optional.of(new BlockHit(pos, side));
                }
            }
            return Optional.empty();
        }

        @Override
        public void advance() {
            position = at(1);
        }

        @Override
        public void remove() {
            if (!shots.remove(this)) {
                throw new IllegalStateException("2 回消そうとしました");
            }
        }
    }

    /** ワールドに入れる。自然に湧いたときや、コマンドで出したときも同じ。 */
    FakeMob add(FakeMob mob) {
        mobs.add(mob);
        animals.add(mob.body);
        return mob;
    }

    /** 独自の生き物 1 体。 */
    final class FakeMob implements MobHost {
        final Animal body;
        final MobCore core;
        int age;
        int sends;
        final List<CrossItemStack> drops = new ArrayList<>();
        /** 壁の向こうにいる相手。 */
        final List<LivingHost> hidden = new ArrayList<>();
        /** 部屋の高さと幅。 */
        double room = 8;
        CrossPlayer rider;
        /** 乗ったあとに降りて、まだ空中にいる人と、落下から守られた回数。 */
        CrossPlayer falling;
        int softened;

        FakeMob(Id type, Position feet) {
            body = new Animal(10_000 + mobs.size(), feet);
            body.typeId = type;
            core = mobTypes.get(type).create(this);
        }

        @Override
        public LivingHost living() {
            return body;
        }

        @Override
        public CrossWorld world() {
            return world;
        }

        @Override
        public int age() {
            return age;
        }

        @Override
        public void setAge(int ticks) {
            age = ticks;
        }

        @Override
        public boolean hasCustomName() {
            return false;
        }

        @Override
        public void syncedChanged() {
            sends++;
        }

        @Override
        public void drop(CrossItemStack stack) {
            drops.add(stack);
        }

        @Override
        public void remove() {
            mobs.remove(this);
            animals.remove(body);
            body.health = 0;
        }

        @Override
        public boolean canAttack(LivingHost target) {
            return !hidden.contains(target);
        }

        @Override
        public void strike(LivingHost target, float amount) {
            target.damage(amount);
            ((Animal) target).attacker = body;
        }

        @Override
        public void setMaxHealth(double max) {
            body.maxHealth = (float) max;
            body.health = Math.min(body.health, body.maxHealth);
        }

        @Override
        public boolean hasRoom(double dx, double dy, double dz, double width, double height) {
            return width <= room && height <= room;
        }

        @Override
        public boolean mount(CrossPlayer player) {
            rider = player;
            return true;
        }

        @Override
        public Optional<CrossPlayer> rider() {
            return Optional.ofNullable(rider);
        }

        @Override
        public boolean softenFall(UUID player) {
            if (falling == null || !falling.uuid().equals(player)) {
                return false;
            }
            softened++;
            return true;
        }
    }

    static final class Animal implements LivingHost {
        Id typeId = Id.of("minecraft", "cow");
        final UUID uuid;
        final Position position;
        LivingKind kind = LivingKind.OTHER;
        float health = 20;
        float maxHealth = 20;
        LivingHost attacker;
        int fire;
        /** 付いた効果。「ID 長さ 強さ」の形。 */
        final List<String> effects = new ArrayList<>();
        /** ダメージを受けたときに起きること。 */
        UnaryOperator<Float> onDamage = amount -> Math.max(0, health - amount);

        Animal(int number, Position position) {
            this.uuid = new UUID(0, number);
            this.position = position;
        }

        @Override
        public UUID uuid() {
            return uuid;
        }

        @Override
        public Id typeId() {
            return typeId;
        }

        @Override
        public LivingKind kind() {
            return kind;
        }

        @Override
        public Position position() {
            return position;
        }

        @Override
        public float health() {
            return health;
        }

        @Override
        public float maxHealth() {
            return maxHealth;
        }

        @Override
        public void damage(float amount) {
            health = onDamage.apply(amount);
        }

        @Override
        public void heal(float amount) {
            health = Math.min(maxHealth(), health + amount);
        }

        @Override
        public void addEffect(Id effect, int ticks, int amplifier) {
            effects.add(effect + " " + ticks + " " + amplifier);
        }

        @Override
        public Optional<LivingHost> attacker() {
            return Optional.ofNullable(attacker);
        }

        @Override
        public void ignite(int seconds) {
            fire = seconds;
        }
    }

    final class Dropped implements DroppedItemHost {
        final UUID uuid;
        final Position position;
        CrossItemStack stack;

        Dropped(int number, Position position, CrossItemStack stack) {
            this.uuid = new UUID(0, number);
            this.position = position;
            this.stack = stack;
        }

        @Override
        public UUID uuid() {
            return uuid;
        }

        @Override
        public Position position() {
            return position;
        }

        @Override
        public boolean exists() {
            return dropped.contains(this);
        }

        @Override
        public CrossItemStack stack() {
            return stack;
        }

        @Override
        public void setStack(CrossItemStack stack) {
            this.stack = stack;
        }

        @Override
        public void remove() {
            dropped.remove(this);
        }

        @Override
        public void drop(CrossItemStack stack) {
            dropItem(1_000 + dropped.size(), position, stack);
        }
    }

    public final class World extends UnusedWorld {
        boolean client;
        /** 時刻、天気、種と、上に屋根のある場所。 */
        long time;
        long gameTime;
        String dimension = "minecraft:overworld";
        boolean raining;
        long seed;
        final Set<BlockPosition> roofed = new HashSet<>();

        @Override
        public long dayTime() {
            return time;
        }

        @Override
        public long gameTime() {
            return gameTime;
        }

        @Override
        public boolean canSeeSky(BlockPosition pos) {
            return !roofed.contains(pos);
        }

        @Override
        public boolean isRaining() {
            return raining;
        }

        @Override
        public long seed() {
            if (client) {
                throw new IllegalStateException();
            }
            return seed;
        }

        /** 中身の代わりに、ブロックと同じ名前のアイテムを 1 個落とす。 */
        @Override
        public boolean breakBlock(BlockPosition pos) {
            CrossBlockState state = blockState(pos).orElse(null);
            if (client || state == null || state.block().equals(AIR) || !setBlockState(pos, SimpleBlockState.foreign(AIR, Map.of()))) {
                return false;
            }
            dropItem(1_000 + dropped.size(), pos.center(), new Stack(state.block(), 1, ""));
            return true;
        }

        List<Animal> animals() {
            return animals;
        }

        Map<BlockPosition, FakeBlock> blocks() {
            return blocks;
        }

        @Override
        public boolean isClient() {
            return client;
        }

        @Override
        public void playSound(Position pos, Handle<CrossSound> sound, SoundCategory category, float volume, float pitch) {
        }

        @Override
        public Optional<CrossBlockState> blockState(BlockPosition pos) {
            return Optional.ofNullable(blocks.containsKey(pos) ? blocks.get(pos).state() : terrain.get(pos));
        }

        @Override
        public int redstonePower(BlockPosition pos) {
            return Math.max(redstone, Arrays.stream(Direction.values()).mapToInt(side -> redstonePower(pos, side)).max().getAsInt());
        }

        @Override
        public int redstonePower(BlockPosition pos, Direction side) {
            return find(this, pos.offset(side)).map(core -> core.redstoneOutput(side.opposite())).orElse(redstoneSources.getOrDefault(pos.offset(side), 0));
        }

        @Override
        public void showDust(Position center, int rgb, int count, double spread) {
            Arguments.dust(center, rgb, count, spread);
            dust += count;
            dustAt = center;
        }

        /** 空気の所にだけ置ける。 */
        @Override
        public boolean placeFluid(BlockPosition pos, Id fluid) {
            return blockState(pos).filter(state -> state.block().equals(AIR)).isPresent() && !fluid.equals(fluids.put(pos, fluid));
        }

        @Override
        public boolean removeFluid(BlockPosition pos) {
            return fluids.remove(pos) != null;
        }

        @Override
        public boolean grow(BlockPosition pos) {
            int left = crops.getOrDefault(pos, 0);
            crops.put(pos, Math.max(0, left - 1));
            return left > 0;
        }

        private void notifyNeighbors(BlockPosition pos) {
            for (Direction side : Direction.values()) {
                find(this, pos.offset(side)).ifPresent(BlockEntityCore::neighborChanged);
            }
        }

        /** 違うブロックに替えると、ブロックエンティティは壊れる。変わったことは、隣にだけ知らせる。 */
        @Override
        public boolean setBlockState(BlockPosition pos, CrossBlockState state) {
            FakeBlock block = blocks.get(pos);
            if (refusesBlocks || state.equals(blockState(pos).orElse(null))) {
                return false;
            }
            if (block != null && block.state.block().equals(state.block())) {
                block.state = state;
                block.core.stateChanged();
            } else {
                if (block != null) {
                    blocks.remove(pos);
                    block.drops.addAll(block.core.removed());
                }
                terrain.put(pos, state);
                if (factories.containsKey(state.block())) {
                    FakeBlock placed = new FakeBlock(pos, state);
                    placed.core = factories.get(state.block()).create(placed);
                    blocks.put(pos, placed);
                }
                afterReplacing.run();
            }
            notifyNeighbors(pos);
            return true;
        }
    }

    final class FakeBlock implements BlockEntityHost {
        final BlockPosition position;
        final List<CrossItemStack> drops = new ArrayList<>();
        final Map<Direction, SlotPort> neighbors = new EnumMap<>(Direction.class);
        final Map<Direction, AmountPort> energyNeighbors = new EnumMap<>(Direction.class);
        final Map<Direction, TankPort> fluidNeighbors = new EnumMap<>(Direction.class);
        CrossBlockState state;
        BlockEntityCore core;
        int changes;
        int portChanges;
        int redstoneChanges;
        /** 最後に知らせたときに、隣が聞き返して得た、東の強さ。 */
        int toldEast;
        int sends;

        FakeBlock(BlockPosition position, CrossBlockState state) {
            this.position = position;
            this.state = state;
        }

        /** 保存して読み直した、別のブロックエンティティ。 */
        FakeBlock reload() {
            Save save = new Save();
            core.save(save.writer());
            core.unloaded();
            FakeBlock loaded = new FakeBlock(position, state);
            loaded.core = factories.get(state.block()).create(loaded);
            loaded.core.load(save);
            blocks.put(position, loaded);
            return loaded;
        }

        /** 壊したときに落ちるアイテムに写したもの。写すものが無ければ null。 */
        Save kept() {
            Save save = new Save();
            core.removed();
            if (!core.hasKept()) {
                return null;
            }
            core.saveKept(save.writer());
            return save;
        }

        @Override
        public CrossWorld world() {
            return world;
        }

        @Override
        public BlockPosition position() {
            return position;
        }

        @Override
        public CrossBlockState state() {
            return state;
        }

        @Override
        public void markChanged() {
            changes++;
        }

        @Override
        public void portsChanged() {
            portChanges++;
        }

        @Override
        public void redstoneChanged() {
            redstoneChanges++;
            toldEast = core.redstoneOutput(Direction.EAST);
            FakeGame.this.world.notifyNeighbors(position);
        }

        @Override
        public void sendToClients() {
            sends++;
        }

        @Override
        public Optional<SlotPort> itemPort(Direction side) {
            return Optional.ofNullable(neighbors.get(side)).or(() -> beside(side).flatMap(core -> core.itemPort(side.opposite())));
        }

        @Override
        public Optional<AmountPort> energyPort(Direction side) {
            return Optional.ofNullable(energyNeighbors.get(side)).or(() -> beside(side).flatMap(core -> core.energyPort(side.opposite())));
        }

        @Override
        public Optional<TankPort> fluidPort(Direction side) {
            return Optional.ofNullable(fluidNeighbors.get(side)).or(() -> beside(side).flatMap(core -> core.fluidPort(side.opposite())));
        }

        private Optional<BlockEntityCore> beside(Direction side) {
            return find(world, position.offset(side));
        }

        @Override
        public void exchange(CrossPlayer player, Hand hand, CrossItemStack result) {
            ((Player) player).held.shrink(1);
            ((Player) player).received.add(result);
        }

        @Override
        public void drop(CrossItemStack stack) {
            drops.add(stack);
        }

        @Override
        public int give(CrossPlayer player, CrossItemStack stack) {
            Player target = (Player) player;
            int given = Math.min(target.space, stack.count());
            target.space -= given;
            return given;
        }
    }

    static final class Player extends UnusedPlayer {
        CrossWorld world;
        Position position;
        boolean spectator;
        /** サーバーが覚えている、開いている画面の番号。 */
        int number;
        /** 手に持っているものと、バケツと替えて受け取ったもの。 */
        CrossItemStack held;
        CrossItemStack carried = stack("air", 0);
        final List<CrossItemStack> received = new ArrayList<>();
        UUID uuid = new UUID(0, 0);
        /** あと何個持てるか。 */
        int space;
        /** 見ているブロック、見ている向き、最後に変えた速さ、画面の下に出た文字のキー。 */
        BlockHit looked;
        Position facing = Position.of(0, 0, 1);
        Position launched;
        final List<String> messages = new ArrayList<>();
        /** 変えてはいけない場所。 */
        final Set<BlockPosition> kept = new HashSet<>();

        Player(CrossWorld world, Position position) {
            this.world = world;
            this.position = position;
        }

        @Override
        public UUID uuid() {
            return uuid;
        }

        @Override
        public String name() {
            return "player";
        }

        @Override
        public Position position() {
            return position;
        }

        @Override
        public boolean mayEdit(BlockPosition pos) {
            return !spectator && !kept.contains(pos);
        }

        @Override
        public Optional<BlockHit> lookedAtBlock(boolean fluids) {
            return Optional.ofNullable(looked);
        }

        @Override
        public Position pointInSight(double distance) {
            Arguments.sight(distance);
            return Position.of(position.x() + facing.x() * distance, position.y() + facing.y() * distance, position.z() + facing.z() * distance);
        }

        @Override
        public void launch(double x, double y, double z) {
            Arguments.speed(x, y, z);
            launched = Position.of(x, y, z);
        }

        /** 足元が空気の所にだけ移れる。 */
        @Override
        public boolean teleport(Position feet) {
            boolean free = isAir(BlockPosition.of((int) Math.floor(feet.x()), (int) Math.floor(feet.y()), (int) Math.floor(feet.z())));
            position = free ? feet : position;
            return free;
        }

        private boolean isAir(BlockPosition pos) {
            return world.blockState(pos).filter(state -> state.block().equals(AIR)).isPresent();
        }

        @Override
        public Optional<BlockPosition> placeBlock(BlockHit hit, CrossBlockState state) {
            BlockPosition pos = isAir(hit.position()) ? hit.position() : hit.position().offset(hit.side());
            if (!mayEdit(pos) || !isAir(pos) || !world.setBlockState(pos, state)) {
                return Optional.empty();
            }
            Optional.ofNullable(((World) world).blocks().get(pos)).ifPresent(block -> block.core.placed(this));
            return Optional.of(pos);
        }

        @Override
        public void showMessage(String key, Object... args) {
            messages.add(key + Arrays.toString(args));
        }
    }

    /** data は、重ねられるかを決めるデータの代わり。 */
    static final class Stack implements CrossItemStack {
        private final Id item;
        private final String data;
        /** {@link #set} で書いた値。 */
        private final Map<Id, Object> values = new HashMap<>();
        private int count;
        int damage;

        Stack(Id item, int count, String data) {
            this.item = count <= 0 ? AIR : item;
            this.data = count <= 0 ? "" : data;
            this.count = Math.max(0, count);
        }

        Stack copy(int count) {
            Stack copy = new Stack(item, count, data);
            copy.values.putAll(values);
            copy.damage = damage;
            return copy;
        }

        @Override
        public Id itemId() {
            return item;
        }

        @Override
        public int count() {
            return count;
        }

        @Override
        public boolean isEmpty() {
            return count == 0;
        }

        @Override
        public void shrink(int amount) {
            count -= Math.max(0, Math.min(amount, count));
        }

        @Override
        public <T> T get(DataKey<T> key) {
            return key.type().javaType().cast(values.getOrDefault(key.id(), key.defaultValue()));
        }

        @Override
        public <T> void set(DataKey<T> key, T value) {
            values.put(key.id(), value);
        }

        @Override
        public void remove(DataKey<?> key) {
            values.remove(key.id());
        }

        @Override
        public int damage() {
            return 0;
        }

        @Override
        public int maxDamage() {
            return 0;
        }

        @Override
        public boolean damage(int amount, CrossPlayer cause) {
            return false;
        }

        @Override
        public String toString() {
            return isEmpty() ? "-" : count + " " + item.path() + data;
        }
    }

    /** NBT の代わり。値は Long、String、CrossItemStack、Save、またはどれでもない値。 */
    static final class Save implements SaveReader {
        final Map<String, Object> values = new LinkedHashMap<>();

        Save with(String name, Object value) {
            values.put(name, value);
            return this;
        }

        private <T> Optional<T> get(String name, Class<T> type) {
            return Optional.ofNullable(values.get(name)).filter(type::isInstance).map(type::cast);
        }

        @Override
        public Set<String> names() {
            return values.keySet();
        }

        @Override
        public OptionalLong getLong(String name) {
            return get(name, Long.class).map(OptionalLong::of).orElse(OptionalLong.empty());
        }

        @Override
        public Optional<String> getString(String name) {
            return get(name, String.class);
        }

        @Override
        public Optional<CrossItemStack> getStack(String name) {
            return get(name, CrossItemStack.class);
        }

        @Override
        public Optional<SaveReader> child(String name) {
            return get(name, SaveReader.class);
        }

        SaveWriter writer() {
            return new SaveWriter() {
                @Override
                public void putLong(String name, long value) {
                    values.put(name, value);
                }

                @Override
                public void putString(String name, String value) {
                    values.put(name, value);
                }

                @Override
                public void putStack(String name, CrossItemStack stack) {
                    values.put(name, ((Stack) stack).copy(stack.count()));
                }

                @Override
                public SaveWriter child(String name) {
                    Save child = new Save();
                    values.put(name, child);
                    return child.writer();
                }

                @Override
                public void copy(SaveReader source) {
                    values.putAll(((Save) source).values);
                }
            };
        }

        @Override
        public String toString() {
            return values.toString();
        }
    }

    // ---- 登録

    @Override
    public Handle<CrossBlock> registerBlock(Id id, BlockDef def) {
        DeferredHandle<CrossBlock> handle = new DeferredHandle<>(id);
        handle.bind(SimpleBlock.of(id, def));
        registered.put(id, handle);
        defs.put(id, def);
        return handle;
    }

    @Override
    public Handle<CrossItem> registerItem(Id id, ItemDef def) {
        itemDefs.put(id, def);
        items.put(id, new DeferredHandle<>(id));
        return items.get(id);
    }

    @Override
    public Handle<CrossSound> registerSound(Id id) {
        return new DeferredHandle<>(id);
    }

    @Override
    public <T> DataKey<T> registerDataKey(Id id, DataType<T> type, T defaultValue) {
        return new SimpleDataKey<>(id, type, defaultValue);
    }

    @Override
    public CrossItemStack wrap(Object nativeStack) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Object unwrap(CrossItemStack stack) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Target target() {
        return Target.NEOFORGE_26_2;
    }

    @Override
    public int spiLevel() {
        return SPI_LEVEL;
    }

    @Override
    public Side physicalSide() {
        return side;
    }

    @Override
    public boolean isDevelopment() {
        return development;
    }

    @Override
    public void warn(String message) {
        warnings.add(message);
    }

    @Override
    public RegistryBackend registry() {
        return this;
    }

    @Override
    public StackBackend stacks() {
        return this;
    }

    @Override
    public NetworkBackend network() {
        return new NetworkBackend() {
            @Override
            public boolean sendToServer(byte[] data) {
                return sentToServer.add(data);
            }

            @Override
            public boolean sendToPlayer(CrossPlayer player, byte[] data) {
                return sent.add(data);
            }

            @Override
            public boolean sendToAll(byte[] data) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Override
    public Optional<BlockEntityBackend> blockEntities() {
        return Optional.of(this);
    }

    @Override
    public Optional<FluidBackend> fluids() {
        return Optional.of(this);
    }

    @Override
    public void registerFluid(Id id, FluidDef def) {
        registeredFluids.put(id, def.color());
    }

    @Override
    public Optional<ScreenBackend> screens() {
        return Optional.of(this);
    }

    @Override
    public Optional<RecipeBackend> recipes() {
        return Optional.of(this);
    }

    @Override
    public Optional<MobBackend> mobs() {
        return Optional.of(this);
    }

    @Override
    public Optional<ProjectileBackend> projectiles() {
        return Optional.of(this);
    }

    @Override
    public Optional<EquipmentBackend> equipment() {
        return Optional.of(this);
    }

    @Override
    public Optional<EquipmentKind> kind(CrossItemStack stack) {
        return Optional.ofNullable(equipmentKinds.get(((Stack) stack).itemId().path()));
    }

    @Override
    public void listen(Set<EquipmentEvent> needs, EquipmentCore core) {
        equipmentNeeds = needs;
        equipment = core;
    }

    @Override
    public Optional<LootBackend> loot() {
        return Optional.of(this);
    }

    @Override
    public void listen(LootCore core) {
        loot = core;
    }

    @Override
    public Map<Id, String> lootFiles() {
        return Map.of(Id.of("crossforge2", "loot_modifiers/chest_loot"), "{}");
    }

    @Override
    public Optional<EnchantmentBackend> enchantments() {
        return Optional.of(this);
    }

    @Override
    public EnchantmentBackend.Files files() {
        return enchantmentFiles;
    }

    @Override
    public void registerEnchantment(Id id, EnchantmentDef def) {
        enchantments.put(id, def);
    }

    /** 段は、スタックの data に「ID=段」で書く。 */
    @Override
    public int level(Id id, CrossItemStack stack) {
        String data = ((Stack) stack).data;
        return data.startsWith(id + "=") ? Integer.parseInt(data.substring(id.toString().length() + 1)) : 0;
    }

    @Override
    public Optional<GearBackend> gear() {
        return Optional.of(this);
    }

    @Override
    public void registerGear(Id id, GearCore core) {
        gears.put(id, core);
    }

    @Override
    public int rawDamage(CrossItemStack stack) {
        return ((Stack) stack).damage;
    }

    @Override
    public void setRawDamage(CrossItemStack stack, int damage) {
        ((Stack) stack).damage = damage;
    }

    @Override
    public Map<Id, String> dropFiles() {
        return Map.of(Id.parse("crossforge2:loot_modifiers/gear_drops"), "{}");
    }

    @Override
    public Optional<EntityBackend> entities() {
        return Optional.of(this);
    }

    @Override
    public Optional<WorldDataBackend> worldData() {
        return Optional.of(this);
    }
}
