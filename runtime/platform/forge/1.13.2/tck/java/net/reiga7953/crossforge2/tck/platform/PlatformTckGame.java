package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiConnecting;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.network.play.client.CPacketPlayer;
import net.minecraft.network.play.client.CPacketVehicleMove;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.spi.BlockEntityCore;
import net.reiga7953.crossforge2.spi.ScreenLayout;
import net.reiga7953.crossforge2.spi.ScreenText;
import net.reiga7953.crossforge2.spi.ScreenView;
import net.reiga7953.crossforge2.tck.TckClient;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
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
        // 108 枠の画面が収まり、右上のお知らせと重ならない大きさ
        client.gameSettings.guiScale = 2;
        // LWJGL はコンパイルの依存に入っていない
        try {
            Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwSetWindowSize", long.class, int.class, int.class)
                    .invoke(null, TckWindow.of(client).getHandle(), 1280, 960);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void releaseMouse() {
        client.mouseHelper.ungrabMouse();
    }

    @Override
    public void rightClick() {
        KeyBinding.onTick(client.gameSettings.keyBindUseItem.getKey());
    }

    /** この版の画面は題名を持たないので、前提MODの画面のフィールドを直接読む。 */
    @Override
    public String screenTitle() {
        // shortcut: バニラの画面は、チェストの形だけ。ほかのバニラの画面を開く手順ができたら足す
        if (client.currentScreen instanceof GuiChest) {
            return ((ContainerChest) client.player.openContainer).getLowerChestInventory().getDisplayName().getString();
        }
        if (!(client.currentScreen instanceof GuiContainer)) {
            return "";
        }
        try {
            Field title = client.currentScreen.getClass().getDeclaredField("title");
            title.setAccessible(true);
            return ((ITextComponent) title.get(client.currentScreen)).getString();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public CrossItemStack slot(int index) {
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.openContainer.getSlot(index).getStack());
    }

    @Override
    public String itemName(int index) {
        return client.player.openContainer.getSlot(index).getStack().getDisplayName().getString();
    }

    @Override
    public CrossItemStack carried() {
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.inventory.getItemStack());
    }

    @Override
    public int screenNumber() {
        return client.player.openContainer.windowId;
    }

    /** 前提MODの外には見せていない値なので、フィールドを直接読む。 */
    @Override
    public long[] screenValues() {
        return (long[]) PlatformTck.read(client.player.openContainer, "values");
    }

    @Override
    public boolean checksLiving() {
        return true;
    }

    @Override
    public List<String> tooltip(int index) {
        return client.player.inventory.getStackInSlot(index).getTooltip(client.player, ITooltipFlag.TooltipFlags.NORMAL).stream()
                .map(PlatformTckPlayer::describe).collect(Collectors.toList());
    }

    @Override
    public Position position() {
        return Position.of(client.player.posX, client.player.posY, client.player.posZ);
    }

    @Override
    public void shiftClick(int slot) {
        client.playerController.windowClick(client.player.openContainer.windowId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }

    /** 本物のカーソルは動かさず、ゲームが登録した関数に位置だけを渡す。 */
    @Override
    public void hover(int x, int y) {
        MainWindow window = TckWindow.of(client);
        long handle = window.getHandle();
        GuiContainer screen = (GuiContainer) client.currentScreen;
        if (window.getWidth() == 0) {
            TckGlfw.size(handle, window.getFramebufferWidth(), window.getFramebufferHeight());
        }
        TckGlfw.cursor(handle, (screen.getGuiLeft() + x + 0.5) * window.getWidth() / window.getScaledWidth(),
                (screen.getGuiTop() + y + 0.5) * window.getHeight() / window.getScaledHeight());
    }

    @Override
    public void click(int x, int y) {
        GuiContainer screen = (GuiContainer) client.currentScreen;
        double mouseX = screen.getGuiLeft() + x + 0.5;
        double mouseY = screen.getGuiTop() + y + 0.5;
        screen.mouseClicked(mouseX, mouseY, 0);
        screen.mouseReleased(mouseX, mouseY, 0);
    }

    @Override
    public String screenTooltip() {
        MainWindow window = TckWindow.of(client);
        GuiContainer screen = (GuiContainer) client.currentScreen;
        int x = (int) (client.mouseHelper.getMouseX() * window.getScaledWidth() / window.getWidth()) - screen.getGuiLeft();
        int y = (int) (client.mouseHelper.getMouseY() * window.getScaledHeight() / window.getHeight()) - screen.getGuiTop();
        ScreenLayout layout = (ScreenLayout) PlatformTck.read(client.player.openContainer, "layout");
        return layout.tooltip(new ScreenView(screenValues(), x, y)).map(text -> {
            try {
                Method translate = screen.getClass().getDeclaredMethod("component", ScreenText.class);
                translate.setAccessible(true);
                return ((ITextComponent) translate.invoke(null, text)).getString();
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
    public boolean mine(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        client.playerController.onPlayerDamageBlock(at, EnumFacing.SOUTH);
        return client.world.getBlockState(at).isAir();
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
        return client.world.loadedEntityList.stream().filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && entity.isAlive());
    }

    /** 前提MODの外には見せていないので、メソッドを直接呼ぶ。 */
    @Override
    public String body(BlockPosition pos) {
        return TckAnimal.body(client.world, pos);
    }

    @Override
    public String mob(BlockPosition pos) {
        for (EntityAnimal animal : client.world.getEntitiesWithinAABB(EntityAnimal.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())))) {
            if (animal.getClass().getSimpleName().equals("CrossForgeMob")) {
                try {
                    Method synced = animal.getClass().getDeclaredMethod("synced");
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
        KeyBinding.setKeyBindState(client.gameSettings.keyBindForward.getKey(), forward);
        KeyBinding.setKeyBindState(client.gameSettings.keyBindSneak.getKey(), sneak);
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
        MainWindow window = TckWindow.of(client);
        ScreenShotHelper.saveScreenshot(client.gameDir, name, window.getFramebufferWidth(), window.getFramebufferHeight(), client.getFramebuffer(),
                message -> {
                });
    }

    @Override
    public void quit() {
        client.shutdown();
    }
}
