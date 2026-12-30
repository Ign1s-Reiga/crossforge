package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectingScreen;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IRendersAsItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.network.play.client.CMoveVehiclePacket;
import net.minecraft.network.play.client.CPlayerPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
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

import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** クライアント専用。 */
final class PlatformTckGame implements TckClient {
    private final Minecraft client;

    PlatformTckGame(Minecraft client) {
        this.client = client;
    }

    @Override
    public void prepare() {
        client.options.pauseOnLostFocus = false;
        // 108 枠の画面が収まり、右上のお知らせと重ならない大きさ
        client.options.guiScale = 2;
        // LWJGL はコンパイルの依存に入っていない
        try {
            Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwSetWindowSize", long.class, int.class, int.class)
                    .invoke(null, TckWindow.of(client).getWindow(), 1280, 960);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void releaseMouse() {
        client.mouseHandler.releaseMouse();
    }

    @Override
    public void rightClick() {
        KeyBinding.click(client.options.keyUse.getKey());
    }

    @Override
    public String screenTitle() {
        return client.screen == null ? "" : client.screen.getTitle().getString();
    }

    @Override
    public CrossItemStack slot(int index) {
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.containerMenu.getSlot(index).getItem());
    }

    @Override
    public String itemName(int index) {
        return client.player.containerMenu.getSlot(index).getItem().getHoverName().getString();
    }

    @Override
    public CrossItemStack carried() {
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.inventory.getCarried());
    }

    @Override
    public int screenNumber() {
        return client.player.containerMenu.containerId;
    }

    /** 前提MODの外には見せていない値なので、フィールドを直接読む。 */
    @Override
    public long[] screenValues() {
        return (long[]) PlatformTck.read(client.player.containerMenu, "values");
    }

    @Override
    public boolean checksLiving() {
        return true;
    }

    @Override
    public List<String> tooltip(int index) {
        return client.player.inventory.getItem(index).getTooltipLines(client.player, ITooltipFlag.TooltipFlags.NORMAL).stream()
                .map(PlatformTckPlayer::describe).collect(Collectors.toList());
    }

    @Override
    public Position position() {
        return Position.of(client.player.getX(), client.player.getY(), client.player.getZ());
    }

    @Override
    public boolean mine(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        client.gameMode.continueDestroyBlock(at, Direction.SOUTH);
        return client.level.getBlockState(at).isAir();
    }

    @Override
    public void shiftClick(int slot) {
        client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }

    /** 本物のカーソルは動かさず、ゲームが登録した関数に位置だけを渡す。 */
    @Override
    public void hover(int x, int y) {
        MainWindow window = TckWindow.of(client);
        long handle = window.getWindow();
        ContainerScreen<?> screen = (ContainerScreen<?>) client.screen;
        if (window.getScreenWidth() == 0) {
            TckGlfw.size(handle, window.getWidth(), window.getHeight());
        }
        TckGlfw.cursor(handle, (screen.getGuiLeft() + x + 0.5) * window.getScreenWidth() / window.getGuiScaledWidth(),
                (screen.getGuiTop() + y + 0.5) * window.getScreenHeight() / window.getGuiScaledHeight());
    }

    @Override
    public void click(int x, int y) {
        ContainerScreen<?> screen = (ContainerScreen<?>) client.screen;
        double mouseX = screen.getGuiLeft() + x + 0.5;
        double mouseY = screen.getGuiTop() + y + 0.5;
        screen.mouseClicked(mouseX, mouseY, 0);
        screen.mouseReleased(mouseX, mouseY, 0);
    }

    @Override
    public String screenTooltip() {
        MainWindow window = client.getWindow();
        ContainerScreen<?> screen = (ContainerScreen<?>) client.screen;
        int x = (int) (client.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth()) - screen.getGuiLeft();
        int y = (int) (client.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight()) - screen.getGuiTop();
        ScreenLayout layout = (ScreenLayout) PlatformTck.read(client.player.containerMenu, "layout");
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
        TileEntity entity = client.level.getBlockEntity(new BlockPos(pos.x(), pos.y(), pos.z()));
        return entity == null ? -1 : ((BlockEntityCore) PlatformTck.read(entity, "core")).beams().size();
    }

    @Override
    public List<Position> projectiles() {
        return shots().map(entity -> Position.of(entity.getX(), entity.getY(), entity.getZ())).collect(Collectors.toList());
    }

    @Override
    public List<String> projectileItems() {
        return shots().map(entity -> CrossForgeRuntime.get().backend().stacks().wrap(((IRendersAsItem) entity).getItem()).itemId().toString())
                .collect(Collectors.toList());
    }

    private Stream<Entity> shots() {
        return StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false)
                .filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && entity.isAlive());
    }

    /** 前提MODの外には見せていないので、メソッドを直接呼ぶ。 */
    @Override
    public String body(BlockPosition pos) {
        return TckAnimal.body(client.level, pos);
    }

    @Override
    public String mob(BlockPosition pos) {
        for (AnimalEntity animal : client.level.getEntitiesOfClass(AnimalEntity.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())))) {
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
        client.player.closeContainer();
    }

    @Override
    public void steer(boolean forward, boolean sneak, float yaw, float pitch) {
        KeyBinding.set(client.options.keyUp.getKey(), forward);
        KeyBinding.set(client.options.keyShift.getKey(), sneak);
        client.player.yRot = yaw;
        client.player.xRot = pitch;
    }

    @Override
    public void watchFromOutside(boolean outside) {
        client.options.setCameraType(outside ? PointOfView.THIRD_PERSON_BACK : PointOfView.FIRST_PERSON);
    }

    @Override
    public Optional<Position> vehicle() {
        return Optional.ofNullable(client.player.getVehicle()).map(entity -> Position.of(entity.getX(), entity.getY(), entity.getZ()));
    }

    @Override
    public float vehicleYaw() {
        return ((LivingEntity) client.player.getVehicle()).yBodyRot;
    }

    /** 乗り物の知らせは、実物から作るので、その間だけ動かす。 */
    @Override
    public void forge(double distance) {
        Entity vehicle = client.player.getVehicle();
        Position at = vehicle().get();
        vehicle.setPos(at.x() + distance, at.y(), at.z());
        client.getConnection().send(new CMoveVehiclePacket(vehicle));
        vehicle.setPos(at.x(), at.y(), at.z());
        client.getConnection().send(new CPlayerPacket.PositionPacket(at.x() + distance, at.y(), at.z(), false));
    }

    @Override
    public void respawn() {
        client.player.respawn();
    }

    /** 接続の画面が、いまのワールドを片付ける。 */
    @Override
    public void reconnect() {
        InetSocketAddress server = (InetSocketAddress) client.getConnection().getConnection().getRemoteAddress();
        client.level.disconnect();
        client.setScreen(new ConnectingScreen(new MainMenuScreen(), client, server.getAddress().getHostAddress(), server.getPort()));
    }

    @Override
    public void screenshot(String name) {
        MainWindow window = TckWindow.of(client);
        ScreenShotHelper.grab(client.gameDirectory, name, window.getWidth(), window.getHeight(), client.getMainRenderTarget(),
                message -> {
                });
    }

    @Override
    public void quit() {
        client.stop();
    }
}
