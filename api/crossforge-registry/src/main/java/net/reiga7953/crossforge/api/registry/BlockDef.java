package net.reiga7953.crossforge.api.registry;

import net.reiga7953.crossforge.api.Requires;
import net.reiga7953.crossforge.api.event.BlockUseHandler;

import java.util.Objects;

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

    private BlockDef(BlockMaterial material) {
        this.material = Objects.requireNonNull(material, "material");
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
        return copy;
    }

    /**
     * 硬さと爆発耐性。指定しなければ石と同じ 1.5 と 6.0。
     * どちらも現代版の数値で指定する。1.12.2 の setResistance とは単位が違い、ランタイムが換算する。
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
}
