package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentCore;
import net.reiga7953.crossforge2.spi.EquipmentEvent;

import java.util.Optional;
import java.util.Set;

/** 装備の力と戦いの通知を、ゲームのイベントにつなぐ。頼まれたものだけを聞く。 */
final class PlatformEquipment implements EquipmentBackend {
    @Override
    public Optional<EquipmentKind> kind(CrossItemStack stack) {
        return EquipmentKinds.of(((PlatformStack) stack).stack());
    }

    /** ほかの MOD が決めたあとの値と、取り消されなかったものだけを見るように、通知は最後に聞く。 */
    @Override
    public void listen(Set<EquipmentEvent> needs, EquipmentCore core) {
        if (needs.contains(EquipmentEvent.BONUS)) {
            LivingEquipmentChangeEvent.BUS.addListener((LivingEquipmentChangeEvent event) -> EquipmentActions.changed(core, event.getEntity(), event.getSlot(), event.getTo()));
            PlayerEvent.BreakSpeed.BUS.addListener((PlayerEvent.BreakSpeed event) ->
                    event.setNewSpeed(EquipmentActions.miningSpeed(core, event.getEntity(), event.getState(), event.getNewSpeed())));
        }
        // 説明は、クライアントだけが作る
        if (needs.contains(EquipmentEvent.TOOLTIP) && PlatformEnvironment.side() == Side.CLIENT) {
            ItemTooltipEvent.BUS.addListener((ItemTooltipEvent event) ->
                    CrossForgeRuntime.get().equipmentTooltip(new PlatformStack(event.getItemStack())).forEach(line -> event.getToolTip().add(Texts.of(line))));
        }
        if (needs.contains(EquipmentEvent.STRIKE)) {
            LivingDamageEvent.BUS.addListener(Priority.LOWEST, (LivingDamageEvent event) -> EquipmentActions.strike(core, event.getSource(), event.getEntity(), event.getAmount()));
        }
        if (needs.contains(EquipmentEvent.BREAKING)) {
            // 壊すのを断るのは、取り消しではなく DENY。取り消しは、残りの受け口を止めるだけで、ブロックは壊れる
            BlockEvent.BreakEvent.BUS.addListener(Priority.LOWEST, (BlockEvent.BreakEvent event) -> {
                if (!event.getResult().isDenied()) {
                    EquipmentActions.breaking(core, event.getPlayer(), event.getPos(), event.getState());
                }
            });
        }
        if (needs.contains(EquipmentEvent.KILL)) {
            LivingDropsEvent.BUS.addListener(Priority.LOWEST, (LivingDropsEvent event) -> EquipmentActions.kill(core, event.getSource(), event.getEntity(), event.getDrops()));
        }
        if (needs.contains(EquipmentEvent.SPAWN)) {
            SpawnedMobs spawned = new SpawnedMobs();
            EntityJoinLevelEvent.BUS.addListener(Priority.LOWEST, (EntityJoinLevelEvent event) -> spawned.joined(event.getEntity()));
            TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post event) -> spawned.tickEnd(core));
        }
    }
}
