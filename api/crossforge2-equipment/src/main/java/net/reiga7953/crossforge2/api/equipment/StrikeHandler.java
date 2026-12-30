package net.reiga7953.crossforge2.api.equipment;


/** 当てたときの処理。{@link Equipment#onStrike} に渡す。 */
@FunctionalInterface
public interface StrikeHandler {
    void strike(StrikeContext context);
}
