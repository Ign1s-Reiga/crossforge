package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketPlayer;
import net.minecraft.network.play.client.CPacketVehicleMove;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MouseHelper;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;
import net.reiga7953.crossforge2.tck.TckClient;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** クライアント専用。 */
final class PlatformTckGame implements TckClient {
    private final Minecraft client;

    PlatformTckGame(Minecraft client) {
        this.client = client;
    }

    @Override
    public void prepare() {
        client.gameSettings.pauseOnLostFocus = false;
        // 108 枠の画面が収まる大きさ
        client.gameSettings.guiScale = 2;
        try {
            Display.setDisplayMode(new DisplayMode(1280, 960));
        } catch (LWJGLException e) {
            throw new IllegalStateException(e);
        }
        client.resize(1280, 960);
        // 検査の間に人がマウスを動かしても、向きが変わらず、カーソルも取らないようにする
        Mouse.setGrabbed(false);
        client.mouseHelper = new MouseHelper() {
            @Override
            public void grabMouseCursor() {
            }

            @Override
            public void ungrabMouseCursor() {
            }

            @Override
            public void mouseXYChange() {
            }
        };
    }

    @Override
    public void releaseMouse() {
        client.setIngameNotInFocus();
    }

    @Override
    public void rightClick() {
        KeyBinding.onTick(client.gameSettings.keyBindUseItem.getKeyCode());
    }

    @Override
    public String screenTitle() {
        // バニラの画面は、題名を持たず、入れ物の名前を描く。shortcut: チェストの形の画面だけ。ほかのバニラの画面を開く手順ができたら足す
        if (client.currentScreen instanceof GuiChest) {
            return ((ContainerChest) client.player.openContainer).getLowerChestInventory().getDisplayName().getUnformattedText();
        }
        return client.currentScreen instanceof GuiContainer ? (String) PlatformTck.read(client.currentScreen, "title") : "";
    }

    @Override
    public CrossItemStack slot(int index) {
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.openContainer.getSlot(index).getStack());
    }

    @Override
    public String itemName(int index) {
        return client.player.openContainer.getSlot(index).getStack().getDisplayName();
    }

    @Override
    public long[] screenValues() {
        return (long[]) PlatformTck.read(client.player.openContainer, "values");
    }

    @Override
    public boolean checksLiving() {
        return true;
    }

    /** この版の説明は、翻訳した文字列。前提MODが足す行のうち、画面に出るものだけを、キーと値に戻す。 */
    @Override
    public List<String> tooltip(int index) {
        ItemStack stack = client.player.inventory.getStackInSlot(index);
        List<String> shown = stack.getTooltip(client.player, ITooltipFlag.TooltipFlags.NORMAL);
        List<String> found = new ArrayList<>();
        EnchantmentHelper.getEnchantments(stack).forEach((enchantment, level) -> {
            if (shown.contains(enchantment.getTranslatedName(level))) {
                found.add(enchantment.getName() + "[]");
            }
        });
        CrossItemStack wrapped = CrossForgeRuntime.get().backend().stacks().wrap(stack);
        Stream.concat(stack.getItem().getClass().getName().startsWith("net.minecraft.") ? Stream.empty() : PlatformTckPlayer.tooltip(stack).stream(),
                        CrossForgeRuntime.get().equipmentTooltip(wrapped).stream())
                .filter(line -> shown.contains(I18n.format(line.key(), line.args().toArray()))).forEach(line -> found.add(line.key() + line.args()));
        return found;
    }

    @Override
    public Position position() {
        return Position.of(client.player.posX, client.player.posY, client.player.posZ);
    }

    @Override
    public boolean mine(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        client.playerController.onPlayerDamageBlock(at, EnumFacing.SOUTH);
        return client.world.isAirBlock(at);
    }

    @Override
    public void shiftClick(int slot) {
        client.playerController.windowClick(client.player.openContainer.windowId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }

    @Override
    public CrossItemStack carried() {
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.inventory.getItemStack());
    }

    @Override
    public int screenNumber() {
        return client.player.openContainer.windowId;
    }

    @Override
    public void hover(int x, int y) {
        GuiContainer screen = (GuiContainer) client.currentScreen;
        // LWJGL の y は、ウィンドウの下から数える
        mouse("handleMouseMoved", new Class<?>[] {int.class, int.class, long.class}, (screen.getGuiLeft() + x) * client.displayWidth / screen.width + 1,
                client.displayHeight - (screen.getGuiTop() + y) * client.displayHeight / screen.height - 1, 0L);
    }

    /** 押したことと離したことを、続けて受け取らせる。 */
    @Override
    public void click(int x, int y) {
        hover(x, y);
        for (byte state = 1; state >= 0; state--) {
            mouse("handleMouseButton", new Class<?>[] {byte.class, byte.class, long.class}, (byte) 0, state, 0L);
        }
    }

    /**
     * 本物のカーソルは動かさず、ウィンドウがマウスの操作を受け取る関数に、操作だけを渡す。
     * shortcut: 関数の場所は Windows の LWJGL のもの。ほかの OS で検査するときは、その OS のクラスに合わせる
     */
    private static void mouse(String name, Class<?>[] types, Object... arguments) {
        try {
            Field display = Mouse.class.getDeclaredField("implementation");
            display.setAccessible(true);
            Object mouse = PlatformTck.read(display.get(null), "mouse");
            Method method = mouse.getClass().getDeclaredMethod(name, types);
            method.setAccessible(true);
            method.invoke(mouse, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public String screenTooltip() {
        GuiContainer screen = (GuiContainer) client.currentScreen;
        int x = Mouse.getX() * screen.width / client.displayWidth - screen.getGuiLeft();
        int y = screen.height - Mouse.getY() * screen.height / client.displayHeight - 1 - screen.getGuiTop();
        ScreenLayout layout = (ScreenLayout) PlatformTck.read(client.player.openContainer, "layout");
        return layout.tooltip(new ScreenView(screenValues(), x, y)).map(text -> {
            try {
                Method translate = screen.getClass().getDeclaredMethod("translate", ScreenText.class);
                translate.setAccessible(true);
                return (String) translate.invoke(null, text);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }).orElse("");
    }

    @Override
    public int beams(BlockPosition pos) {
        TileEntity entity = client.world.getTileEntity(new BlockPos(pos.x(), pos.y(), pos.z()));
        return entity == null ? -1 : ((BlockEntityCore) PlatformTck.read(entity, "core")).beams().size();
    }

    @Override
    public List<Position> projectiles() {
        return shots().map(entity -> Position.of(entity.posX, entity.posY, entity.posZ)).collect(Collectors.toList());
    }

    @Override
    public List<String> projectileItems() {
        return shots().map(entity -> {
            try {
                Method item = entity.getClass().getDeclaredMethod("item");
                item.setAccessible(true);
                return CrossForgeRuntime.get().backend().stacks().wrap(item.invoke(entity)).itemId().toString();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }).collect(Collectors.toList());
    }

    private Stream<Entity> shots() {
        return client.world.loadedEntityList.stream().filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && !entity.isDead);
    }

    /** 前提MODの外には見せていないので、メソッドを直接呼ぶ。種類ごとのクラスの親にある。 */
    @Override
    public String body(BlockPosition pos) {
        return TckAnimal.body(client.world, pos);
    }

    @Override
    public String mob(BlockPosition pos) {
        for (EntityAnimal animal : client.world.getEntitiesWithinAABB(EntityAnimal.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())))) {
            if (animal.getClass().getSuperclass().getSimpleName().equals("CrossForgeMob")) {
                try {
                    Method synced = animal.getClass().getSuperclass().getDeclaredMethod("synced");
                    synced.setAccessible(true);
                    return (String) synced.invoke(animal);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return "";
    }

    @Override
    public void closeScreen() {
        client.player.closeScreen();
    }

    @Override
    public void steer(boolean forward, boolean sneak, float yaw, float pitch) {
        KeyBinding.setKeyBindState(client.gameSettings.keyBindForward.getKeyCode(), forward);
        KeyBinding.setKeyBindState(client.gameSettings.keyBindSneak.getKeyCode(), sneak);
        client.player.rotationYaw = yaw;
        client.player.rotationPitch = pitch;
    }

    @Override
    public void watchFromOutside(boolean outside) {
        client.gameSettings.thirdPersonView = outside ? 1 : 0;
    }

    @Override
    public Optional<Position> vehicle() {
        return Optional.ofNullable(client.player.getRidingEntity()).map(entity -> Position.of(entity.posX, entity.posY, entity.posZ));
    }

    @Override
    public float vehicleYaw() {
        return ((EntityLivingBase) client.player.getRidingEntity()).renderYawOffset;
    }

    /** 乗り物の知らせは、実物から作るので、その間だけ動かす。 */
    @Override
    public void forge(double distance) {
        Entity vehicle = client.player.getRidingEntity();
        Position at = vehicle().get();
        vehicle.setPosition(at.x() + distance, at.y(), at.z());
        client.getConnection().sendPacket(new CPacketVehicleMove(vehicle));
        vehicle.setPosition(at.x(), at.y(), at.z());
        client.getConnection().sendPacket(new CPacketPlayer.Position(at.x() + distance, at.y(), at.z(), false));
    }

    @Override
    public void respawn() {
        client.player.respawnPlayer();
    }

    /** 接続の画面が、いまのワールドを片付ける。 */
    @Override
    public void reconnect() {
        InetSocketAddress server = (InetSocketAddress) client.getConnection().getNetworkManager().getRemoteAddress();
        client.world.sendQuittingDisconnectingPacket();
        client.displayGuiScreen(new GuiConnecting(new GuiMainMenu(), client, server.getAddress().getHostAddress(), server.getPort()));
    }

    @Override
    public void screenshot(String name) {
        ScreenShotHelper.saveScreenshot(client.mcDataDir, name, client.displayWidth, client.displayHeight, client.getFramebuffer());
    }

    @Override
    public void quit() {
        client.shutdown();
    }
}
