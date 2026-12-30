package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.level.material.PushReaction;

/** ピストンで押されたときの反応。26.3 で名前が変わった。 */
final class PushReactions {
    /** 壊れて落ちる。 */
    static final PushReaction BREAKS = PushReaction.POPPED;
    /** 押されない実体。 */
    static final PushReaction UNMOVED = PushReaction.IGNORE_ENTITY;

    private PushReactions() {
    }
}
