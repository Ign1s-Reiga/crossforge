package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.inventory.ContainerChest;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** 前提MOD の入口。版は version.properties にある。 */
@Mod(modid = "crossforge2", name = "CrossForge 2", acceptedMinecraftVersions = "[1.12.2]")
public final class CrossForgeMod {
    private final PlatformBackend backend = (PlatformBackend) CrossForgeRuntime.get().backend();

    public CrossForgeMod() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(backend.registration);
        MinecraftForge.EVENT_BUS.register(backend.attachments);
        MinecraftForge.EVENT_BUS.register(backend.mobs);
        MinecraftForge.EVENT_BUS.register(backend.projectiles);
        MinecraftForge.EVENT_BUS.register(backend.enchantments);
        NetworkRegistry.INSTANCE.registerGuiHandler("crossforge2", backend.screens);
    }

    /** 全 MOD の初期化とアイテムの登録が済んだあとで、バニラのアイテムを作るレシピの結果を調べる。 */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        CrossForgeRuntime.get().checkRecipeResults();
        // ほかの MOD の鉱石辞書も出そろっている
        CrossForgeRuntime.get().smeltingRecipes().forEach(recipe -> Smelting.register(recipe, backend));
        GameRegistry.registerWorldGenerator(new OreGenerator(), 0);
        backend.mobs.addSpawns();
        backend.registration.gears.listen();
        if (backend.registration.usesHoes()) {
            MinecraftForge.EVENT_BUS.register(new HoeSupport());
        }
    }

    /** 鉱石辞書への登録は、ほかの MOD が postInit までに行う。 */
    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        CrossForgeRuntime.get().reloadRecipes(RecipeFiles.read());
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        CrossForgeRuntime.get().forgetPlayers();
    }

    /** この版は、観戦モードで右クリックした IInventory を、すべてチェストとして開く。ブロックエンティティが IInventory なのは、中身を見せるためではない。 */
    @SubscribeEvent
    public void onOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof ContainerChest
                && ((ContainerChest) event.getContainer()).getLowerChestInventory() instanceof CrossForgeBlockEntity) {
            event.getEntityPlayer().closeScreen();
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            backend.screens.serverTick();
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.side == Side.SERVER && CrossForgeRuntime.get().hasPlayerIntervals()) {
            CrossForgeRuntime.get().playerTick(new PlatformWorld(event.player.world), new PlatformPlayer(event.player), event.player.ticksExisted);
        }
    }

    /** onChunkUnload が呼ばれるのは次の tick で、もうチャンクが無い。MOD の処理が状態を読めるように、外れる前に知らせる。 */
    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        for (TileEntity entity : event.getChunk().getTileEntityMap().values()) {
            if (entity instanceof CrossForgeBlockEntity) {
                ((CrossForgeBlockEntity) entity).unloaded();
            }
        }
    }
}
