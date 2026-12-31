package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandSenderWrapper;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGeneratorFlat;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.storage.ThreadedFileIOBase;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.GameData;
import net.minecraftforge.registries.RegistryManager;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.tck.TckEnergyPort;
import net.reiga7953.crossforge2.tck.TckFluidPort;
import net.reiga7953.crossforge2.tck.TckPlayer;
import net.reiga7953.crossforge2.tck.TckPort;
import net.reiga7953.crossforge2.tck.TckWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

final class PlatformTckWorld implements TckWorld {
    private static final Pattern SETBLOCK = Pattern.compile("(setblock \\S+ \\S+ \\S+ [^ \\[]+)(?:\\[(.*)])?( \\w+)?");
    private static final String IN_NETHER = "execute in minecraft:the_nether run ";
    private static final Pattern ORE_NAME = Pattern.compile("(ore|ingot|nugget|dust|gear|gem|plate|stick)([A-Z]\\w*)");
    /** 鉱石のワールドの番号。バニラは -1 から 1 までを使う。 */
    private static final int ORES = 7953;
    private static final Map<ChunkPos, ForgeChunkManager.Ticket> TICKETS = new HashMap<>();

    private static final Protection PROTECTION = new Protection();
    private static final Pattern UUID_DATA = Pattern.compile("UUID:\\[I;(-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+)]");

    static {
        MinecraftForge.EVENT_BUS.register(PROTECTION);
    }

    private final WorldServer world;
    private final EntityPlayerMP player;

    PlatformTckWorld(WorldServer world, EntityPlayerMP player) {
        this.world = world;
        this.player = player;
    }

    /** 前回の起動で読み込んだままにしたチャンクを、もう一度読み込む。ほかのターゲットではゲームがする。 */
    static void keepForcedChunks(Object mod) {
        ForgeChunkManager.setForcedChunkLoadingCallback(mod, (tickets, world) -> tickets.forEach(ticket ->
                force(ticket, new ChunkPos(ticket.getModData().getInteger("x"), ticket.getModData().getInteger("z")))));
    }

    private static void force(ForgeChunkManager.Ticket ticket, ChunkPos chunk) {
        ticket.getModData().setInteger("x", chunk.x);
        ticket.getModData().setInteger("z", chunk.z);
        TICKETS.put(chunk, ticket);
        ForgeChunkManager.forceChunk(ticket, chunk);
    }

    /** この版のブロックのコマンドは、状態を ID のあとに空白で区切って書く。次元を選ぶコマンドと、チャンクを読み込むコマンドは無い。 */
    @Override
    public void command(String command) {
        MinecraftServer server = world.getMinecraftServer();
        if (!command.startsWith(IN_NETHER)) {
            execute(server, command);
        } else if (command.startsWith(IN_NETHER + "forceload")) {
            // ネザーの手順は 1 tick で終わるので、読み込むだけでよい
            netherWorld().getChunkFromChunkCoords(0, 0);
        } else {
            execute(CommandSenderWrapper.create(server).withEntity(new EntityArmorStand(netherWorld()), Vec3d.ZERO), command.substring(IN_NETHER.length()));
        }
    }

    private static long pair(String high, String low) {
        return Long.parseLong(high) << 32 | Long.parseLong(low) & 0xFFFFFFFFL;
    }

    private static void execute(ICommandSender sender, String modern) {
        // 平坦化の前の名前。レバーは、付いている面と向きを 1 つの項目で表す
        String command = modern.replace("face=floor,facing=north", "facing=up_z").replace("distance=..", "r=")
                .replace("minecraft:grass_block", "minecraft:grass").replace("minecraft:dandelion", "minecraft:yellow_flower")
                .replace("minecraft:oak_sapling", "minecraft:sapling").replaceFirst("minecraft:snow$", "minecraft:snow_layer")
                .replaceFirst(" minecraft:snow_block$", " minecraft:snow").replaceFirst(" minecraft:grass_block$", " minecraft:grass")
                .replaceFirst(" minecraft:magma_block$", " minecraft:magma").replaceFirst(" minecraft:oak_planks$", " minecraft:planks")
                .replaceFirst(" minecraft:stone_bricks$", " minecraft:stonebrick")
                .replaceFirst(" minecraft:mossy_stone_bricks$", " minecraft:stonebrick[variant=mossy_stonebrick]")
                .replaceFirst(" minecraft:nether_bricks$", " minecraft:nether_brick");
        command = command.replace("effect give ", "effect ");
        Matcher uuid = UUID_DATA.matcher(command);
        if (uuid.find()) {
            command = command.replace(uuid.group(), "UUIDMost:" + pair(uuid.group(1), uuid.group(2)) + "L,UUIDLeast:" + pair(uuid.group(3), uuid.group(4)) + "L");
        }
        Matcher setblock = SETBLOCK.matcher(command);
        String own = !setblock.matches() ? command.replaceFirst("^data merge block ", "blockdata ")
                : setblock.group(1) + (setblock.group(2) == null ? " default" : " " + setblock.group(2)) + (setblock.group(3) == null ? "" : setblock.group(3));
        sender.getServer().getCommandManager().executeCommand(sender, own);
    }

    private EntityLivingBase livingEntity(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(world, pos).get(0);
    }

    @Override
    public void equip(BlockPosition pos, String slot, CrossItemStack stack) {
        livingEntity(pos).setItemStackToSlot(EntityEquipmentSlot.valueOf(slot), (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    @Override
    public CrossItemStack equipped(BlockPosition pos, String slot) {
        return CrossForgeRuntime.get().backend().stacks().wrap(livingEntity(pos).getItemStackFromSlot(EntityEquipmentSlot.valueOf(slot)));
    }

    @Override
    public String living(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(world, pos).stream().map(living -> String.format(Locale.ROOT, "%.1f/%.1f", living.getHealth(), living.getMaxHealth())
                + (living.hasCustomName() ? " " + living.getCustomNameTag() : "")).collect(Collectors.joining(", "));
    }

    @Override
    public void setHealth(BlockPosition pos, float health) {
        livingEntity(pos).setHealth(health);
    }

    @Override
    public List<Integer> takeExperience(BlockPosition pos) {
        List<EntityXPOrb> orbs = world.getEntitiesWithinAABB(EntityXPOrb.class, new AxisAlignedBB(at(pos)).grow(6));
        orbs.forEach(EntityXPOrb::setDead);
        return orbs.stream().map(EntityXPOrb::getXpValue).distinct().sorted().collect(Collectors.toList());
    }

    @Override
    public void protect(BlockPosition pos) {
        PROTECTION.place = pos == null ? null : at(pos);
    }

    /** 土地を守る MOD の代わり。 */
    public static final class Protection {
        private BlockPos place;

        @SubscribeEvent
        public void onBreak(BlockEvent.BreakEvent event) {
            if (event.getPos().equals(place)) {
                event.setCanceled(true);
            }
        }
    }

    @Override
    public void putItem(BlockPosition pos, int slot, String item, int count) {
        ((IInventory) world.getTileEntity(at(pos))).setInventorySlotContents(slot, new ItemStack(Item.getByNameOrId(item), count));
    }

    @Override
    public List<String> spawns(BlockPosition pos) {
        return world.getBiome(at(pos)).getSpawnableList(EnumCreatureType.CREATURE).stream()
                .map(entry -> EntityList.getKey(entry.entityClass) + " " + entry.itemWeight + " " + entry.minGroupCount + "-" + entry.maxGroupCount)
                .collect(Collectors.toList());
    }

    /** 前提MODの外に見せているのは、クラスだけ。 */
    @Override
    public List<Position> projectiles() {
        return world.loadedEntityList.stream().filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && !entity.isDead)
                .map(entity -> Position.of(entity.posX, entity.posY, entity.posZ)).collect(Collectors.toList());
    }

    @Override
    public List<String> spawnsIn(String biome, BlockPosition pos) {
        Biome found = ForgeRegistries.BIOMES.getValue(new ResourceLocation(biome));
        return found == null ? Collections.emptyList() : found.getSpawnableList(EnumCreatureType.CREATURE).stream()
                .map(entry -> EntityList.getKey(entry.entityClass) + " " + entry.itemWeight + " " + entry.minGroupCount + "-" + entry.maxGroupCount)
                .collect(Collectors.toList());
    }

    @Override
    public String body(BlockPosition pos) {
        return TckAnimal.body(world, pos);
    }

    @Override
    public String spawnable(BlockPosition pos) {
        return TckAnimal.spawnable(world, pos);
    }

    @Override
    public long gameTime() {
        return world.getTotalWorldTime();
    }

    /** この版の世界の底は 0。 */
    @Override
    public int ground() {
        return 4;
    }

    @Override
    public int top() {
        return 255;
    }

    @Override
    public boolean isLoaded(BlockPosition pos) {
        return world.getChunkProvider().chunkExists(pos.x() >> 4, pos.z() >> 4);
    }

    @Override
    public void force(BlockPosition pos, boolean forced) {
        // この版は、ファイルに書いている途中のチャンクを読むと、まだ無いものとして作り直す
        // 書くスレッドの優先度は最低なので、CPU が混んでいると、上げないといつまでも終わらない
        Thread.getAllStackTraces().keySet().stream().filter(thread -> thread.getName().equals("File IO Thread"))
                .forEach(thread -> thread.setPriority(Thread.NORM_PRIORITY));
        try {
            ThreadedFileIOBase.getThreadedIOInstance().waitForFinish();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        ChunkPos chunk = new ChunkPos(at(pos));
        if (forced) {
            force(ForgeChunkManager.requestTicket(PlatformTck.instance, world, ForgeChunkManager.Type.NORMAL), chunk);
        } else {
            ForgeChunkManager.releaseTicket(TICKETS.remove(chunk));
            // この版は、近くにいたプレイヤーが離れたときにだけチャンクを外す
            world.getChunkProvider().queueUnload(world.getChunkFromChunkCoords(chunk.x, chunk.z));
        }
    }

    @Override
    public void rightClick(BlockPosition pos, Direction face, float yaw, float pitch) {
        player.rotationYaw = yaw;
        player.rotationYawHead = yaw;
        player.rotationPitch = pitch;
        EnumFacing side = side(face);
        player.interactionManager.processRightClickBlock(player, world, player.getHeldItemMainhand(), EnumHand.MAIN_HAND, at(pos), side,
                0.5f + side.getFrontOffsetX() * 0.5f, 0.5f + side.getFrontOffsetY() * 0.5f, 0.5f + side.getFrontOffsetZ() * 0.5f);
    }

    @Override
    public String stateAt(BlockPosition pos) {
        return world.getBlockState(at(pos)).getActualState(world, at(pos)).toString();
    }

    @Override
    public String shapeAt(BlockPosition pos) {
        IBlockState state = world.getBlockState(at(pos));
        List<AxisAlignedBB> boxes = new ArrayList<>();
        state.addCollisionBoxToList(world, at(pos), new AxisAlignedBB(at(pos)), boxes, null, false);
        joinBoxes(boxes);
        return boxes.stream().map(box -> box.offset(-pos.x(), -pos.y(), -pos.z()))
                .map(box -> Stream.of(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ).map(edge -> String.valueOf(Math.round(edge * 16)))
                        .collect(Collectors.joining(","))).sorted().collect(Collectors.toList())
                + " hides=" + state.isOpaqueCube() + " suffocates=" + state.causesSuffocation();
    }

    /** 並べて 1 つの箱になるものは、まとめる。1.13 からは、ゲームがまとめて返す。 */
    private static void joinBoxes(List<AxisAlignedBB> boxes) {
        for (int i = 1; i < boxes.size(); i++) {
            for (int j = 0; j < i; j++) {
                AxisAlignedBB joined = boxes.get(i).union(boxes.get(j));
                if (volume(joined) == volume(boxes.get(i)) + volume(boxes.get(j))) {
                    boxes.set(j, joined);
                    boxes.remove(i);
                    i = 0;
                    break;
                }
            }
        }
    }

    private static double volume(AxisAlignedBB box) {
        return (box.maxX - box.minX) * (box.maxY - box.minY) * (box.maxZ - box.minZ);
    }

    @Override
    public void breakBlock(BlockPosition pos) {
        player.interactionManager.tryHarvestBlock(at(pos));
    }

    @Override
    public void breakBlockInCreative(BlockPosition pos) {
        player.interactionManager.setGameType(GameType.CREATIVE);
        player.interactionManager.tryHarvestBlock(at(pos));
        player.interactionManager.setGameType(GameType.SURVIVAL);
    }

    @Override
    public float breakProgress(BlockPosition pos) {
        player.onGround = true;
        return world.getBlockState(at(pos)).getPlayerRelativeBlockHardness(player, world, at(pos));
    }

    @Override
    public List<CrossItemStack> takeDrops(BlockPosition pos) {
        List<CrossItemStack> drops = new ArrayList<>();
        for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(at(pos)).grow(8, 64, 8))) {
            // ほかの山にまとめられて消えるものが、次の tick まで元の個数のまま残っている
            if (!drop.isDead) {
                drops.add(CrossForgeRuntime.get().backend().stacks().wrap(drop.getItem()));
                drop.setDead();
            }
        }
        return drops;
    }

    @Override
    public Optional<TckPort> port(BlockPosition pos, Direction side) {
        return query(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, pos, side).map(TckItemHandler::new);
    }

    @Override
    public Optional<TckEnergyPort> energyPort(BlockPosition pos, Direction side) {
        return query(CapabilityEnergy.ENERGY, pos, side).map(TckEnergyHandler::new);
    }

    @Override
    public Optional<TckFluidPort> fluidPort(BlockPosition pos, Direction side) {
        return query(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, pos, side).map(TckFluidHandler::new);
    }

    /** ほかの MOD と同じ問い合わせ方で得た、出し入れの口。 */
    private <T> Optional<T> query(Capability<T> capability, BlockPosition pos, Direction side) {
        TileEntity entity = world.getTileEntity(at(pos));
        return entity == null || !entity.hasCapability(capability, side(side)) ? Optional.empty() : Optional.of(entity.getCapability(capability, side(side)));
    }

    /** この版の口は無効にならない。覚え書きを持つ MOD は、隣のブロックの変化で問い合わせ直す。 */
    @Override
    public void onPortInvalidated(BlockPosition pos, Direction side, Runnable listener) {
        BlockPos at = at(pos);
        MinecraftForge.EVENT_BUS.register(new Object() {
            @SubscribeEvent
            public void onNotify(BlockEvent.NeighborNotifyEvent event) {
                if (event.getPos().equals(at)) {
                    listener.run();
                }
            }
        });
    }

    @Override
    public void onEnergyPortInvalidated(BlockPosition pos, Direction side, Runnable listener) {
        onPortInvalidated(pos, side, listener);
    }

    @Override
    public void onFluidPortInvalidated(BlockPosition pos, Direction side, Runnable listener) {
        onPortInvalidated(pos, side, listener);
    }

    @Override
    public TckPlayer player(String name) {
        return new PlatformTckPlayer(world.getMinecraftServer().getPlayerList().getPlayerByUsername(name), null);
    }

    @Override
    public TckPlayer join(String name) {
        return PlatformTckPlayer.join(world, name);
    }

    @Override
    public boolean checksLiving() {
        return true;
    }

    @Override
    public TckWorld nether() {
        return new PlatformTckWorld(netherWorld(), player);
    }

    /** この版の tp は、ワールドをまたがない。 */
    @Override
    public void toNether(String name) {
        move(name, DimensionType.NETHER, Position.of(8.5, 128, 8.5));
    }

    @Override
    public void toOverworld(String name, Position feet) {
        move(name, DimensionType.OVERWORLD, feet);
    }

    private void move(String name, DimensionType to, Position feet) {
        world.getMinecraftServer().getPlayerList().getPlayerByUsername(name).changeDimension(to.getId(),
                (level, entity, yaw) -> entity.setLocationAndAngles(feet.x(), feet.y(), feet.z(), yaw, 0));
    }

    private WorldServer netherWorld() {
        return world.getMinecraftServer().getWorld(DimensionType.NETHER.getId());
    }

    /**
     * この版のレジストリの名前は複数形で、タグ、ブロックエンティティの種類、画面のレジストリは無い。
     * 期待値を全ターゲットで 1 組にするため、同じ役目のもの（道具の指定、保存する種類の名前、画面を開くための表）を、現代版の名前で並べる。
     */
    @Override
    public List<String> registered(String namespace) {
        List<String> names = new ArrayList<>();
        RegistryManager.ACTIVE.takeSnapshot(false).forEach((registry, snapshot) -> snapshot.ids.keySet().stream()
                .filter(id -> id.getResourceDomain().equals(namespace))
                .forEach(id -> names.add((registry.equals(GameData.RECIPES) ? "recipe" : registry.toString().replaceFirst("entities$", "entity_type").replaceFirst("s$", "")) + " " + id)));
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block.getRegistryName().getResourceDomain().equals(namespace)) {
                IBlockState state = block.getDefaultState();
                if (block.getHarvestTool(state) != null) {
                    names.add("minecraft:block #minecraft:mineable/" + block.getHarvestTool(state) + " " + block.getRegistryName());
                }
                if (block.hasTileEntity(state)) {
                    names.add("minecraft:block_entity_type "
                            + block.createTileEntity(world, state).writeToNBT(new NBTTagCompound()).getCompoundTag("crossforge2").getString("type"));
                }
            }
        }
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getRegistryName().getResourceDomain().equals(namespace)) {
                for (int ore : OreDictionary.getOreIDs(new ItemStack(item))) {
                    String tag = tag(OreDictionary.getOreName(ore));
                    names.add("minecraft:item #" + tag + " " + item.getRegistryName());
                    // ほかのターゲットでは、鉱石のタグはブロックにも付く
                    if (tag.startsWith("forge:ores/") && item instanceof ItemBlock) {
                        names.add("minecraft:block #" + tag + " " + item.getRegistryName());
                    }
                }
            }
        }
        Map<?, ?> screens = (Map<?, ?>) PlatformTck.read(PlatformTck.read(CrossForgeRuntime.get().backend(), "screens"), "layouts");
        screens.keySet().stream().filter(id -> id.toString().startsWith(namespace + ":")).forEach(id -> names.add("minecraft:menu " + id));
        names.sort(null);
        return names;
    }

    /** 鉱石辞書の名前を、Forge 1.19 のタグの名前で並べる。例: {@code ingotTin} は {@code forge:ingots/tin} */
    private static String tag(String ore) {
        Matcher name = ORE_NAME.matcher(ore);
        return !name.matches() ? ore : "forge:" + name.group(1).replace("stick", "rod") + "s/" + name.group(2).replaceAll("(?<!^)([A-Z])", "_$1").toLowerCase(Locale.ROOT);
    }

    @Override
    public int blockLight(BlockPosition pos) {
        return world.getLightFor(EnumSkyBlock.BLOCK, at(pos));
    }

    @Override
    public long oreSeed() {
        return oreWorld().getSeed();
    }

    @Override
    public Set<BlockPosition> ores(String block, int chunks) {
        World ores = oreWorld();
        // この版は、東と南のチャンクができてから鉱石を置くので、1 つ外側まで作る
        for (int x = 0; x <= chunks; x++) {
            for (int z = 0; z <= chunks; z++) {
                ores.getChunkFromChunkCoords(x, z);
            }
        }
        Block wanted = Block.getBlockFromName(block);
        Set<BlockPosition> found = new HashSet<>();
        for (int x = 0; x < chunks * 16; x++) {
            for (int z = 0; z < chunks * 16; z++) {
                for (int y = 0; y < 128; y++) {
                    if (ores.getBlockState(new BlockPos(x, y, z)).getBlock() == wanted) {
                        found.add(BlockPosition.of(x, y, z));
                    }
                }
            }
        }
        return found;
    }

    private static World oreWorld() {
        if (!DimensionManager.isDimensionRegistered(ORES)) {
            DimensionManager.registerDimension(ORES, DimensionType.register("crossforge2_tck_ores", "", ORES, OreProvider.class, false));
        }
        if (DimensionManager.getWorld(ORES) == null) {
            DimensionManager.initDimension(ORES);
        }
        return DimensionManager.getWorld(ORES);
    }

    /** 石の上に草ブロックを 1 段だけ敷いた平らなワールド。ほかのターゲットでは data/crossforge2_tck/dimension/ores.json に書く。 */
    public static final class OreProvider extends WorldProvider {
        @Override
        public DimensionType getDimensionType() {
            return DimensionType.getById(ORES);
        }

        @Override
        public IChunkGenerator createChunkGenerator() {
            return new ChunkGeneratorFlat(world, world.getSeed(), false, "3;minecraft:bedrock,125*minecraft:stone,minecraft:grass;1");
        }
    }

    @Override
    public void fastForward(int ticks) {
        PlatformTck.instance.fastForward = ticks;
    }

    /** この版の口には、取り引きが無い。 */
    @Override
    public void inTransaction(Runnable action) {
    }

    @Override
    public void checkTransactions(BlockPosition pos, Direction first, Direction second) {
    }

    private static EnumFacing side(Direction side) {
        return side == null ? null : EnumFacing.valueOf(side.name());
    }

    private static BlockPos at(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }
}
