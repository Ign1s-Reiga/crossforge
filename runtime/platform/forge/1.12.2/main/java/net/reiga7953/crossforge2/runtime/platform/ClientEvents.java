package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;

/** クライアント専用。サーバーではこのクラス自体が読み込まれない。 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = "crossforge2")
public final class ClientEvents {
    private ClientEvents() {
    }

    /** {@code ItemDef.colors} の色。 */
    @SubscribeEvent
    public static void registerColors(ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler((stack, layer) -> {
            int[] colors = CrossForgeRuntime.get().colors(((CrossForgeItem) stack.getItem()).def, new PlatformStack(stack));
            return layer < colors.length ? colors[layer] : -1;
        }, ((PlatformBackend) CrossForgeRuntime.get().backend()).registration.coloredItems());
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        Registration registration = ((PlatformBackend) CrossForgeRuntime.get().backend()).registration;
        for (Item item : registration.items()) {
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
        if (registration.blockEntities.kinds.values().stream().anyMatch(kind -> kind.factory.hasBeams())) {
            ClientRegistry.bindTileEntitySpecialRenderer(CrossForgeBlockEntity.class, new BeamRenderer());
        }
        PlatformMobs.FACTORIES.forEach((type, factory) ->
                RenderingRegistry.registerEntityRenderingHandler(type, manager -> new CrossForgeMobRenderer(manager, factory)));
        RenderingRegistry.registerEntityRenderingHandler(CrossForgeProjectile.class,
                manager -> new RenderSnowball<CrossForgeProjectile>(manager, Items.SNOWBALL, Minecraft.getMinecraft().getRenderItem()) {
                    @Override
                    public ItemStack getStackToRender(CrossForgeProjectile projectile) {
                        return projectile.item();
                    }
                });
    }
}
