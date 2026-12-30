package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.platform.PlatformPlayer;
import net.reiga7953.crossforge2.runtime.platform.PlatformWorld;
import net.reiga7953.crossforge2.tck.TckPlayer;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * ローダーの FakePlayer は画面の操作を捨てるので、ふつうのプレイヤーを、どこにもつながっていない接続で作る。
 *
 * @param channel 偽物の通信の相手。実際のクライアントで入っているプレイヤーでは null
 */
record PlatformTckPlayer(ServerPlayer player, EmbeddedChannel channel) implements TckPlayer {
    static PlatformTckPlayer join(ServerLevel level, String name) {
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        ServerPlayer player = TckLogin.create(level, profile, connection);
        player.setGameMode(GameType.SURVIVAL);
        return new PlatformTckPlayer(player, channel);
    }

    @Override
    public void stand(BlockPosition pos) {
        player.setPos(pos.x() + 0.5, pos.y() + 1, pos.z() + 0.5);
    }

    @Override
    public void spectate(boolean spectating) {
        player.setGameMode(spectating ? GameType.SPECTATOR : GameType.SURVIVAL);
    }

    @Override
    public void adventure(boolean adventuring) {
        player.setGameMode(adventuring ? GameType.ADVENTURE : GameType.SURVIVAL);
    }

    @Override
    public void rightClick(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false);
        player.gameMode.useItemOn(player, TckLogin.level(player), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    @Override
    public int tick() {
        player.tick();
        // クラスの置き場所は版で違う
        int sent = (int) channel.outboundMessages().stream()
                .filter(packet -> packet.getClass().getSimpleName().equals("ClientboundCustomPayloadPacket")).count();
        // 送り先が無いので、たまる一方になる
        channel.outboundMessages().clear();
        return sent;
    }

    @Override
    public void tickBody() {
        player.tickCount++;
        player.doTick();
    }

    /** 種類の型は 1.20.5 で変わったので、翻訳キー（{@code effect.minecraft.speed}）から ID を求める。 */
    @Override
    public List<String> effects() {
        return player.getActiveEffects().stream().map(effect -> effect.getDescriptionId().replace("effect.", "").replaceFirst("\\.", ":")
                + " " + (effect.getAmplifier() + 1) + " " + effect.getDuration()).sorted().toList();
    }

    @Override
    public int openSlots() {
        return player.containerMenu == player.inventoryMenu ? 0 : player.containerMenu.slots.size();
    }

    @Override
    public CrossItemStack slot(int index) {
        return wrap(player.containerMenu.getSlot(index).getItem());
    }

    @Override
    public CrossItemStack carried() {
        return wrap(player.containerMenu.getCarried());
    }

    @Override
    public CrossItemStack inventory(int index) {
        return wrap(player.getInventory().getItem(index));
    }

    @Override
    public void setInventory(int index, CrossItemStack stack) {
        player.getInventory().setItem(index, (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    @Override
    public void click(int slot, int button, String type) {
        player.connection.handleContainerClick(TckClick.packet(player.containerMenu, slot, button, type));
    }

    @Override
    public void close() {
        player.connection.handleContainerClose(new ServerboundContainerClosePacket(player.containerMenu.containerId));
    }

    @Override
    public void look(float yaw, float pitch) {
        player.setYRot(yaw);
        player.setXRot(pitch);
    }

    @Override
    public void useItem() {
        player.gameMode.useItem(player, TckLogin.level(player), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    @Override
    public void useOn(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false);
        if (!player.gameMode.useItemOn(player, TckLogin.level(player), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit).consumesAction()) {
            useItem();
        }
    }

    @Override
    public boolean useOnLiving(BlockPosition pos, boolean creative) {
        LivingEntity target = livingAt(pos).get(0);
        player.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        boolean used = TckInteract.use(player, target);
        player.setGameMode(GameType.SURVIVAL);
        return used;
    }

    @Override
    public void press(int button) {
        CrossForgeRuntime.get().receiveFromClient(TckPlayer.pressed(player.containerMenu.containerId, button), new PlatformPlayer(player), new PlatformWorld(TckLogin.level(player)));
    }

    @Override
    public Position position() {
        return Position.of(player.getX(), player.getY(), player.getZ());
    }

    @Override
    public List<String> overlays() {
        List<String> shown = new ArrayList<>();
        for (Object packet : channel.outboundMessages()) {
            TckOverlay.text(packet, player).map(TckTexts::describe).ifPresent(shown::add);
        }
        return shown;
    }

    @Override
    public List<String> tooltip(int index) {
        return tooltip(player, player.getInventory().getItem(index));
    }

    static List<String> tooltip(Player player, ItemStack stack) {
        return TckTooltip.lines(stack, player).stream().map(TckTexts::describe).toList();
    }

    @Override
    public double[] attack() {
        return new double[] {player.getAttributeValue(Attributes.ATTACK_DAMAGE), player.getAttributeValue(Attributes.ATTACK_SPEED)};
    }

    @Override
    public boolean attack(BlockPosition pos, boolean creative) {
        List<LivingEntity> targets = livingAt(pos);
        // チャンクが読めても、生き物はすぐには動き始めない。その間は、前に当てたときの無敵の時間が減らない
        if (targets.isEmpty() || targets.get(0).hurtTime > 0) {
            return false;
        }
        player.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        player.attack(targets.get(0));
        player.setGameMode(GameType.SURVIVAL);
        return true;
    }

    @Override
    public CrossItemStack struckBy(BlockPosition pos) {
        ItemStack weapon = player.getMainHandItem().copy();
        weapon.getItem().hurtEnemy(weapon, player, livingAt(pos).get(0));
        return wrap(weapon);
    }

    @Override
    public double[] body() {
        return new double[] {player.getAttributeValue(Attributes.MAX_HEALTH), player.getAttributeValue(Attributes.ARMOR), player.getAttributeValue(Attributes.MOVEMENT_SPEED)};
    }

    @Override
    public void thorns(BlockPosition pos) {
        TckThorns.hurt(livingAt(pos).get(0), player);
    }

    @Override
    public void chooseEnchantment() {
        player.setGameMode(GameType.CREATIVE);
        player.containerMenu.clickMenuButton(player, 2);
        player.onEnchantmentPerformed(ItemStack.EMPTY, 0);
        player.setGameMode(GameType.SURVIVAL);
    }

    @Override
    public TckPlayer rejoin() {
        PlatformTckPlayer again = join((ServerLevel) TckLogin.level(player), player.getName().getString());
        TckVersion.load(again.player, TckVersion.save(player));
        return again;
    }

    private List<LivingEntity> livingAt(BlockPosition pos) {
        return livingAt(TckLogin.level(player), pos);
    }

    static List<LivingEntity> livingAt(Level level, BlockPosition pos) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(new BlockPos(pos.x(), pos.y(), pos.z())));
    }

    @Override
    public void breakBlock(BlockPosition pos) {
        player.gameMode.destroyBlock(new BlockPos(pos.x(), pos.y(), pos.z()));
    }

    @Override
    public void wear(int amount) {
        TckWear.hurt(player.getMainHandItem(), amount, player);
    }

    @Override
    public void rename(String name) {
        ((AnvilMenu) player.containerMenu).setItemName(name);
    }

    private static CrossItemStack wrap(ItemStack stack) {
        return CrossForgeRuntime.get().backend().stacks().wrap(stack);
    }
}
