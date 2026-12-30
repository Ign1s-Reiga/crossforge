package net.reiga7953.crossforge2.api.fluid;

import net.reiga7953.crossforge2.api.Id;

/** 登録した液体。タンクやレシピでは、水や溶岩と同じように {@link #id} で指定する。 */
public interface CrossFluid {
    Id id();
}
