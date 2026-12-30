package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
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
import java.util.stream.StreamSupport;

/** クライアント専用。 */
record PlatformTckGame(Minecraft client) implements TckClient {
    @Override
    public void prepare() {
        client.options.pauseOnLostFocus = false;
        client.getWindow().setWindowed(1280, 960);
    }

    @Override
    public void releaseMouse() {
        client.mouseHandler.releaseMouse();
    }

    @Override
    public void rightClick() {
        KeyMapping.click(client.options.keyUse.getKey());
    }

    @Override
    public String screenTitle() {
        Screen screen = TckClientVersion.screen(client);
        return screen == null ? "" : screen.getTitle().getString();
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
        return CrossForgeRuntime.get().backend().stacks().wrap(client.player.containerMenu.getCarried());
    }

    @Override
    public int screenNumber() {
        return client.player.containerMenu.containerId;
    }

    @Override
    public boolean checksLiving() {
        return true;
    }

    @Override
    public List<String> tooltip(int index) {
        return PlatformTckPlayer.tooltip(client.player, client.player.getInventory().getItem(index));
    }

    @Override
    public Position position() {
        return Position.of(client.player.getX(), client.player.getY(), client.player.getZ());
    }

    @Override
    public long[] screenValues() {
        return (long[]) menuField("values");
    }

    /** 前提MODの外には見せていない値なので、フィールドを直接読む。 */
    private Object menuField(String name) {
        try {
            Field field = client.player.containerMenu.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(client.player.containerMenu);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 画面が描くときと同じ関数で、文字にする。 */
    @Override
    public String screenTooltip() {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) TckClientVersion.screen(client);
        int x = (int) TckPointer.x(client) - TckPointer.left(screen);
        int y = (int) TckPointer.y(client) - TckPointer.top(screen);
        return ((ScreenLayout) menuField("layout")).tooltip(new ScreenView(screenValues(), x, y)).map(text -> {
            try {
                Method translate = Class.forName("net.reiga7953.crossforge2.runtime.platform.Texts").getDeclaredMethod("of", ScreenText.class);
                translate.setAccessible(true);
                return ((Component) translate.invoke(null, text)).getString();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }).orElse("");
    }

    /** 前提MODの外には見せていないので、フィールドを直接読む。 */
    @Override
    public int beams(BlockPosition pos) {
        BlockEntity entity = client.level.getBlockEntity(new BlockPos(pos.x(), pos.y(), pos.z()));
        if (entity == null) {
            return -1;
        }
        try {
            Class<?> type = entity.getClass();
            while (!type.getSimpleName().equals("PlatformBlockEntity")) {
                type = type.getSuperclass();
            }
            Field core = type.getDeclaredField("core");
            core.setAccessible(true);
            return ((BlockEntityCore) core.get(entity)).beams().size();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public List<Position> projectiles() {
        return shots().map(entity -> Position.of(entity.getX(), entity.getY(), entity.getZ())).collect(Collectors.toList());
    }

    @Override
    public List<String> projectileItems() {
        return shots().map(entity -> CrossForgeRuntime.get().backend().stacks().wrap(((ItemSupplier) entity).getItem()).itemId().toString())
                .collect(Collectors.toList());
    }

    private Stream<Entity> shots() {
        return StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false)
                .filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile"));
    }

    /** 前提MODの外には見せていないので、メソッドを直接呼ぶ。 */
    @Override
    public String body(BlockPosition pos) {
        return TckAnimal.body(client.level, pos);
    }

    @Override
    public String mob(BlockPosition pos) {
        for (Animal animal : client.level.getEntitiesOfClass(Animal.class, new AABB(new BlockPos(pos.x(), pos.y(), pos.z())))) {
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
    public boolean mine(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        client.gameMode.continueDestroyBlock(at, Direction.SOUTH);
        return client.level.getBlockState(at).isAir();
    }

    @Override
    public void shiftClick(int slot) {
        TckClientVersion.shiftClick(client, slot);
    }

    @Override
    public void hover(int x, int y) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) TckClientVersion.screen(client);
        TckPointer.move(client, TckPointer.left(screen) + x + 0.5, TckPointer.top(screen) + y + 0.5);
    }

    @Override
    public void click(int x, int y) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) TckClientVersion.screen(client);
        TckClientVersion.click(screen, TckPointer.left(screen) + x + 0.5, TckPointer.top(screen) + y + 0.5);
    }

    @Override
    public void closeScreen() {
        client.player.closeContainer();
    }

    @Override
    public void steer(boolean forward, boolean sneak, float yaw, float pitch) {
        client.options.keyUp.setDown(forward);
        client.options.keyShift.setDown(sneak);
        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
    }

    @Override
    public void watchFromOutside(boolean outside) {
        client.options.setCameraType(outside ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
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
        client.getConnection().send(TckRider.moved(vehicle));
        vehicle.setPos(at.x(), at.y(), at.z());
        client.getConnection().send(TckRider.moved(at.x() + distance, at.y(), at.z()));
    }

    @Override
    public void respawn() {
        client.player.respawn();
    }

    /** 接続の画面が、いまのワールドを片付ける。 */
    @Override
    public void reconnect() {
        InetSocketAddress server = (InetSocketAddress) client.getConnection().getConnection().getRemoteAddress();
        ServerData data = client.getCurrentServer();
        client.getConnection().getConnection().disconnect(client.player.getName());
        TckRider.connect(client, ServerAddress.parseString(server.getAddress().getHostAddress() + ":" + server.getPort()), data);
    }

    @Override
    public void screenshot(String name) {
        TckClientVersion.screenshot(client, name);
    }

    @Override
    public void quit() {
        client.stop();
    }
}
