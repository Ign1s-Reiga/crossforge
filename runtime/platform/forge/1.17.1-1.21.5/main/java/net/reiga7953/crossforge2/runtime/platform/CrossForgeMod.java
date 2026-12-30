package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 前提MOD の入口。CrossForge 製 MOD の登録内容を、Forge のイベントに流す。 */
@Mod("crossforge2")
public final class CrossForgeMod {
    public CrossForgeMod() {
        PlatformBackend backend = (PlatformBackend) CrossForgeRuntime.get().backend();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        backend.registration.listen(modBus);
        MobSupport.listen(modBus);
        ProjectileSupport.listen(modBus);
        MinecraftForge.EVENT_BUS.addListener(backend.attachments::onClone);
        PlayerTicks.listen();
        RecipeCheck.listen(modBus);
    }
}
