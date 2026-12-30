package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.tck.TckHost;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckWorld;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * 適合性テストの手順が使うゲームの操作のうち、ローダーによらないもの。
 *
 * @see PlatformTck
 */
abstract class PlatformTckHost implements TckHost {
    /** CrossForge を通さずに登録するアイテム。 */
    static final String FOREIGN = TckMod.MOD_ID + ":odd-name.v2";

    /** tckCompat の 2 回のサーバーの間で、プレイヤーを引き継ぐファイル。 */
    private static final String SAVED_PLAYER = "tck-player.dat";
    private static final BlockPos CHEST = new BlockPos(0, 100, 0);
    private static final BlockPos COLUMN = new BlockPos(4, 100, 0);

    private final ServerLevel level;
    private final List<String> sounds;
    private final List<String> drops;
    private ServerPlayer player;
    private InteractionHand hand = InteractionHand.MAIN_HAND;

    /**
     * @param sounds 鳴った音をためる先
     * @param drops  ブロックから落ちたものをためる先
     */
    PlatformTckHost(ServerLevel level, List<String> sounds, List<String> drops) {
        this.level = level;
        this.sounds = sounds;
        this.drops = drops;
        this.player = fakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "CrossForgeTck"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        // 空中にいると掘る速さが落ちるので、柱の横に立っていることにする
        player.setPos(2.5, 101, 0.5);
        player.setOnGround(true);
        level.setBlock(COLUMN, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** 呼ぶたびに、新しいプレイヤーを作る。 */
    abstract ServerPlayer fakePlayer(ServerLevel level, GameProfile profile);

    /** 保存したプレイヤーのうち、ローダーが付けたデータを置く場所。 */
    abstract CompoundTag attachments(CompoundTag player);

    static String describe(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()) + " x" + stack.getCount();
    }

    @Override
    public String storedAttachment(Id attachment) {
        CompoundTag attachments = attachments(TckVersion.save(player));
        return attachments.contains(attachment.toString()) ? attachments.get(attachment.toString()).toString() : "missing";
    }

    @Override
    public TckWorld world() {
        return new PlatformTckWorld(level, player);
    }

    @Override
    public void reloadPlayer() {
        CompoundTag saved = TckVersion.save(player);
        player = fakePlayer(level, player.getGameProfile());
        TckVersion.load(player, saved);
    }

    @Override
    public String storedComponent(Id component) {
        return TckStacks.data(player.getItemInHand(hand), component);
    }

    @Override
    public void savePlayer() {
        try {
            TckServer.write(TckVersion.save(player), SAVED_PLAYER);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void loadPlayer() {
        try {
            CompoundTag saved = TckServer.read(SAVED_PLAYER);
            player = fakePlayer(level, player.getGameProfile());
            TckVersion.load(player, saved);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void respawnPlayer(boolean fromEnd) {
        ServerPlayer dead = player;
        player = fakePlayer(level, dead.getGameProfile());
        player.restoreFrom(dead, fromEnd);
    }

    @Override
    public void useHand(Hand used) {
        hand = used == Hand.MAIN_HAND ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    @Override
    public void sneak(boolean sneaking) {
        player.setShiftKeyDown(sneaking);
    }

    @Override
    public void holdNew(Id item) {
        hold(new ItemStack(item(item.toString())));
    }

    @Override
    public void holdForeign() {
        hold(new ItemStack(item(FOREIGN)));
    }

    @Override
    public void holdWorn(Id item) {
        ItemStack stack = new ItemStack(item(item.toString()));
        stack.setDamageValue(stack.getMaxDamage());
        hold(stack);
    }

    @Override
    public void holdNothing() {
        hold(ItemStack.EMPTY);
    }

    @Override
    public void hold(CrossItemStack stack) {
        hold((ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    private void hold(ItemStack stack) {
        player.setItemInHand(hand, stack);
    }

    @Override
    public CrossItemStack held() {
        return CrossForgeRuntime.get().backend().stacks().wrap(player.getItemInHand(hand));
    }

    @Override
    public String nameKey() {
        return player.getItemInHand(hand).getItem().getDescriptionId();
    }

    @Override
    public void rightClick() {
        player.gameMode.useItem(player, level, player.getItemInHand(hand), hand);
    }

    @Override
    public List<String> drainSounds() {
        List<String> drained = List.copyOf(sounds);
        sounds.clear();
        return drained;
    }

    @Override
    public String craft(String... grid) {
        return TckStacks.craft(level, Stream.of(grid)
                .map(id -> id.isEmpty() ? ItemStack.EMPTY
                        : id.equals(HELD) ? player.getMainHandItem().copy() : new ItemStack(item(id))).toList())
                .map(result -> describe(result) + (TckStacks.isPlain(result) ? "" : " with data"))
                .orElse("");
    }

    @Override
    public boolean hasContent(String kind, String id) {
        var name = TckVersion.id(id);
        return switch (kind) {
            case "ITEM" -> BuiltInRegistries.ITEM.containsKey(name);
            case "BLOCK" -> BuiltInRegistries.BLOCK.containsKey(name);
            case "GROUP" -> TckVersion.hasItems(TagKey.create(Registries.ITEM, name));
            case "ENTITY" -> BuiltInRegistries.ENTITY_TYPE.containsKey(name);
            case "EFFECT" -> BuiltInRegistries.MOB_EFFECT.containsKey(name);
            default -> BuiltInRegistries.SOUND_EVENT.containsKey(name);
        };
    }

    @Override
    public void rightClickColumn(int height) {
        BlockPos pos = COLUMN.above(height);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
    }

    @Override
    public String blockAt(int height) {
        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(COLUMN.above(height)).getBlock()).toString();
    }

    @Override
    public float breakProgress(int height) {
        BlockPos pos = COLUMN.above(height);
        return level.getBlockState(pos).getDestroyProgress(player, level, pos);
    }

    @Override
    public float explosionResistance(int height) {
        return level.getBlockState(COLUMN.above(height)).getBlock().getExplosionResistance();
    }

    @Override
    public String breakBlock(int height) {
        drops.clear();
        player.gameMode.destroyBlock(COLUMN.above(height));
        return String.join(", ", drops);
    }

    @Override
    public void store(int slot) {
        if (!(level.getBlockEntity(CHEST) instanceof ChestBlockEntity)) {
            level.setBlock(CHEST, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        }
        ((ChestBlockEntity) level.getBlockEntity(CHEST)).setItem(slot, player.getMainHandItem());
        hold(ItemStack.EMPTY);
    }

    @Override
    public boolean restore(int slot) {
        if (!(level.getBlockEntity(CHEST) instanceof ChestBlockEntity chest)) {
            return false;
        }
        hold(chest.getItem(slot));
        return true;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(TckVersion.id(id))
                .orElseThrow(() -> new IllegalStateException("登録されていません: " + id));
    }
}
