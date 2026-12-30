package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.tck.TckHost;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;
import net.reiga7953.crossforge2.tck.TckScenario;
import net.reiga7953.crossforge2.tck.TckSteps;
import net.reiga7953.crossforge2.tck.TckWorld;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 適合性テストの Forge 側。サーバーが起動したら手順を始め、終わったら保存して止める。 */
@Mod(TckMod.MOD_ID)
public final class PlatformTck {
    private static final ResourceLocation FOREIGN = new ResourceLocation(TckMod.MOD_ID, "odd-name.v2");

    private final List<String> sounds = new ArrayList<>();
    /** サーバーの tick をまたぐ手順。始まる前と終わったあとは null。 */
    private TckSteps steps;
    private MinecraftServer server;
    /** Forge にはドロップのイベントが無いので、壊している間にワールドに出たアイテムを拾う。 */
    private List<String> drops;

    public PlatformTck() {
        TckEvents.registerItem(FMLJavaModLoadingContext.get().getModEventBus(), FOREIGN);
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        TckEvents.onSound(sounds::add);
        TckEvents.onJoin(entity -> {
            if (drops != null && entity instanceof ItemEntity item) {
                drops.add(describe(item.getItem()));
            }
        });
        TckEvents.onStarted(this::run);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && steps != null && steps.tick()) {
                steps = null;
                server.halt(false);
            }
        });
    }

    private void run(MinecraftServer started) {
        server = started;
        if (TckNetwork.ENABLED) {
            TckNetwork.serverStarted(new Host(started.overworld()));
            MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent logout) -> {
                if (TckNetwork.ends()) {
                    started.halt(false);
                }
            });
            return;
        }
        try {
            steps = TckScenario.run(new Host(started.overworld()), Path.of("tck-results"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String describe(ItemStack stack) {
        return ForgeRegistries.ITEMS.getKey(stack.getItem()) + " x" + stack.getCount();
    }

    private static ResourceLocation location(String id) {
        return new ResourceLocation(id);
    }

    private final class Host implements TckHost {
        private static final File SAVED_PLAYER = new File("tck-player.dat");
        private static final BlockPos CHEST = new BlockPos(0, 100, 0);
        private static final BlockPos COLUMN = new BlockPos(4, 100, 0);

        private final ServerLevel level;
        private FakePlayer player;
        private InteractionHand hand = InteractionHand.MAIN_HAND;

        Host(ServerLevel level) {
            this.level = level;
            this.player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "CrossForgeTck"));
            player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            // 空中にいると掘る速さが落ちるので、柱の横に立っていることにする
            player.setPos(2.5, 101, 0.5);
            player.setOnGround(true);
            level.setBlock(COLUMN, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }

        @Override
        public TckWorld world() {
            return new PlatformTckWorld(level, player);
        }

        @Override
        public void reloadPlayer() {
            CompoundTag saved = player.saveWithoutId(new CompoundTag());
            player = new FakePlayer(level, player.getGameProfile());
            player.load(saved);
        }

        /** ランタイムは、プレイヤーのデータを Forge のエンティティのデータ（ForgeData）に置く。 */
        @Override
        public String storedAttachment(Id attachment) {
            CompoundTag attachments = player.saveWithoutId(new CompoundTag()).getCompound("ForgeData").getCompound("crossforge2:attachments");
            return attachments.contains(attachment.toString()) ? attachments.get(attachment.toString()).toString() : "missing";
        }

        /** アイテムのデータは NBT にある。 */
        @Override
        public String storedComponent(Id component) {
            CompoundTag data = player.getItemInHand(hand).getTagElement("crossforge2");
            Tag value = data == null ? null : data.get(component.toString());
            return value == null ? "missing" : value.getAsString();
        }

        @Override
        public void savePlayer() {
            try {
                NbtIo.writeCompressed(player.saveWithoutId(new CompoundTag()), SAVED_PLAYER);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void loadPlayer() {
            try {
                CompoundTag saved = NbtIo.readCompressed(SAVED_PLAYER);
                player = new FakePlayer(level, player.getGameProfile());
                player.load(saved);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void respawnPlayer(boolean fromEnd) {
            FakePlayer dead = player;
            player = new FakePlayer(level, dead.getGameProfile());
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
            hold(new ItemStack(item(FOREIGN.toString())));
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
            CraftingContainer input = TckGrid.create(new AbstractContainerMenu(null, -1) {
                @Override
                public ItemStack quickMoveStack(Player who, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean stillValid(Player who) {
                    return false;
                }
            });
            for (int i = 0; i < grid.length; i++) {
                String id = grid[i];
                input.setItem(i, id.isEmpty() ? ItemStack.EMPTY : id.equals(HELD) ? player.getMainHandItem().copy() : new ItemStack(item(id)));
            }
            return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> TckVersion.assemble(recipe, input, level))
                    .map(result -> describe(result) + (ItemStack.isSameItemSameTags(result, new ItemStack(result.getItem())) ? "" : " with data"))
                    .orElse("");
        }

        @Override
        public boolean hasContent(String kind, String id) {
            ResourceLocation name = location(id);
            return switch (kind) {
                case "ITEM" -> ForgeRegistries.ITEMS.containsKey(name);
                case "BLOCK" -> ForgeRegistries.BLOCKS.containsKey(name);
                case "GROUP" -> ForgeRegistries.ITEMS.getValues().stream().anyMatch(item -> TckNames.tags(item).anyMatch(id::equals));
                case "ENTITY" -> EntityType.byString(id).isPresent();
                case "EFFECT" -> ForgeRegistries.MOB_EFFECTS.containsKey(name);
                default -> ForgeRegistries.SOUND_EVENTS.containsKey(name);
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
            return ForgeRegistries.BLOCKS.getKey(level.getBlockState(COLUMN.above(height)).getBlock()).toString();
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
            drops = new ArrayList<>();
            try {
                player.gameMode.destroyBlock(COLUMN.above(height));
                return String.join(", ", drops);
            } finally {
                drops = null;
            }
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
            ResourceLocation name = location(id);
            if (!ForgeRegistries.ITEMS.containsKey(name)) {
                throw new IllegalStateException("登録されていません: " + id);
            }
            return ForgeRegistries.ITEMS.getValue(name);
        }
    }
}
