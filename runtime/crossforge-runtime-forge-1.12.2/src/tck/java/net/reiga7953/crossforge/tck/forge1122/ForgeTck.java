package net.reiga7953.crossforge.tck.forge1122;

import com.mojang.authlib.GameProfile;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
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
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.oredict.OreDictionary;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.event.Hand;
import net.reiga7953.crossforge.api.item.CrossItemStack;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge.runtime.forge1122.Tags;
import net.reiga7953.crossforge.tck.TckHost;
import net.reiga7953.crossforge.tck.TckMod;
import net.reiga7953.crossforge.tck.TckNetwork;
import net.reiga7953.crossforge.tck.TckScenario;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 適合性テストの Forge 1.12.2 側。サーバーが起動したら手順を実行し、保存して止める。 */
@Mod(modid = TckMod.MOD_ID, version = Tags.VERSION, dependencies = "required-after:crossforge;required-after:examplemod")
public final class ForgeTck {
    private static final ResourceLocation FOREIGN = new ResourceLocation(TckMod.MOD_ID, "odd-name.v2");

    private final List<String> sounds = new ArrayList<>();
    private final List<String> drops = new ArrayList<>();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onSound(PlaySoundAtEntityEvent event) {
        if (event.getSound() != null) {
            sounds.add(String.valueOf(event.getSound().getRegistryName()));
        }
    }

    @SubscribeEvent
    public void onDrops(BlockEvent.HarvestDropsEvent event) {
        event.getDrops().forEach(stack -> drops.add(describe(stack)));
    }

    @SubscribeEvent
    public void onRegisterItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new Item().setRegistryName(FOREIGN));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (TckNetwork.ENABLED) {
            FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }

    private static String describe(ItemStack stack) {
        return stack.getItem().getRegistryName() + " x" + stack.getCount();
    }

    @Mod.EventHandler
    public void run(FMLServerStartedEvent event) throws IOException {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (TckNetwork.ENABLED) {
            TckNetwork.serverStarted();
            return;
        }
        try {
            TckScenario.run(new Host(server.getWorld(0)), Paths.get("tck-results"));
        } finally {
            server.initiateShutdown();
        }
    }

    private final class Host implements TckHost {
        private final BlockPos chest = new BlockPos(0, 100, 0);
        private final BlockPos column = new BlockPos(4, 100, 0);
        private final WorldServer world;
        private final FakePlayer player;
        private EnumHand hand = EnumHand.MAIN_HAND;

        Host(WorldServer world) {
            this.world = world;
            this.player = FakePlayerFactory.get(world, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "CrossForgeTck"));
            // この版の FakePlayer は接続を持たず、使用後の持ち物の同期で落ちる。送信を捨てる接続を渡しておく
            player.connection = new NetHandlerPlayServer(world.getMinecraftServer(), new NetworkManager(EnumPacketDirection.SERVERBOUND), player) {
                @Override
                public void sendPacket(Packet<?> packet) {
                }
            };
            player.interactionManager.setGameType(GameType.SURVIVAL);
            // 空中にいると掘る速さが落ちるので、柱の横に立っていることにする
            player.setPosition(2.5, 101, 0.5);
            player.onGround = true;
            world.setBlockState(column, Blocks.STONE.getDefaultState());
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
            hold(new ItemStack(Item.REGISTRY.getObject(FOREIGN)));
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

        private void hold(ItemStack stack) {
            player.setHeldItem(hand, stack);
        }

        @Override
        public CrossItemStack held() {
            return CrossForgeRuntime.get().backend().stacks().wrap(player.getHeldItem(hand));
        }

        @Override
        public String nameKey() {
            return player.getHeldItem(hand).getTranslationKey().replaceFirst("^tile\\.", "block.");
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
            return result.isEmpty() ? "" : describe(result);
        }

        @Override
        public boolean hasContent(String kind, String id, Integer meta) {
            ResourceLocation name = new ResourceLocation(id);
            switch (kind) {
                case "ITEM":
                    Item item = Item.REGISTRY.getObject(name);
                    // 種類を分けているアイテムは、レシピで必ず meta を求められる
                    return item != null && item.getHasSubtypes() == (meta != null) && (meta == null || hasSubtype(item, meta));
                case "GROUP":
                    return OreDictionary.doesOreNameExist(id) && !OreDictionary.getOres(id).isEmpty();
                default:
                    return SoundEvent.REGISTRY.containsKey(name);
            }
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
            drops.clear();
            player.interactionManager.tryHarvestBlock(column.up(height));
            return String.join(", ", drops);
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
            Item item = Item.REGISTRY.getObject(new ResourceLocation(id));
            if (item == null) {
                throw new IllegalStateException("登録されていません: " + id);
            }
            return item;
        }
    }
}
