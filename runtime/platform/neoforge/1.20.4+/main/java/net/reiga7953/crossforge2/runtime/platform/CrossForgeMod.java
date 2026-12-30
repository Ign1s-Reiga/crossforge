package net.reiga7953.crossforge2.runtime.platform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 前提MOD の入口。CrossForge 製 MOD の登録内容を、NeoForge のイベントに流す。 */
@Mod("crossforge2")
public final class CrossForgeMod {
    public CrossForgeMod(IEventBus modBus) {
        PlatformBackend backend = (PlatformBackend) CrossForgeRuntime.get().backend();
        backend.registration.listen(modBus);
        modBus.addListener(backend.attachments::onRegister);
        modBus.addListener(backend.network()::register);
        MobSupport.listen(modBus);
        ProjectileSupport.listen(modBus);
        RecipeCheck.listen(modBus);
        PlayerTicks.listen();
    }
}
