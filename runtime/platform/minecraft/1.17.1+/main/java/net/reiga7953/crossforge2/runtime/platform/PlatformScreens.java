package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
        Player user = ((PlatformPlayer) player).player();
        ScreenKind kind = kinds.get(screen);
        Component title = Levels.of(user).getBlockState(NativeValues.position(pos)).getBlock().getName();
        return user.openMenu(new SimpleMenuProvider((id, inventory, who) -> new CrossForgeMenu(kind, id, inventory, session), title));
    }

    @Override
    public CrossWorld world(CrossPlayer player) {
        return new PlatformWorld(Levels.of(((PlatformPlayer) player).player()));
    }

    @Override
    public boolean isSpectator(CrossPlayer player) {
        return ((PlatformPlayer) player).player().isSpectator();
    }

    @Override
    public Optional<ScreenSession> session(CrossPlayer player, int number) {
        return ((PlatformPlayer) player).player().containerMenu instanceof CrossForgeMenu menu && menu.containerId == number
                ? Optional.ofNullable(menu.session) : Optional.empty();
    }

    @Override
    public CrossItemStack carried(CrossPlayer player) {
        return new PlatformStack(((PlatformPlayer) player).player().containerMenu.getCarried());
    }

    @Override
    public int itemNumber(CrossItemStack stack) {
        return Item.getId(((PlatformStack) stack).stack().getItem());
    }

    /** {@link #itemNumber} の逆。知らない番号なら空のスタック。1.21.4 から、色は部品に書くので、色も書いたスタックを使う。 */
    static ItemStack item(int number) {
        return Item.byId(number).getDefaultInstance();
    }

    @Override
    public Optional<long[]> values(CrossPlayer player, int number) {
        return ((PlatformPlayer) player).player().containerMenu instanceof CrossForgeMenu menu && menu.containerId == number
                ? Optional.of(menu.values) : Optional.empty();
    }
}
