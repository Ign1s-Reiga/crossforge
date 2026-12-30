package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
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
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** 適合性テストの Forge 1.12.2 側。サーバーが起動したら手順を始め、終わったら保存して止める。検査する MOD で変わる依存は、mcmod.info に書く。 */
@Mod(modid = TckMod.MOD_ID)
public final class PlatformTck {
    private static final ResourceLocation FOREIGN = new ResourceLocation(TckMod.MOD_ID, "odd-name.v2");

    @Mod.Instance
    public static PlatformTck instance;

    private final List<String> sounds = new ArrayList<>();
    /** サーバーの tick をまたぐ手順。始まる前と終わったあとは null。 */
    private TckSteps steps;
    /** 壊している間にワールドに出たアイテム。ほかの間は null。 */
    private List<String> drops;
    /** 待たずに続けて進める tick の数。 */
    int fastForward;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        MinecraftForge.EVENT_BUS.register(this);
        PlatformTckWorld.keepForcedChunks(this);
    }

    @SubscribeEvent
    public void onRegisterItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new Item().setRegistryName(FOREIGN));
    }

    /**
     * 平らなワールドでも、初期位置は種ごとに違う離れた場所になる。ゲームが初期位置のまわりを読み込む前に、原点に決める。
     * ほかのターゲットと同じく、原点のまわりはいつも読み込まれていて、離れた所は外せるようになる。まわりが読み込まれていないと、明るさも変わらない。
     */
    @SubscribeEvent
    public void onCreateSpawn(WorldEvent.CreateSpawnPosition event) {
        event.getWorld().setSpawnPoint(new BlockPos(0, 4, 0));
        event.setCanceled(true);
    }

    /** この版の爆発は、大きさ分の 1 の確率でしか落とさない。落としたものを調べられるように、必ず落とす。 */
    @SubscribeEvent
    public void onDrops(BlockEvent.HarvestDropsEvent event) {
        event.setDropChance(1);
    }

    @SubscribeEvent
    public void onSound(PlaySoundAtEntityEvent event) {
        if (event.getSound() != null) {
            sounds.add(String.valueOf(event.getSound().getRegistryName()));
        }
    }

    @SubscribeEvent
    public void onEntity(EntityJoinWorldEvent event) {
        if (drops != null && event.getEntity() instanceof EntityItem) {
            drops.add(describe(((EntityItem) event.getEntity()).getItem()));
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (TckNetwork.ENABLED && TckNetwork.ends()) {
            server().initiateShutdown();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (steps != null && steps.tick()) {
            steps = null;
            server().initiateShutdown();
        }
        // ここから呼んだ tick でも、このメソッドが呼ばれる。そのときは 0 なので、入れ子は 1 段で止まる
        int left = fastForward;
        fastForward = 0;
        for (; left > 0 && steps != null; left--) {
            server().tick();
        }
    }

    @Mod.EventHandler
    public void run(FMLServerStartedEvent event) throws IOException {
        Host host = new Host(server().getWorld(0));
        if (TckNetwork.ENABLED) {
            TckNetwork.serverStarted(host);
            return;
        }
        steps = TckScenario.run(host, Paths.get("tck-results"));
    }

    private static MinecraftServer server() {
        return FMLCommonHandler.instance().getMinecraftServerInstance();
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
        return stack.getItem().getRegistryName() + " x" + stack.getCount();
    }

    private final class Host implements TckHost {
        private final Path savedPlayer = Paths.get("tck-player.dat");
        private final BlockPos chest = new BlockPos(0, 100, 0);
        private final BlockPos column = new BlockPos(4, 100, 0);
        private final WorldServer world;
        private FakePlayer player;
        private EnumHand hand = EnumHand.MAIN_HAND;

        Host(WorldServer world) {
            this.world = world;
            player = newPlayer();
            world.setBlockState(column, Blocks.STONE.getDefaultState());
        }

        private FakePlayer newPlayer() {
            FakePlayer created = new FakePlayer(world, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "CrossForgeTck"));
            // この版の FakePlayer は接続を持たず、使用後の持ち物の同期で落ちる。送信を捨てる接続を渡しておく
            created.connection = new NetHandlerPlayServer(world.getMinecraftServer(), new NetworkManager(EnumPacketDirection.SERVERBOUND), created) {
                @Override
                public void sendPacket(Packet<?> packet) {
                }
            };
            created.interactionManager.setGameType(GameType.SURVIVAL);
            // 空中にいると掘る速さが落ちるので、柱の横に立っていることにする
            created.setPosition(2.5, 101, 0.5);
            created.onGround = true;
            return created;
        }

        @Override
        public TckWorld world() {
            return new PlatformTckWorld(world, player);
        }

        @Override
        public void reloadPlayer() {
            load(player.writeToNBT(new NBTTagCompound()));
        }

        private void load(NBTTagCompound saved) {
            player = newPlayer();
            player.readFromNBT(saved);
        }

        @Override
        public void respawnPlayer(boolean fromEnd) {
            FakePlayer dead = player;
            player = newPlayer();
            player.copyFrom(dead, fromEnd);
        }

        @Override
        public void savePlayer() {
            try (OutputStream out = Files.newOutputStream(savedPlayer)) {
                CompressedStreamTools.writeCompressed(player.writeToNBT(new NBTTagCompound()), out);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void loadPlayer() {
            try (InputStream in = Files.newInputStream(savedPlayer)) {
                load(CompressedStreamTools.readCompressed(in));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        /** ランタイムは、プレイヤーのデータを Forge のエンティティのデータ（ForgeData）に置く。 */
        @Override
        public String storedAttachment(Id attachment) {
            NBTTagCompound attachments = player.writeToNBT(new NBTTagCompound()).getCompoundTag("ForgeData").getCompoundTag("crossforge2:attachments");
            return attachments.hasKey(attachment.toString()) ? attachments.getTag(attachment.toString()).toString() : "missing";
        }

        /** アイテムのデータは NBT にある。名前は API 1 と同じ。 */
        @Override
        public String storedComponent(Id component) {
            NBTTagCompound data = player.getHeldItem(hand).getSubCompound("crossforge");
            NBTBase value = data == null ? null : data.getTag(component.toString());
            return value == null ? "missing" : value instanceof NBTTagString ? ((NBTTagString) value).getString() : value.toString();
        }

        @Override
        public void useHand(Hand used) {
            hand = used == Hand.MAIN_HAND ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        }

        @Override
        public void sneak(boolean sneaking) {
            player.setSneaking(sneaking);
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
            stack.setItemDamage(stack.getMaxDamage());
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

        /** 生成器は、中立形式の block. で始まるキーを、この版の tile. に替えて書く。 */
        @Override
        public String nameKey() {
            return player.getHeldItem(hand).getUnlocalizedName().replaceFirst("^tile\\.", "block.");
        }

        @Override
        public void rightClick() {
            player.interactionManager.processRightClick(player, world, player.getHeldItem(hand), hand);
        }

        @Override
        public List<String> drainSounds() {
            List<String> drained = new ArrayList<>(sounds);
            sounds.clear();
            return drained;
        }

        @Override
        public String craft(String... grid) {
            InventoryCrafting inventory = new InventoryCrafting(new Container() {
                @Override
                public boolean canInteractWith(EntityPlayer viewer) {
                    return true;
                }
            }, 3, 3);
            for (int i = 0; i < grid.length; i++) {
                inventory.setInventorySlotContents(i, grid[i].isEmpty() ? ItemStack.EMPTY
                        : grid[i].equals(HELD) ? player.getHeldItemMainhand().copy() : new ItemStack(item(grid[i])));
            }
            ItemStack result = CraftingManager.findMatchingResult(inventory, world);
            return result.isEmpty() ? "" : describe(result) + (result.hasTagCompound() ? " with data" : "");
        }

        /** 対応表は、種類を分けているアイテムに必ず /メタデータ値 を付け、総称は鉱石辞書の名前で書く。 */
        @Override
        public boolean hasContent(String kind, String id) {
            switch (kind) {
                case "ITEM":
                    String[] parts = id.split("/", 2);
                    Item item = Item.REGISTRY.getObject(new ResourceLocation(parts[0]));
                    return item != null && item.getHasSubtypes() == (parts.length == 2) && (parts.length == 1 || hasSubtype(item, Integer.parseInt(parts[1])));
                case "BLOCK":
                    return hasStates(id);
                case "GROUP":
                    return OreDictionary.doesOreNameExist(id) && !OreDictionary.getOres(id).isEmpty();
                case "ENTITY":
                    return ForgeRegistries.ENTITIES.containsKey(new ResourceLocation(id));
                case "EFFECT":
                    return Potion.REGISTRY.containsKey(new ResourceLocation(id));
                default:
                    return SoundEvent.REGISTRY.containsKey(new ResourceLocation(id));
            }
        }

        /** id は、例えば {@code minecraft:stonebrick variant=stonebrick}。 */
        private boolean hasStates(String id) {
            String[] words = id.split(" ");
            if (!Block.REGISTRY.containsKey(new ResourceLocation(words[0]))) {
                return false;
            }
            BlockStateContainer states = Block.REGISTRY.getObject(new ResourceLocation(words[0])).getBlockState();
            return Arrays.stream(words).skip(1).map(word -> word.split("="))
                    .allMatch(pair -> states.getProperty(pair[0]) != null && states.getProperty(pair[0]).parseValue(pair[1]).isPresent());
        }

        private boolean hasSubtype(Item item, int meta) {
            NonNullList<ItemStack> subtypes = NonNullList.create();
            item.getSubItems(CreativeTabs.SEARCH, subtypes);
            return subtypes.stream().anyMatch(stack -> stack.getMetadata() == meta);
        }

        @Override
        public void rightClickColumn(int height) {
            player.interactionManager.processRightClickBlock(player, world, player.getHeldItem(hand), hand,
                    column.up(height), EnumFacing.UP, 0.5f, 1.0f, 0.5f);
        }

        @Override
        public String blockAt(int height) {
            return String.valueOf(world.getBlockState(column.up(height)).getBlock().getRegistryName());
        }

        @Override
        public float breakProgress(int height) {
            BlockPos pos = column.up(height);
            return world.getBlockState(pos).getPlayerRelativeBlockHardness(player, world, pos);
        }

        @Override
        public float explosionResistance(int height) {
            return world.getBlockState(column.up(height)).getBlock().getExplosionResistance(null);
        }

        @Override
        public String breakBlock(int height) {
            drops = new ArrayList<>();
            try {
                player.interactionManager.tryHarvestBlock(column.up(height));
                return String.join(", ", drops);
            } finally {
                drops = null;
            }
        }

        @Override
        public void store(int slot) {
            if (!(world.getTileEntity(chest) instanceof TileEntityChest)) {
                world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            }
            ((TileEntityChest) world.getTileEntity(chest)).setInventorySlotContents(slot, player.getHeldItemMainhand());
            hold(ItemStack.EMPTY);
        }

        @Override
        public boolean restore(int slot) {
            TileEntity entity = world.getTileEntity(chest);
            if (!(entity instanceof TileEntityChest)) {
                return false;
            }
            hold(((TileEntityChest) entity).getStackInSlot(slot));
            return true;
        }

        private Item item(String id) {
            // shortcut: 平坦化で名前が変わったアイテムは、いまの手順が使うこれだけ。ほかも要るようになったら、対応表から引く
            Item item = Item.REGISTRY.getObject(new ResourceLocation(id.equals("minecraft:oak_planks") ? "minecraft:planks" : id));
            if (item == null) {
                throw new IllegalStateException("登録されていません: " + id);
            }
            return item;
        }
    }
}
