package net.reiga7953.crossforge2.api.equipment;


/** 倒したときの処理。{@link Equipment#onKill} に渡す。 */
@FunctionalInterface
public interface KillHandler {
    void kill(KillContext context);
}
