package net.reiga7953.crossforge2.api.recipe;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.CrossBlockEntity;

import java.util.Optional;

/** 機械のレシピの種類。 */
public interface RecipeKind {
    Id id();

    /**
     * いま入っている素材で作れるレシピ。サーバーでだけ使える。中身が変わらない間は前回の答えを返すので、毎 tick 呼んでよい。
     *
     * <p>2 つ以上のレシピに当てはまるときは、素材の種類が多いもの、同じなら ID の順で先のものを選ぶ。完成品が入るかは調べない。
     */
    Optional<MachineRecipe> find(CrossBlockEntity be, MachineIo io);
}
