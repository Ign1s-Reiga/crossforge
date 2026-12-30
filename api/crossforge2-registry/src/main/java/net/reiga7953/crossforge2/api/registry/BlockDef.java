package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.event.BlockUseHandler;
import net.reiga7953.crossforge2.api.world.BlockProperty;
import net.reiga7953.crossforge2.api.world.CrossBlockState;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;

/**
 * ブロックの定義。形は、{@link #shape} を指定しなければ立方体。値を積んでから Registrar に渡す。
 * 壊すと自分自身を 1 個落とす。落とさないようにするには {@link #withoutItem}。登録したあとで変えても、登録済みのブロックには影響しない。
 */
public final class BlockDef {
    private final BlockMaterial material;
    private float hardness = 1.5f;
    private float resistance = 6.0f;
    private CreativeTab creativeTab = CreativeTab.BUILDING_BLOCKS;
    private BlockUseHandler useHandler;
    private BlockSound sound;
    private ToolType tool;
    private boolean requiresTool;
    private ToolTier toolTier;
    private final List<BlockProperty<?>> properties = new ArrayList<>();
    private BlockProperty<Direction> facing;
    private Placement placement;
    private ToIntFunction<CrossBlockState> light = state -> 0;
    private BlockShape shape;
    private boolean item = true;
    private final List<String> tags = new ArrayList<>();

    private BlockDef(BlockMaterial material) {
        this.material = Objects.requireNonNull(material, "material");
        switch (material) {
            case STONE -> preset(BlockSound.STONE, ToolType.PICKAXE, true);
            case METAL -> preset(BlockSound.METAL, ToolType.PICKAXE, true);
            case WOOD -> preset(BlockSound.WOOD, ToolType.AXE, false);
            case DIRT -> preset(BlockSound.GRAVEL, ToolType.SHOVEL, false);
            case PLANT -> {
                preset(BlockSound.GRASS, ToolType.AXE, false);
                hardness = 0;
                resistance = 0;
                shape = BlockShape.box(4, 0, 4, 12, 12, 12);
            }
        }
    }

    private void preset(BlockSound sound, ToolType tool, boolean requiresTool) {
        this.sound = sound;
        this.tool = tool;
        this.requiresTool = requiresTool;
    }

    public static BlockDef create(BlockMaterial material) {
        return new BlockDef(material);
    }

    /** 同じ内容の、別の定義。共通の設定から複数のブロックを作るときに使う。 */
    public BlockDef copy() {
        BlockDef copy = new BlockDef(material);
        copy.hardness = hardness;
        copy.resistance = resistance;
        copy.creativeTab = creativeTab;
        copy.useHandler = useHandler;
        copy.sound = sound;
        copy.tool = tool;
        copy.requiresTool = requiresTool;
        copy.toolTier = toolTier;
        copy.properties.addAll(properties);
        copy.facing = facing;
        copy.placement = placement;
        copy.light = light;
        copy.shape = shape;
        copy.item = item;
        copy.tags.addAll(tags);
        return copy;
    }

    /**
     * 硬さと爆発耐性。指定しなければ石と同じ 1.5 と 6.0 で、{@link BlockMaterial#PLANT} は 0 と 0。
     */
    public BlockDef strength(float hardness, float resistance) {
        if (!(hardness >= 0 && hardness <= Float.MAX_VALUE) || !(resistance >= 0 && resistance <= Float.MAX_VALUE)) {
            throw new IllegalArgumentException("硬さと爆発耐性は 0 以上で指定します: " + hardness + ", " + resistance);
        }
        this.hardness = hardness;
        this.resistance = resistance;
        return this;
    }

    /** 並べるクリエイティブタブ。指定しなければ BUILDING_BLOCKS。 */
    public BlockDef creativeTab(CreativeTab tab) {
        this.creativeTab = Objects.requireNonNull(tab, "tab");
        return this;
    }

    /** 置いたり壊したりしたときの音。指定しなければ材質で決まる。 */
    @Requires("registry.block.properties")
    public BlockDef sound(BlockSound sound) {
        this.sound = Objects.requireNonNull(sound, "sound");
        return this;
    }

    /** 速く掘れる道具。指定しなければ材質で決まる。 */
    @Requires("registry.block.properties")
    public BlockDef tool(ToolType tool) {
        this.tool = Objects.requireNonNull(tool, "tool");
        return this;
    }

    /** true なら、{@link #tool} の道具で壊したときだけ落とす。指定しなければ材質で決まる。 */
    @Requires("registry.block.properties")
    public BlockDef requiresTool(boolean requiresTool) {
        this.requiresTool = requiresTool;
        if (!requiresTool) {
            this.toolTier = null;
        }
        return this;
    }

    /** 採るのに要る道具の等級。指定すると、{@link #tool} の道具で壊したときだけ落とすようにもなる。 */
    @Requires("registry.block.properties")
    public BlockDef toolTier(ToolTier tier) {
        this.toolTier = Objects.requireNonNull(tier, "tier");
        this.requiresTool = true;
        return this;
    }

    /**
     * 状態の項目を足す。組み合わせは 1 つのブロックにつき 1024 通りまで。16 通りを超えるブロックには、ブロックエンティティが要る。
     * 足した順も保存に関わるので、MOD を公開したあとは変えない。
     */
    @Requires("block.state")
    public BlockDef property(BlockProperty<?> property) {
        for (BlockProperty<?> other : properties) {
            if (other.name().equals(property.name())) {
                throw new IllegalArgumentException("同じ名前の状態が 2 つあります: " + property.name());
            }
        }
        properties.add(property);
        return this;
    }

    /** 状態の項目を足し、置いたときの向きを入れる。1 つのブロックに 1 回だけ。 */
    @Requires("block.state")
    public BlockDef facing(BlockProperty<Direction> property, Placement placement) {
        Objects.requireNonNull(placement, "placement");
        if (facing != null) {
            throw new IllegalArgumentException("置いたときの向きを入れる項目は 1 つだけです: " + facing.name() + ", " + property.name());
        }
        property(property);
        this.facing = property;
        this.placement = placement;
        return this;
    }

    /**
     * 状態ごとの明るさ。0 から 15。指定しなければ、どの状態でも 0。例: {@code light(state -> state.get(ACTIVE) ? 13 : 0)}
     * 登録したときにすべての状態で呼ぶので、状態だけで決まる値を返す。範囲の外の値を返すと、登録で例外になる。
     *
     * <p>状態の組み合わせが 16 通りを超えるブロックでは、明るさを決める項目を先に足す。1.12.2 では、初めの 16 通りに入らない項目の値で明るさが変わらない。
     */
    @Requires("block.light")
    public BlockDef light(ToIntFunction<CrossBlockState> level) {
        this.light = Objects.requireNonNull(level, "level");
        return this;
    }

    /**
     * 当たり判定と、選んだときの枠。指定しなければ、ブロックいっぱいの立方体。{@link BlockMaterial#PLANT} では枠だけを決め、当たり判定は無いまま。
     * 見た目は変わらないので、同じ大きさのモデルを {@code crossforge/blockstates/} で重ねる。
     * 指定すると、光を通し、隣のブロックの面を隠さず、中に居ても窒息しないブロックになる。
     */
    @Requires("block.shape")
    public BlockDef shape(BlockShape shape) {
        this.shape = Objects.requireNonNull(shape, "shape");
        return this;
    }

    /**
     * 素材の総称を付ける。ブロックと、それを置くためのアイテムの両方に付く。書き方は {@link ItemDef#tags} と同じ。例: {@code tags("cf:ores/tin")}
     */
    @Requires("registry.tag")
    public BlockDef tags(String... tags) {
        ItemDef.addTags(this.tags, tags);
        return this;
    }

    /**
     * 置くためのアイテムを登録しない。壊しても自分は落とさず、ブロックエンティティの中身だけを落とす。{@link #tags} はブロックにだけ付く。
     * 共通コードで置くブロックに使う。例: 何種類かの線のアイテムが、どれも同じ束のブロックを置く場合
     */
    @Requires("registry.block.simple")
    public BlockDef withoutItem() {
        this.item = false;
        return this;
    }

    /** 右クリックされたときの挙動。 */
    @Requires("block.interact")
    public BlockDef onUse(BlockUseHandler handler) {
        this.useHandler = Objects.requireNonNull(handler, "handler");
        return this;
    }

    public BlockMaterial material() {
        return material;
    }

    public float hardness() {
        return hardness;
    }

    public float resistance() {
        return resistance;
    }

    public CreativeTab creativeTab() {
        return creativeTab;
    }

    /** 未設定なら null。 */
    public BlockUseHandler useHandler() {
        return useHandler;
    }

    public BlockSound sound() {
        return sound;
    }

    public ToolType tool() {
        return tool;
    }

    public boolean requiresTool() {
        return requiresTool;
    }

    /** 指定していなければ空。そのときは、{@link #tool} の道具ならどの等級でも採れる。 */
    public Optional<ToolTier> toolTier() {
        return Optional.ofNullable(toolTier);
    }

    /** 状態の項目。足した順。 */
    public List<BlockProperty<?>> properties() {
        return List.copyOf(properties);
    }

    /** 状態ごとの明るさ。 */
    public ToIntFunction<CrossBlockState> light() {
        return light;
    }

    /** 置くためのアイテムも登録するか。 */
    public boolean hasItem() {
        return item;
    }

    /** 指定していなければ空で、立方体。 */
    public Optional<BlockShape> shape() {
        return Optional.ofNullable(shape);
    }

    /** 付けた総称。{@code "cf:"} で始まる、書いたままの名前。 */
    public List<String> tags() {
        return List.copyOf(tags);
    }

    /** 置いたときの向きを入れる項目。指定していなければ空。 */
    public Optional<BlockProperty<Direction>> facingProperty() {
        return Optional.ofNullable(facing);
    }

    /** {@link #facingProperty()} に入れる向きの決め方。指定していなければ空。 */
    public Optional<Placement> placement() {
        return Optional.ofNullable(placement);
    }
}
