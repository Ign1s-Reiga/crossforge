package net.reiga7953.crossforge2.runtime.platform;

import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 前提MOD の入口。CrossForge 製 MOD の登録内容を、Forge のイベントに流す。 */
@Mod("crossforge2")
public final class CrossForgeMod {
    public CrossForgeMod(FMLJavaModLoadingContext context) {
        PlatformBackend backend = (PlatformBackend) CrossForgeRuntime.get().backend();
        backend.registration.listen(context.getModBusGroup());
        MobSupport.listen(context.getModBusGroup());
        ProjectileSupport.listen(context.getModBusGroup());
        PlayerEvent.Clone.BUS.addListener(backend.attachments::onClone);
        PlayerTicks.listen();
        RecipeFiles recipes = new RecipeFiles();
        AddReloadListenerEvent.BUS.addListener(event -> event.addListener(recipes));
        // バニラのアイテムの上限は、サーバーがデータパックを読み込むまで決まらない（26.1 から）。それより前の版でも、この時期なら調べられる
        ServerAboutToStartEvent.BUS.addListener(event -> {
            CrossForgeRuntime.get().checkRecipeResults();
            recipes.deliver(false);
        });
        // Forge は 1.21.3 から、サーバーが読み直したときに TagsUpdatedEvent を出さない。/reload の終わりは、相手を決めずに出るこのイベントで知る
        OnDatapackSyncEvent.BUS.addListener(event -> {
            if (event.getPlayer() == null) {
                recipes.deliver(true);
            }
        });
    }
}
