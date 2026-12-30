package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenSession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/** 画面。Forge の openGui で開く。画面の番号には、接続のときに両側でそろう、ブロックの番号を使う。 */
final class PlatformScreens implements ScreenBackend, IGuiHandler {
    private final Map<Id, ScreenLayout> layouts = new HashMap<>();
    /** 開いている途中の画面。openGui は番号と座標しか渡せない。 */
    private ScreenSession opening;
    /** サーバー側で開いているもの。この版は、村人の取り引きなどを開くときに、前の画面を閉じずに替える。死んだときも、生き返るまで閉じない。 */
    private final List<CrossForgeContainer> opened = new ArrayList<>();

    @Override
    public void registerScreen(Id id, ScreenLayout layout) {
        layouts.put(id, layout);
    }

    /** openGui は、開けなかったことを知らせない。FakePlayer には何もしない。 */
    @Override
    public OptionalInt open(CrossPlayer player, BlockPosition pos, Id screen, ScreenSession session) {
        EntityPlayer user = ((PlatformPlayer) player).player();
        Object before = user.openContainer;
        opening = session;
        int number = Block.getIdFromBlock(Block.REGISTRY.getObject(NativeValues.location(screen)));
        user.openGui("crossforge2", number, user.world, pos.x(), pos.y(), pos.z());
        opening = null;
        if (user.openContainer == before || !(user.openContainer instanceof CrossForgeContainer)) {
            return OptionalInt.empty();
        }
        opened.add((CrossForgeContainer) user.openContainer);
        return OptionalInt.of(user.openContainer.windowId);
    }

    void serverTick() {
        opened.removeIf(CrossForgeContainer::leave);
    }

    @Override
    public Object getServerGuiElement(int number, EntityPlayer player, World world, int x, int y, int z) {
        return new CrossForgeContainer(layout(number), player.inventory, opening);
    }

    @Override
    public Object getClientGuiElement(int number, EntityPlayer player, World world, int x, int y, int z) {
        return new CrossForgeScreen(new CrossForgeContainer(layout(number), player.inventory, null), Block.getBlockById(number).getLocalizedName());
    }

    private ScreenLayout layout(int number) {
        return layouts.get(NativeValues.id(Block.getBlockById(number).getRegistryName()));
    }

    @Override
    public CrossWorld world(CrossPlayer player) {
        return new PlatformWorld(((PlatformPlayer) player).player().world);
    }

    @Override
    public boolean isSpectator(CrossPlayer player) {
        return ((PlatformPlayer) player).player().isSpectator();
    }

    private static Optional<CrossForgeContainer> current(CrossPlayer player, int number) {
        Object open = ((PlatformPlayer) player).player().openContainer;
        return open instanceof CrossForgeContainer && ((CrossForgeContainer) open).windowId == number
                ? Optional.of((CrossForgeContainer) open) : Optional.empty();
    }

    @Override
    public Optional<ScreenSession> session(CrossPlayer player, int number) {
        return current(player, number).map(container -> container.session);
    }

    @Override
    public CrossItemStack carried(CrossPlayer player) {
        return new PlatformStack(((PlatformPlayer) player).player().inventory.getItemStack());
    }

    /** 種類をメタデータ値で分けるアイテムがあるので、上の 15 ビットに入れる。アイテムの番号は 31999 まで。 */
    @Override
    public int itemNumber(CrossItemStack stack) {
        ItemStack item = ((PlatformStack) stack).stack();
        return Item.getIdFromItem(item.getItem()) | (item.getHasSubtypes() ? (item.getMetadata() & 0x7FFF) << 16 : 0);
    }

    /** {@link #itemNumber} の逆。知らない番号なら空のスタック。 */
    static ItemStack item(int number) {
        Item item = Item.getItemById(number & 0xFFFF);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, 1, number >>> 16);
    }

    @Override
    public Optional<long[]> values(CrossPlayer player, int number) {
        return current(player, number).map(container -> container.values);
    }
}
