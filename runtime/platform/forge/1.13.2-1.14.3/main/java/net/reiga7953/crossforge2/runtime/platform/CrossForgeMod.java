package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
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
        // アイテムの上限は登録の時点で決まるので、ゲームの読み込み中に調べられる。失敗は読み込みのエラーとして出る
        modBus.addListener((FMLCommonSetupEvent event) -> CrossForgeRuntime.get().checkRecipeResults());
        modBus.addListener((FMLCommonSetupEvent event) -> SharedTanks.register());
        MinecraftForge.EVENT_BUS.addListener(backend.attachments::onClone);
        OreFeature.listen(modBus);
        MinecraftForge.EVENT_BUS.addListener(TagDataPackLoader::onServerAboutToStart);
        RecipeLoader.listen();
        PlayerTicks.listen();
    }
}
