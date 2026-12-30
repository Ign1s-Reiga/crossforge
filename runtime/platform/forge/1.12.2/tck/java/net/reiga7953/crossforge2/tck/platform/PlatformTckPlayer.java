package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.CPacketClickWindow;
import net.minecraft.network.play.client.CPacketCloseWindow;
import net.minecraft.network.play.client.CPacketConfirmTransaction;
import net.minecraft.network.play.server.SPacketChat;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import net.minecraftforge.fml.common.network.internal.FMLProxyPacket;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.TranslatedText;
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
import java.util.stream.Collectors;

/** ローダーの FakePlayer は画面を開かないので、ふつうのプレイヤーを、どこにもつながっていない接続で作る。 */
final class PlatformTckPlayer implements TckPlayer {
    private final EntityPlayerMP player;
    /** 偽物の通信の相手。実際のクライアントで入っているプレイヤーでは null。 */
    private final EmbeddedChannel channel;

    PlatformTckPlayer(EntityPlayerMP player, EmbeddedChannel channel) {
        this.player = player;
        this.channel = channel;
    }

    static PlatformTckPlayer join(WorldServer world, String name) {
        NetworkManager connection = new NetworkManager(EnumPacketDirection.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        // これが無い接続には、FML は MOD の通信を送らない
        NetworkDispatcher.allocAndSet(connection, world.getMinecraftServer().getPlayerList());
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        EntityPlayerMP player = new EntityPlayerMP(world.getMinecraftServer(), world, profile, new PlayerInteractionManager(world));
        new NetHandlerPlayServer(world.getMinecraftServer(), connection, player);
        player.setGameType(GameType.SURVIVAL);
        return new PlatformTckPlayer(player, channel);
    }

    @Override
    public void stand(BlockPosition pos) {
        player.setPosition(pos.x() + 0.5, pos.y() + 1, pos.z() + 0.5);
    }

    @Override
    public void spectate(boolean spectating) {
        player.setGameType(spectating ? GameType.SPECTATOR : GameType.SURVIVAL);
    }

    @Override
    public void adventure(boolean adventuring) {
        player.setGameType(adventuring ? GameType.ADVENTURE : GameType.SURVIVAL);
    }

    @Override
    public void rightClick(BlockPosition pos) {
        player.interactionManager.processRightClickBlock(player, player.world, player.getHeldItemMainhand(), EnumHand.MAIN_HAND,
                new BlockPos(pos.x(), pos.y(), pos.z()), EnumFacing.UP, 0.5f, 1.0f, 0.5f);
    }

    /** 画面を開くための FML の通信は数えない。 */
    @Override
    public int tick() {
        player.onUpdate();
        int sent = (int) channel.outboundMessages().stream()
                .filter(packet -> packet instanceof FMLProxyPacket && ((FMLProxyPacket) packet).channel().equals("crossforge2:message")).count();
        // 送り先が無いので、たまる一方になる
        channel.outboundMessages().clear();
        return sent;
    }

    @Override
    public void tickBody() {
        player.ticksExisted++;
        player.onUpdateEntity();
    }

    @Override
    public List<String> effects() {
        return player.getActivePotionEffects().stream()
                .map(effect -> effect.getPotion().getRegistryName() + " " + (effect.getAmplifier() + 1) + " " + effect.getDuration())
                .sorted().collect(Collectors.toList());
    }

    @Override
    public int openSlots() {
        return player.openContainer == player.inventoryContainer ? 0 : player.openContainer.inventorySlots.size();
    }

    @Override
    public CrossItemStack slot(int index) {
        return wrap(player.openContainer.getSlot(index).getStack());
    }

    @Override
    public CrossItemStack carried() {
        return wrap(player.inventory.getItemStack());
    }

    @Override
    public CrossItemStack inventory(int index) {
        return wrap(player.inventory.getStackInSlot(index));
    }

    @Override
    public void setInventory(int index, CrossItemStack stack) {
        player.inventory.setInventorySlotContents(index, (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    /** この版の画面には、オフハンドと入れ替えるキーが無い。 */
    @Override
    public boolean hasOffhandKey() {
        return false;
    }

    /** 値を渡して作るコンストラクターはクライアントにしか無いので、届いたバイト列から読ませる。クライアントの予想は空にしておく。 */
    @Override
    public void click(int slot, int button, String type) {
        PacketBuffer data = new PacketBuffer(Unpooled.buffer());
        data.writeByte(player.openContainer.windowId);
        data.writeShort(slot);
        data.writeByte(button);
        data.writeShort(0);
        data.writeEnumValue(ClickType.valueOf(type));
        data.writeItemStack(ItemStack.EMPTY);
        // 予想が違うと、サーバーは、クライアントの返事が来るまで次の操作を受け付けない
        PacketBuffer reply = new PacketBuffer(Unpooled.buffer());
        reply.writeByte(player.openContainer.windowId);
        reply.writeShort(0);
        reply.writeByte(1);
        CPacketClickWindow packet = new CPacketClickWindow();
        CPacketConfirmTransaction confirm = new CPacketConfirmTransaction();
        try {
            packet.readPacketData(data);
            confirm.readPacketData(reply);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        player.connection.processClickWindow(packet);
        player.connection.processConfirmTransaction(confirm);
    }

    @Override
    public void close() {
        player.connection.processCloseWindow(new CPacketCloseWindow());
    }

    @Override
    public void look(float yaw, float pitch) {
        player.rotationYaw = yaw;
        player.rotationPitch = pitch;
    }

    @Override
    public void useItem() {
        player.interactionManager.processRightClick(player, player.world, player.getHeldItemMainhand(), EnumHand.MAIN_HAND);
    }

    @Override
    public void useOn(BlockPosition pos) {
        if (player.interactionManager.processRightClickBlock(player, player.world, player.getHeldItemMainhand(), EnumHand.MAIN_HAND,
                new BlockPos(pos.x(), pos.y(), pos.z()), EnumFacing.UP, 0.5f, 1.0f, 0.5f) != EnumActionResult.SUCCESS) {
            useItem();
        }
    }

    @Override
    public boolean useOnLiving(BlockPosition pos, boolean creative) {
        EntityLivingBase target = livingAt(pos).get(0);
        player.setGameType(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        boolean used = player.interactOn(target, EnumHand.MAIN_HAND) == EnumActionResult.SUCCESS;
        player.setGameType(GameType.SURVIVAL);
        return used;
    }

    @Override
    public void press(int button) {
        CrossForgeRuntime.get().receiveFromClient(TckPlayer.pressed(player.openContainer.windowId, button), new PlatformPlayer(player), new PlatformWorld(player.world));
    }

    @Override
    public Position position() {
        return Position.of(player.posX, player.posY, player.posZ);
    }

    /** 文字を返すメソッドはクライアントにしか無いので、送るときのバイト列から読む。 */
    @Override
    public List<String> overlays() {
        List<String> shown = new ArrayList<>();
        for (Object packet : channel.outboundMessages()) {
            if (packet instanceof SPacketChat && ((SPacketChat) packet).getType() == ChatType.GAME_INFO) {
                PacketBuffer data = new PacketBuffer(Unpooled.buffer());
                try {
                    ((SPacketChat) packet).writePacketData(data);
                    TextComponentTranslation text = (TextComponentTranslation) data.readTextComponent();
                    shown.add(text.getKey() + Arrays.toString(text.getFormatArgs()));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
        return shown;
    }

    /** この版のサーバーには、説明を集めるメソッドが無いので、前提MODが足す行だけを聞く。集めたものは、クライアントで調べる。 */
    @Override
    public List<String> tooltip(int index) {
        List<String> lines = new ArrayList<>();
        ItemStack stack = player.inventory.getStackInSlot(index);
        EnchantmentHelper.getEnchantments(stack).keySet().forEach(enchantment -> lines.add(enchantment.getName() + "[]"));
        if (!stack.getItem().getClass().getName().startsWith("net.minecraft.")) {
            tooltip(stack).forEach(line -> lines.add(line.key() + line.args()));
        }
        return lines;
    }

    static List<TranslatedText> tooltip(ItemStack stack) {
        return CrossForgeRuntime.get().tooltip((ItemDef) PlatformTck.read(stack.getItem(), "def"), wrap(stack));
    }

    @Override
    public double[] attack() {
        return new double[] {player.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue(),
                player.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED).getAttributeValue()};
    }

    @Override
    public boolean attack(BlockPosition pos, boolean creative) {
        List<EntityLivingBase> targets = livingAt(pos);
        if (targets.isEmpty()) {
            return false;
        }
        player.setGameType(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        player.attackTargetEntityWithCurrentItem(targets.get(0));
        player.setGameType(GameType.SURVIVAL);
        return true;
    }

    @Override
    public CrossItemStack struckBy(BlockPosition pos) {
        ItemStack weapon = player.getHeldItemMainhand().copy();
        weapon.getItem().hitEntity(weapon, player, livingAt(pos).get(0));
        return wrap(weapon);
    }

    @Override
    public double[] body() {
        return new double[] {player.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getAttributeValue(),
                player.getEntityAttribute(SharedMonsterAttributes.ARMOR).getAttributeValue(),
                player.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue()};
    }

    @Override
    public void thorns(BlockPosition pos) {
        livingAt(pos).get(0).attackEntityFrom(DamageSource.causeThornsDamage(player), 2);
    }

    @Override
    public void chooseEnchantment() {
        player.setGameType(GameType.CREATIVE);
        player.openContainer.enchantItem(player, 2);
        player.onEnchant(ItemStack.EMPTY, 0);
        player.setGameType(GameType.SURVIVAL);
    }

    @Override
    public TckPlayer rejoin() {
        PlatformTckPlayer again = join((WorldServer) player.world, player.getName());
        again.player.readFromNBT(player.writeToNBT(new NBTTagCompound()));
        return again;
    }

    private List<EntityLivingBase> livingAt(BlockPosition pos) {
        return livingAt(player.world, pos);
    }

    static List<EntityLivingBase> livingAt(World world, BlockPosition pos) {
        return world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(new BlockPos(pos.x(), pos.y(), pos.z())));
    }

    @Override
    public void breakBlock(BlockPosition pos) {
        player.interactionManager.tryHarvestBlock(new BlockPos(pos.x(), pos.y(), pos.z()));
    }

    @Override
    public void wear(int amount) {
        player.getHeldItemMainhand().damageItem(amount, player);
    }

    @Override
    public void rename(String name) {
        ((ContainerRepair) player.openContainer).updateItemName(name);
    }

    private static CrossItemStack wrap(ItemStack stack) {
        return CrossForgeRuntime.get().backend().stacks().wrap(stack);
    }
}
