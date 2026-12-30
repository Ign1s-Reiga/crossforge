package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.RepairContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.PacketDirection;
import net.minecraft.network.play.ServerPlayNetHandler;
import net.minecraft.network.play.client.CClickWindowPacket;
import net.minecraft.network.play.client.CCloseWindowPacket;
import net.minecraft.network.play.client.CConfirmTransactionPacket;
import net.minecraft.network.play.server.SChatPacket;
import net.minecraft.network.play.server.SCustomPayloadPlayPacket;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.platform.PlatformPlayer;
import net.reiga7953.crossforge2.runtime.platform.PlatformWorld;
import net.reiga7953.crossforge2.tck.TckPlayer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** ローダーの FakePlayer は画面の操作を捨てるので、ふつうのプレイヤーを、どこにもつながっていない接続で作る。 */
final class PlatformTckPlayer implements TckPlayer {
    private final ServerPlayerEntity player;
    /** 偽物の通信の相手。実際のクライアントで入っているプレイヤーでは null。 */
    private final EmbeddedChannel channel;

    PlatformTckPlayer(ServerPlayerEntity player, EmbeddedChannel channel) {
        this.player = player;
        this.channel = channel;
    }

    static PlatformTckPlayer join(ServerWorld level, String name) {
        NetworkManager connection = new NetworkManager(PacketDirection.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        ServerPlayerEntity player = new ServerPlayerEntity(level.getServer(), level, profile, new PlayerInteractionManager(level));
        new ServerPlayNetHandler(level.getServer(), connection, player);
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
        player.gameMode.useItemOn(player, player.level, player.getMainHandItem(), Hand.MAIN_HAND, TckVersion.hit(at, Direction.UP));
    }

    @Override
    public int tick() {
        player.tick();
        int sent = (int) channel.outboundMessages().stream().filter(packet -> packet instanceof SCustomPayloadPlayPacket).count();
        // 送り先が無いので、たまる一方になる
        channel.outboundMessages().clear();
        return sent;
    }

    @Override
    public void tickBody() {
        player.tickCount++;
        player.doTick();
    }

    @Override
    public List<String> effects() {
        return player.getActiveEffects().stream()
                .map(effect -> effect.getEffect().getRegistryName() + " " + (effect.getAmplifier() + 1) + " " + effect.getDuration())
                .sorted().collect(Collectors.toList());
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
        return wrap(player.inventory.getCarried());
    }

    @Override
    public CrossItemStack inventory(int index) {
        return wrap(player.inventory.getItem(index));
    }

    @Override
    public void setInventory(int index, CrossItemStack stack) {
        player.inventory.setItem(index, (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    /** クライアントの予想は空にしておく。予想が違うと、サーバーは中身を送り直し、クライアントの返事が来るまで次の操作を受け付けない。 */
    @Override
    public void click(int slot, int button, String type) {
        Container menu = player.containerMenu;
        player.connection.handleContainerClick(receive(new CClickWindowPacket(), out -> {
            out.writeByte(menu.containerId);
            out.writeShort(slot);
            out.writeByte(button);
            out.writeShort(1);
            out.writeEnum(ClickType.valueOf(type));
            out.writeItem(ItemStack.EMPTY);
        }));
        if (!menu.isSynched(player)) {
            player.connection.handleContainerAck(receive(new CConfirmTransactionPacket(), out -> {
                out.writeByte(menu.containerId);
                out.writeShort(1);
                out.writeByte(1);
            }));
        }
        // 1 回ごとに画面の中身がすべて届く。数えるのは MOD の通信だけ
        if (channel != null) {
            channel.outboundMessages().removeIf(packet -> !(packet instanceof SCustomPayloadPlayPacket));
        }
    }

    @Override
    public void close() {
        int number = player.containerMenu.containerId;
        player.connection.handleContainerClose(receive(new CCloseWindowPacket(), out -> out.writeByte(number)));
    }

    @Override
    public void look(float yaw, float pitch) {
        player.yRot = yaw;
        player.xRot = pitch;
    }

    @Override
    public void useItem() {
        player.gameMode.useItem(player, player.level, player.getMainHandItem(), Hand.MAIN_HAND);
    }

    @Override
    public void useOn(BlockPosition pos) {
        BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
        if (!player.gameMode.useItemOn(player, player.level, player.getMainHandItem(), Hand.MAIN_HAND, TckVersion.hit(at, Direction.UP)).consumesAction()) {
            useItem();
        }
    }

    @Override
    public boolean useOnLiving(BlockPosition pos, boolean creative) {
        LivingEntity target = livingAt(pos).get(0);
        player.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        boolean used = player.interactOn(target, Hand.MAIN_HAND).consumesAction();
        player.setGameMode(GameType.SURVIVAL);
        return used;
    }

    @Override
    public void press(int button) {
        CrossForgeRuntime.get().receiveFromClient(TckPlayer.pressed(player.containerMenu.containerId, button), new PlatformPlayer(player), new PlatformWorld(player.level));
    }

    @Override
    public Position position() {
        return Position.of(player.getX(), player.getY(), player.getZ());
    }

    /** 文字を返すメソッドはクライアントにしか無いので、送るときのバイト列から読む。 */
    @Override
    public List<String> overlays() {
        List<String> shown = new ArrayList<>();
        for (Object packet : channel.outboundMessages()) {
            if (packet instanceof SChatPacket && ((SChatPacket) packet).getType() == ChatType.GAME_INFO) {
                PacketBuffer data = new PacketBuffer(Unpooled.buffer());
                try {
                    ((SChatPacket) packet).write(data);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                shown.add(describe(data.readComponent()));
            }
        }
        return shown;
    }

    /** この版のサーバーには、説明を集めるメソッドが無いので、前提MODが足す行だけを聞く。集めたものは、クライアントで調べる。 */
    @Override
    public List<String> tooltip(int index) {
        ItemStack stack = player.inventory.getItem(index);
        List<String> lines = new ArrayList<>();
        EnchantmentHelper.getEnchantments(stack).keySet().forEach(enchantment -> lines.add(enchantment.getDescriptionId() + "[]"));
        if (stack.getItem().getClass().getName().startsWith("net.minecraft.")) {
            return lines;
        }
        ItemDef def = (ItemDef) PlatformTck.read(stack.getItem(), "def");
        CrossForgeRuntime.get().tooltip(def, wrap(stack)).forEach(line -> lines.add(line.key() + line.args()));
        return lines;
    }

    @Override
    public double[] attack() {
        return new double[] {player.getAttributeValue(Attributes.ATTACK_DAMAGE), player.getAttributeValue(Attributes.ATTACK_SPEED)};
    }

    @Override
    public double[] body() {
        return new double[] {player.getAttributeValue(Attributes.MAX_HEALTH), player.getAttributeValue(Attributes.ARMOR), player.getAttributeValue(Attributes.MOVEMENT_SPEED)};
    }

    @Override
    public void thorns(BlockPosition pos) {
        livingAt(pos).get(0).hurt(DamageSource.thorns(player), 2);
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
        PlatformTckPlayer again = join((ServerWorld) player.level, player.getGameProfile().getName());
        again.player.load(player.saveWithoutId(new CompoundNBT()));
        return again;
    }

    @Override
    public boolean attack(BlockPosition pos, boolean creative) {
        List<LivingEntity> targets = livingAt(pos);
        // チャンクが読めても、生き物はすぐには動き始めない。その間は、前に当てたときの無敵の時間が減らない
        if (targets.isEmpty() || targets.get(0).invulnerableTime > 0) {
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

    private List<LivingEntity> livingAt(BlockPosition pos) {
        return livingAt(player.level, pos);
    }

    static List<LivingEntity> livingAt(World level, BlockPosition pos) {
        return level.getEntitiesOfClass(LivingEntity.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())));
    }

    @Override
    public void breakBlock(BlockPosition pos) {
        player.gameMode.destroyBlock(new BlockPos(pos.x(), pos.y(), pos.z()));
    }

    @Override
    public void wear(int amount) {
        player.getMainHandItem().hurtAndBreak(amount, player, user -> {
        });
    }

    @Override
    public void rename(String name) {
        ((RepairContainer) player.containerMenu).setItemName(name);
    }

    /** 翻訳する前の、キーと値。 */
    static String describe(ITextComponent text) {
        if (!(text instanceof TranslationTextComponent)) {
            return text.getString();
        }
        TranslationTextComponent translation = (TranslationTextComponent) text;
        return translation.getKey() + Arrays.toString(translation.getArgs());
    }

    /** クライアントから届く通信の、中身を渡すコンストラクタは、サーバーには無い。届いたのと同じく、バイト列から読む。 */
    private static <T extends IPacket<?>> T receive(T packet, Consumer<PacketBuffer> content) {
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        content.accept(buffer);
        try {
            packet.read(buffer);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return packet;
    }

    private static CrossItemStack wrap(ItemStack stack) {
        return CrossForgeRuntime.get().backend().stacks().wrap(stack);
    }
}
