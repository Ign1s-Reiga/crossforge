package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.SimpleNamedContainerProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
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

/** 画面。種類ごとにバニラのメニューを 1 つ登録し、開くのもバニラの方法に任せる。クライアントの側は CrossForgeScreen にある。 */
final class PlatformScreens implements ScreenBackend {
    final Map<Id, ScreenKind> kinds = new LinkedHashMap<>();

    @Override
    public void registerScreen(Id id, ScreenLayout layout) {
        kinds.put(id, new ScreenKind(layout));
    }

    @Override
    public OptionalInt open(CrossPlayer player, BlockPosition pos, Id screen, ScreenSession session) {
        PlayerEntity user = ((PlatformPlayer) player).player();
        ScreenKind kind = kinds.get(screen);
        // Block.getName は、この版では専用サーバーに無い
        ITextComponent title = new TranslationTextComponent(user.world.getBlockState(NativeValues.position(pos)).getBlock().getTranslationKey());
        return user.openContainer(new SimpleNamedContainerProvider((id, inventory, who) -> new CrossForgeMenu(kind, id, inventory, session), title));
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
