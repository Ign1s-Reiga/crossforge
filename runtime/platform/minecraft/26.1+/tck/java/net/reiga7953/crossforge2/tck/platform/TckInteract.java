package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** 生き物の右クリックのうち、版で違うところ。26.1 から、体のどこかも渡す。 */
final class TckInteract {
    private TckInteract() {
    }

    static boolean use(Player player, LivingEntity target) {
        return player.interactOn(target, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction();
    }
}
