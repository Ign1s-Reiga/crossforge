package net.reiga7953.crossforge2.api.equipment;


/** 掘り終えたときの処理。{@link Equipment#onBreaking} に渡す。 */
@FunctionalInterface
public interface BreakingHandler {
    void breaking(BreakingContext context);
}
