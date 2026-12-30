package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IInteractionObject;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.fml.network.NetworkHooks;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenSession;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/** 画面。開くのは Forge の方法に任せる。クライアントの側は CrossForgeScreen にある。 */
final class PlatformScreens implements ScreenBackend {
    final Map<Id, ScreenKind> kinds = new LinkedHashMap<>();

    PlatformScreens() {
        // この版は、観戦モードで右クリックした IInventory を、すべてチェストとして開く。ブロックエンティティが IInventory なのは、中身を見せるためではない
        MinecraftForge.EVENT_BUS.addListener((PlayerContainerEvent.Open event) -> {
            if (event.getContainer() instanceof ContainerChest
                    && ((ContainerChest) event.getContainer()).getLowerChestInventory() instanceof CrossForgeBlockEntity) {
                event.getEntityPlayer().closeScreen();
            }
        });
    }

    @Override
    public void registerScreen(Id id, ScreenLayout layout) {
        kinds.put(id, new ScreenKind(layout));
    }

    @Override
    public OptionalInt open(CrossPlayer player, BlockPosition pos, Id screen, ScreenSession session) {
        EntityPlayer user = ((PlatformPlayer) player).player();
        ScreenKind kind = kinds.get(screen);
        // Block.getName は、この版では専用サーバーに無い
        ITextComponent title = new TextComponentTranslation(user.world.getBlockState(NativeValues.position(pos)).getBlock().getTranslationKey());
        if (!(user instanceof EntityPlayerMP)) {
            return OptionalInt.empty();
        }
        NetworkHooks.openGui((EntityPlayerMP) user, new IInteractionObject() {
            @Override
            public Container createContainer(InventoryPlayer inventory, EntityPlayer who) {
                return new CrossForgeMenu(kind, inventory, session);
            }

            /** クライアントは、この名前空間の MOD に画面を作らせる。 */
            @Override
            public String getGuiID() {
                return "crossforge2:screen";
            }

            @Override
            public ITextComponent getName() {
                return title;
            }

            @Override
            public boolean hasCustomName() {
                return false;
            }

            @Override
            public ITextComponent getCustomName() {
                return null;
            }
        }, data -> data.writeResourceLocation(Locations.of(screen)).writeTextComponent(title));
        return OptionalInt.of(user.openContainer.windowId);
    }

    @Override
    public CrossWorld world(CrossPlayer player) {
        return new PlatformWorld(((PlatformPlayer) player).player().world);
    }

    @Override
    public boolean isSpectator(CrossPlayer player) {
        return ((PlatformPlayer) player).player().isSpectator();
    }

    @Override
    public Optional<ScreenSession> session(CrossPlayer player, int number) {
        return menu(player, number).map(menu -> menu.session);
    }

    /** この版のカーソルのアイテムは、画面ではなく持ち物が持つ。 */
    @Override
    public CrossItemStack carried(CrossPlayer player) {
        return new PlatformStack(((PlatformPlayer) player).player().inventory.getItemStack());
    }

    @Override
    public int itemNumber(CrossItemStack stack) {
        return Item.getIdFromItem(((PlatformStack) stack).stack().getItem());
    }

    /** {@link #itemNumber} の逆。知らない番号なら空のスタック。 */
    static ItemStack item(int number) {
        return new ItemStack(Item.getItemById(number));
    }

    @Override
    public Optional<long[]> values(CrossPlayer player, int number) {
        return menu(player, number).map(menu -> menu.values);
    }

    private static Optional<CrossForgeMenu> menu(CrossPlayer player, int number) {
        Container menu = ((PlatformPlayer) player).player().openContainer;
        return menu instanceof CrossForgeMenu && menu.windowId == number ? Optional.of((CrossForgeMenu) menu) : Optional.empty();
    }
}
