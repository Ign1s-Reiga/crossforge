package net.reiga7953.crossforge2.api.registry;

import net.reiga7953.crossforge2.api.Requires;
import net.reiga7953.crossforge2.api.event.BlockUseHandler;

import java.util.Objects;
import java.util.Optional;

/**
 * 状態を持たない立方体のブロックの定義。値を積んでから Registrar に渡す。
 * 壊すと自分自身を 1 個落とす。登録したあとで変えても、登録済みのブロックには影響しない。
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

    private BlockDef(BlockMaterial material) {
        this.material = Objects.requireNonNull(material, "material");
        switch (material) {
            case STONE -> preset(BlockSound.STONE, ToolType.PICKAXE, true);
            case METAL -> preset(BlockSound.METAL, ToolType.PICKAXE, true);
            case WOOD -> preset(BlockSound.WOOD, ToolType.AXE, false);
            case DIRT -> preset(BlockSound.GRAVEL, ToolType.SHOVEL, false);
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
        return copy;
    }

    /**
     * 硬さと爆発耐性。指定しなければ石と同じ 1.5 と 6.0。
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
}
