package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.runtime.RegistrationQueue;

/** {@link Registration} のうち、イベントの受け取り方。1.21.6 で、イベントの型ごとに受け取り口が分かれた。 */
abstract class RegistrationEvents extends RegistrationQueue {
    final CreativeTabs tabs = new CreativeTabs();
    final PlatformScreens screens = new PlatformScreens();
    final PlatformBlockEntities blockEntities = new PlatformBlockEntities();

    void listen(IEventBus modBus) {
        modBus.addListener(this::onRegister);
        modBus.addListener(this::onAddPacks);
        tabs.listen(modBus);
        GearSupport.listen(modBus);
        LootSupport.listen(modBus);
        EnchantmentSupport.listen(modBus);
        if (PlatformEnvironment.side() == Side.CLIENT) {
            ClientScreens.listen(modBus, screens);
            ClientBeams.listen(modBus, blockEntities);
            ClientPlants.listen(modBus);
        }
    }

    abstract void onRegister(RegisterEvent event);

    abstract void onAddPacks(AddPackFindersEvent event);
}
