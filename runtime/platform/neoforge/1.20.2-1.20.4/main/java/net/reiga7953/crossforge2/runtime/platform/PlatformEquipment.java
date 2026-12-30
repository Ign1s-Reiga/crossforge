package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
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
        IEventBus bus = NeoForge.EVENT_BUS;
        if (needs.contains(EquipmentEvent.BONUS)) {
            bus.addListener((LivingEquipmentChangeEvent event) -> EquipmentActions.changed(core, event.getEntity(), event.getSlot(), event.getTo()));
            bus.addListener((PlayerEvent.BreakSpeed event) ->
                    event.setNewSpeed(EquipmentActions.miningSpeed(core, event.getEntity(), event.getState(), event.getNewSpeed())));
        }
        // 説明は、クライアントだけが作る
        if (needs.contains(EquipmentEvent.TOOLTIP) && PlatformEnvironment.side() == Side.CLIENT) {
            bus.addListener((ItemTooltipEvent event) ->
                    CrossForgeRuntime.get().equipmentTooltip(new PlatformStack(event.getItemStack())).forEach(line -> event.getToolTip().add(Texts.of(line))));
        }
        if (needs.contains(EquipmentEvent.STRIKE)) {
            bus.addListener(EventPriority.LOWEST, (LivingDamageEvent event) -> EquipmentActions.strike(core, event.getSource(), event.getEntity(), event.getAmount()));
        }
        if (needs.contains(EquipmentEvent.BREAKING)) {
            bus.addListener(EventPriority.LOWEST, (BlockEvent.BreakEvent event) -> EquipmentActions.breaking(core, event.getPlayer(), event.getPos(), event.getState()));
        }
        if (needs.contains(EquipmentEvent.KILL)) {
            bus.addListener(EventPriority.LOWEST, (LivingDropsEvent event) -> EquipmentActions.kill(core, event.getSource(), event.getEntity(), event.getDrops()));
        }
        if (needs.contains(EquipmentEvent.SPAWN)) {
            SpawnedMobs spawned = new SpawnedMobs();
            bus.addListener(EventPriority.LOWEST, (EntityJoinLevelEvent event) -> spawned.joined(event.getEntity()));
            bus.addListener((TickEvent.ServerTickEvent event) -> {
                if (event.phase == TickEvent.Phase.END) {
                    spawned.tickEnd(core);
                }
            });
        }
    }
}
