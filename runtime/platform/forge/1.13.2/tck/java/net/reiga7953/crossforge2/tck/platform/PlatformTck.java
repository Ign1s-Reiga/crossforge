package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.init.Blocks;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.INBTBase;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.VanillaRecipeTypes;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 適合性テストの Forge 側。サーバーが起動したら手順を始め、終わったら保存して止める。 */
@Mod(TckMod.MOD_ID)
public final class PlatformTck {
    private static final ResourceLocation FOREIGN = new ResourceLocation(TckMod.MOD_ID, "odd-name.v2");
    private static final Path SAVED_PLAYER = Paths.get("tck-player.dat");
    private static final BlockPos CHEST = new BlockPos(0, 100, 0);
    private static final BlockPos COLUMN = new BlockPos(4, 100, 0);

    private final List<String> sounds = new ArrayList<>();
    /** サーバーの tick をまたぐ手順。始まる前と終わったあとは null。 */
    private TckSteps steps;
    /** この版にはドロップのイベントが無いので、壊している間にワールドに出たアイテムを拾う。 */
    private List<String> drops;

    public PlatformTck() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        TckVersion.listen(modBus);
        modBus.addGenericListener(Item.class, (RegistryEvent.Register<Item> event) ->
                event.getRegistry().register(new Item(new Item.Properties()).setRegistryName(FOREIGN)));
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        MinecraftForge.EVENT_BUS.addListener((PlaySoundAtEntityEvent event) -> {
            if (event.getSound() != null) {
                sounds.add(event.getSound().getRegistryName().toString());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((EntityJoinWorldEvent event) -> {
            if (drops != null && event.getEntity() instanceof EntityItem) {
                drops.add(describe(((EntityItem) event.getEntity()).getItem()));
            }
        });
        // この版の爆発は、大きさ分の 1 の確率でしか落とさない。落としたものを調べられるように、必ず落とす
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.HarvestDropsEvent event) -> event.setDropChance(1));
        MinecraftForge.EVENT_BUS.addListener(this::run);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && steps != null && steps.tick()) {
                steps = null;
                ServerLifecycleHooks.getCurrentServer().initiateShutdown();
            }
        });
    }

    private void run(FMLServerStartedEvent event) {
        if (TckNetwork.ENABLED) {
            // 平らなワールドでも初期位置が毎回違う。手順は原点のそばにブロックを置くので、読み込まれているようにする
            event.getServer().getCommandManager().handleCommand(event.getServer().getCommandSource(), "setworldspawn 0 4 0");
            TckNetwork.serverStarted(new Host(TckVersion.overworld(event.getServer())));
            MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent logout) -> {
                if (TckNetwork.ends()) {
                    event.getServer().initiateShutdown();
                }
            });
            return;
        }
        try {
            steps = TckScenario.run(new Host(TckVersion.overworld(event.getServer())), Paths.get("tck-results"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 前提MODの外には見せていない値なので、フィールドを直接読む。 */
    static Object read(Object from, String name) {
        for (Class<?> type = from.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(from);
            } catch (NoSuchFieldException e) {
                // 親のクラスを見る。道具（GearItem）の def は、親にある
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException(from.getClass() + " に " + name + " がありません");
    }

    private static String describe(ItemStack stack) {
        return ForgeRegistries.ITEMS.getKey(stack.getItem()) + " x" + stack.getCount();
    }

    private static ResourceLocation location(String id) {
        return new ResourceLocation(id);
    }

    private static Item item(String id) {
        ResourceLocation name = location(id);
        if (!ForgeRegistries.ITEMS.containsKey(name)) {
            throw new IllegalStateException("登録されていません: " + id);
        }
        return ForgeRegistries.ITEMS.getValue(name);
    }

    private final class Host implements TckHost {
        private final WorldServer level;
        private FakePlayer player;
        private net.minecraft.util.EnumHand hand = net.minecraft.util.EnumHand.MAIN_HAND;

        Host(WorldServer level) {
            this.level = level;
            this.player = newPlayer();
            player.interactionManager.setGameType(GameType.SURVIVAL);
            // 空中にいると掘る速さが落ちるので、柱の横に立っていることにする
            player.setPosition(2.5, 101, 0.5);
            TckVersion.setOnGround(player);
            level.setBlockState(COLUMN, Blocks.STONE.getDefaultState(), Constants.BlockFlags.DEFAULT);
        }

        private FakePlayer newPlayer() {
            FakePlayer created = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "CrossForgeTck"));
            // 1.16.4 までの FakePlayer は接続を持たず、使用後の持ち物の同期で落ちる。送信を捨てる接続を渡しておく
            created.connection = new NetHandlerPlayServer(level.getServer(), new NetworkManager(EnumPacketDirection.SERVERBOUND), created) {
                @Override
                public void sendPacket(Packet<?> packet) {
                }
            };
            return created;
        }

        @Override
        public TckWorld world() {
            return new PlatformTckWorld(level, player);
        }

        @Override
        public void reloadPlayer() {
            NBTTagCompound saved = player.writeWithoutTypeId(new NBTTagCompound());
            player = newPlayer();
            player.read(saved);
        }

        /** ランタイムは、プレイヤーのデータを Forge のエンティティのデータ（ForgeData）に置く。 */
        @Override
        public String storedAttachment(Id attachment) {
            NBTTagCompound attachments = player.writeWithoutTypeId(new NBTTagCompound()).getCompound("ForgeData").getCompound("crossforge2:attachments");
            return attachments.hasKey(attachment.toString()) ? attachments.getTag(attachment.toString()).toString() : "missing";
        }

        /** この版のアイテムのデータは NBT にある。 */
        @Override
        public String storedComponent(Id component) {
            NBTTagCompound data = player.getHeldItem(hand).getChildTag("crossforge2");
            INBTBase value = data == null ? null : data.getTag(component.toString());
            return value == null ? "missing" : value.getString();
        }

        @Override
        public void savePlayer() {
            try (OutputStream out = Files.newOutputStream(SAVED_PLAYER)) {
                CompressedStreamTools.writeCompressed(player.writeWithoutTypeId(new NBTTagCompound()), out);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void loadPlayer() {
            try (InputStream in = Files.newInputStream(SAVED_PLAYER)) {
                NBTTagCompound saved = CompressedStreamTools.readCompressed(in);
                player = newPlayer();
                player.read(saved);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void respawnPlayer(boolean fromEnd) {
            FakePlayer dead = player;
            player = newPlayer();
            player.copyFrom(dead, fromEnd);
        }

        @Override
        public void useHand(Hand used) {
            hand = used == Hand.MAIN_HAND ? net.minecraft.util.EnumHand.MAIN_HAND : net.minecraft.util.EnumHand.OFF_HAND;
        }

        @Override
        public void sneak(boolean sneaking) {
            TckSneak.set(player, sneaking);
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
            stack.setDamage(stack.getMaxDamage());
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
            player.setHeldItem(hand, stack);
        }

        @Override
        public CrossItemStack held() {
            return CrossForgeRuntime.get().backend().stacks().wrap(player.getHeldItem(hand));
        }

        @Override
        public String nameKey() {
            return player.getHeldItem(hand).getItem().getTranslationKey();
        }

        @Override
        public void rightClick() {
            player.interactionManager.processRightClick(player, level, player.getHeldItem(hand), hand);
        }

        @Override
        public List<String> drainSounds() {
            List<String> drained = new ArrayList<>(sounds);
            sounds.clear();
            return drained;
        }

        @Override
        public String craft(String... grid) {
            InventoryCrafting input = new InventoryCrafting(new Container() {
                @Override
                public boolean canInteractWith(EntityPlayer who) {
                    return false;
                }
            }, 3, 3);
            for (int i = 0; i < grid.length; i++) {
                String id = grid[i];
                input.setInventorySlotContents(i, id.isEmpty() ? ItemStack.EMPTY : id.equals(HELD) ? player.getHeldItemMainhand().copy() : new ItemStack(item(id)));
            }
            IRecipe recipe = level.getServer().getRecipeManager().getRecipe(input, level, VanillaRecipeTypes.CRAFTING);
            if (recipe == null) {
                return "";
            }
            ItemStack result = recipe.getCraftingResult(input);
            return describe(result) + (ItemStack.areItemStackTagsEqual(result, new ItemStack(result.getItem())) ? "" : " with data");
        }

        @Override
        public boolean hasContent(String kind, String id) {
            ResourceLocation name = location(id);
            switch (kind) {
                case "ITEM":
                    return ForgeRegistries.ITEMS.containsKey(name);
                case "BLOCK":
                    return ForgeRegistries.BLOCKS.containsKey(name);
                case "GROUP":
                    return !ItemTags.getCollection().getOrCreate(name).getAllElements().isEmpty();
                case "ENTITY":
                    return ForgeRegistries.ENTITIES.containsKey(name);
                case "EFFECT":
                    return ForgeRegistries.POTIONS.containsKey(name);
                default:
                    return ForgeRegistries.SOUND_EVENTS.containsKey(name);
            }
        }

        @Override
        public void rightClickColumn(int height) {
            BlockPos pos = COLUMN.up(height);
            player.interactionManager.processRightClickBlock(player, level, player.getHeldItem(hand), hand, pos, EnumFacing.UP, 0.5f, 1, 0.5f);
        }

        @Override
        public String blockAt(int height) {
            return ForgeRegistries.BLOCKS.getKey(level.getBlockState(COLUMN.up(height)).getBlock()).toString();
        }

        @Override
        public float breakProgress(int height) {
            BlockPos pos = COLUMN.up(height);
            return level.getBlockState(pos).getPlayerRelativeBlockHardness(player, level, pos);
        }

        @Override
        public float explosionResistance(int height) {
            return level.getBlockState(COLUMN.up(height)).getBlock().getExplosionResistance();
        }

        @Override
        public String breakBlock(int height) {
            drops = new ArrayList<>();
            try {
                player.interactionManager.tryHarvestBlock(COLUMN.up(height));
                return String.join(", ", drops);
            } finally {
                drops = null;
            }
        }

        @Override
        public void store(int slot) {
            if (!(level.getTileEntity(CHEST) instanceof TileEntityChest)) {
                level.setBlockState(CHEST, Blocks.CHEST.getDefaultState(), Constants.BlockFlags.DEFAULT);
            }
            ((TileEntityChest) level.getTileEntity(CHEST)).setInventorySlotContents(slot, player.getHeldItemMainhand());
            hold(ItemStack.EMPTY);
        }

        @Override
        public boolean restore(int slot) {
            if (!(level.getTileEntity(CHEST) instanceof TileEntityChest)) {
                return false;
            }
            hold(((TileEntityChest) level.getTileEntity(CHEST)).getStackInSlot(slot));
            return true;
        }
    }
}
