package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.fluid.FluidDef;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * API の液体の ID と、Forge の液体の対応。この版の液体の名前には名前空間が無いので、水と溶岩と、CrossForge が登録したものだけを、名前の表で引く。
 * ほかの MOD の液体は、受け渡せないものにする。実体ではなく名前で比べるのは、MOD が水の実体を差し替えられるため。
 */
final class Fluids {
    /** Forge の名前と ID。 */
    private static final Map<String, Id> IDS = new LinkedHashMap<>();
    /** 灰色の水の画像がこの版には無いので、白いコンクリートに色を掛ける。 */
    private static final ResourceLocation TEXTURE = new ResourceLocation("blocks/concrete_white");

    static {
        IDS.put("water", Id.of("minecraft", "water"));
        IDS.put("lava", Id.of("minecraft", "lava"));
    }

    private Fluids() {
    }

    /** 独自の液体を、ほかの MOD の管とタンクにつなぐために登録する。CrossForge のタンクどうしは ID だけで運ぶ。 */
    static void register(Id id, FluidDef def) {
        Fluid fluid = new Fluid(name(id), TEXTURE, TEXTURE, 0xFF000000 | def.color());
        fluid.setUnlocalizedName(NativeValues.translationKey(id));
        FluidRegistry.registerFluid(fluid);
        IDS.put(fluid.getName(), id);
    }

    private static String name(Id id) {
        return id.namespace().equals("minecraft") ? id.path() : id.namespace() + "." + id.path();
    }

    /** いずれかのタンクの口が受け取りうる液体。 */
    static Collection<Id> all() {
        return IDS.values();
    }

    /** @return 空か、受け渡せない液体か、データが付いていれば空。CrossForge の側はデータを覚えないので、受け取ると失われる */
    static Optional<Id> id(FluidStack stack) {
        return stack == null || stack.amount <= 0 || stack.tag != null ? Optional.empty() : Optional.ofNullable(IDS.get(stack.getFluid().getName()));
    }

    /** @return 量が無いか、受け渡せない液体なら null。この版は、空を null で表す */
    static FluidStack stack(Id id, int amount) {
        return amount <= 0 || !IDS.containsKey(name(id)) ? null : new FluidStack(FluidRegistry.getFluid(name(id)), amount);
    }
}
