package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.IRegistry;
import net.minecraft.world.EnumLightType;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.storage.ThreadedFileIOBase;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.tck.TckEnergyPort;
import net.reiga7953.crossforge2.tck.TckFluidPort;
import net.reiga7953.crossforge2.tck.TckPlayer;
import net.reiga7953.crossforge2.tck.TckPort;
import net.reiga7953.crossforge2.tck.TckWorld;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** ワールドの操作。 */
final class PlatformTckWorld implements TckWorld {
    private final WorldServer level;
    private final EntityPlayerMP player;

    PlatformTckWorld(WorldServer level, EntityPlayerMP player) {
        this.level = level;
        this.player = player;
    }

    @Override
    public void command(String command) {
        level.getServer().getCommandManager().handleCommand(level.getServer().getCommandSource(), TckCommands.translate(command));
    }

    @Override
    public Path dataPacks() {
        return TckVersion.dataPacks(level.getServer());
    }

    @Override
    public void putItem(BlockPosition pos, int slot, String item, int count) {
        command("replaceitem block " + pos.x() + " " + pos.y() + " " + pos.z() + " container." + slot + " " + item + " " + count);
    }

    @Override
    public List<String> spawns(BlockPosition pos) {
        return level.getBiome(at(pos)).getSpawns(EnumCreatureType.CREATURE).stream()
                .map(entry -> EntityType.getId(entry.entityType) + " " + entry.itemWeight + " " + entry.minGroupCount + "-" + entry.maxGroupCount)
                .collect(Collectors.toList());
    }

    /** 前提MODの外に見せているのは、クラスだけ。 */
    @Override
    public List<Position> projectiles() {
        return level.loadedEntityList.stream().filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && entity.isAlive())
                .map(entity -> Position.of(entity.posX, entity.posY, entity.posZ)).collect(Collectors.toList());
    }

    @Override
    public List<String> spawnsIn(String biome, BlockPosition pos) {
        Biome found = ForgeRegistries.BIOMES.getValue(new ResourceLocation(biome));
        return found == null ? Collections.emptyList() : found.getSpawns(EnumCreatureType.CREATURE).stream()
                .map(entry -> EntityType.getId(entry.entityType) + " " + entry.itemWeight + " " + entry.minGroupCount + "-" + entry.maxGroupCount)
                .collect(Collectors.toList());
    }

    private EntityLivingBase livingEntity(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(level, pos).get(0);
    }

    @Override
    public void equip(BlockPosition pos, String slot, CrossItemStack stack) {
        livingEntity(pos).setItemStackToSlot(EntityEquipmentSlot.valueOf(slot), (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    @Override
    public CrossItemStack equipped(BlockPosition pos, String slot) {
        return CrossForgeRuntime.get().backend().stacks().wrap(livingEntity(pos).getItemStackFromSlot(EntityEquipmentSlot.valueOf(slot)));
    }

    /** 前提MODは MOD の言語ファイルをサーバーでも読むので、名前は翻訳した形で分かる。 */
    @Override
    public String living(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(level, pos).stream().map(living -> String.format(Locale.ROOT, "%.1f/%.1f", living.getHealth(), living.getMaxHealth())
                + (living.hasCustomName() ? " " + living.getCustomName().getString() : "")).collect(Collectors.joining(", "));
    }

    @Override
    public void setHealth(BlockPosition pos, float health) {
        livingEntity(pos).setHealth(health);
    }

    @Override
    public List<Integer> takeExperience(BlockPosition pos) {
        List<EntityXPOrb> orbs = level.getEntitiesWithinAABB(EntityXPOrb.class, new AxisAlignedBB(at(pos)).grow(6));
        orbs.forEach(EntityXPOrb::remove);
        return orbs.stream().map(EntityXPOrb::getXpValue).distinct().sorted().collect(Collectors.toList());
    }

    @Override
    public void protect(BlockPosition pos) {
        TckProtection.place = pos == null ? null : at(pos);
    }

    @Override
    public String body(BlockPosition pos) {
        return TckAnimal.body(level, pos);
    }

    @Override
    public String spawnable(BlockPosition pos) {
        return TckAnimal.spawnable(level, pos);
    }

    @Override
    public long gameTime() {
        return level.getGameTime();
    }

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
        // この版は、作ったチャンクの仕上げを次の tick に回す。その前は、壊したブロックのブロックエンティティが外れない
        Chunk chunk = level.getChunkProvider().provideChunk(pos.x() >> 4, pos.z() >> 4, false, false);
        return chunk != null && chunk.isLoaded();
    }

    @Override
    public void force(BlockPosition pos, boolean forced) {
        // この版は、ファイルに書いている途中のチャンクを読むと、まだ無いものとして作り直す
        try {
            ThreadedFileIOBase.getThreadedIOInstance().waitForFinish();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        level.func_212414_b(pos.x() >> 4, pos.z() >> 4, forced);
        if (!forced) {
            // この版は、近くにいたプレイヤーが離れたときにだけチャンクを外す
            level.getChunkProvider().queueUnload(level.getChunk(pos.x() >> 4, pos.z() >> 4));
        }
    }

    @Override
    public void rightClick(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction face, float yaw, float pitch) {
        player.rotationYaw = yaw;
        player.rotationYawHead = yaw;
        player.rotationPitch = pitch;
        player.interactionManager.processRightClickBlock(player, level, player.getHeldItemMainhand(), EnumHand.MAIN_HAND, at(pos), side(face), 0.5f, 0.5f, 0.5f);
    }

    @Override
    public String stateAt(BlockPosition pos) {
        // 状態の無いブロックは Block{minecraft:air}、あるブロックは Block{minecraft:furnace}[...] と書かれる
        return level.getBlockState(at(pos)).toString().replace("Block{", "").replace("}", "");
    }

    @Override
    public String shapeAt(BlockPosition pos) {
        IBlockState state = level.getBlockState(at(pos));
        return state.getCollisionShape(level, at(pos)).toBoundingBoxList().stream()
                .map(box -> Stream.of(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ).map(edge -> String.valueOf(Math.round(edge * 16)))
                        .collect(Collectors.joining(","))).sorted().collect(Collectors.toList())
                + " hides=" + state.isSolid() + " suffocates=" + state.causesSuffocation();
    }

    @Override
    public void breakBlock(BlockPosition pos) {
        player.interactionManager.tryHarvestBlock(at(pos));
    }

    @Override
    public float breakProgress(BlockPosition pos) {
        TckVersion.setOnGround(player);
        return level.getBlockState(at(pos)).getPlayerRelativeBlockHardness(player, level, at(pos));
    }

    @Override
    public List<CrossItemStack> takeDrops(BlockPosition pos) {
        // 取り除いたものも、次の tick まではワールドに残っている
        List<CrossItemStack> drops = new ArrayList<>();
        for (EntityItem drop : level.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(at(pos)).grow(8, 64, 8), EntityItem::isAlive)) {
            drops.add(CrossForgeRuntime.get().backend().stacks().wrap(drop.getItem()));
            drop.remove();
        }
        return drops;
    }

    @Override
    public Optional<TckPort> port(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return find(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, pos, side).map(TckItemHandler::new);
    }

    @Override
    public void onPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        query(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, pos, side).addListener(old -> listener.run());
    }

    @Override
    public Optional<TckEnergyPort> energyPort(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return find(CapabilityEnergy.ENERGY, pos, side).map(TckEnergyHandler::new);
    }

    @Override
    public void onEnergyPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        query(CapabilityEnergy.ENERGY, pos, side).addListener(old -> listener.run());
    }

    @Override
    public Optional<TckFluidPort> fluidPort(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return find(TckFluidHandler.PORT, pos, side).map(TckFluidHandler::new);
    }

    @Override
    public void onFluidPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        query(TckFluidHandler.PORT, pos, side).addListener(old -> listener.run());
    }

    @Override
    public void breakBlockInCreative(BlockPosition pos) {
        player.interactionManager.setGameType(GameType.CREATIVE);
        breakBlock(pos);
        player.interactionManager.setGameType(GameType.SURVIVAL);
    }

    @Override
    public TckPlayer player(String name) {
        return new PlatformTckPlayer(level.getServer().getPlayerList().getPlayerByUsername(name), null);
    }

    @Override
    public TckPlayer join(String name) {
        return PlatformTckPlayer.join(level, name);
    }

    @Override
    public boolean checksLiving() {
        return true;
    }

    @Override
    public TckPlayer joinNether(String name) {
        return PlatformTckPlayer.join(level.getServer().getWorld(DimensionType.NETHER), name);
    }

    /** 採掘の道具は、この版ではタグではなくブロックが持つ。期待値を全ターゲットで 1 組にするため、現代版のタグの名前で並べる。 */
    @Override
    public List<String> registered(String namespace) {
        List<String> names = new ArrayList<>();
        for (ResourceLocation registry : IRegistry.field_212617_f.getKeys()) {
            for (ResourceLocation id : IRegistry.field_212617_f.func_212608_b(registry).getKeys()) {
                if (id.getNamespace().equals(namespace)) {
                    names.add(registry + " " + id);
                }
            }
        }
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block.getRegistryName().getNamespace().equals(namespace)) {
                BlockTags.getCollection().getTagMap().entrySet().stream().filter(tag -> tag.getValue().contains(block))
                        .forEach(tag -> names.add("minecraft:block #" + tag.getKey() + " " + block.getRegistryName()));
                ToolType tool = block.getHarvestTool(block.getDefaultState());
                if (tool != null) {
                    names.add("minecraft:block #minecraft:mineable/" + tool.getName() + " " + block.getRegistryName());
                }
            }
        }
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getRegistryName().getNamespace().equals(namespace)) {
                ItemTags.getCollection().getTagMap().entrySet().stream().filter(tag -> tag.getValue().contains(item))
                        .forEach(tag -> names.add("minecraft:item #" + tag.getKey() + " " + item.getRegistryName()));
            }
        }
        level.getServer().getRecipeManager().getRecipes().stream().filter(recipe -> recipe.getId().getNamespace().equals(namespace))
                .forEach(recipe -> names.add("recipe " + recipe.getId()));
        screens().keySet().stream().filter(id -> id.toString().startsWith(namespace + ":")).forEach(id -> names.add("minecraft:menu " + id));
        names.sort(null);
        return names;
    }

    /** 画面の種類は、この版にはレジストリが無く、前提MODの外にも見せていないので、フィールドを直接読む。 */
    private static Map<?, ?> screens() {
        Object screens = CrossForgeRuntime.get().backend().screens().get();
        try {
            Field kinds = screens.getClass().getDeclaredField("kinds");
            kinds.setAccessible(true);
            return (Map<?, ?>) kinds.get(screens);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** サーバーは次の tick の時刻まで待つので、時計のほうを速くする。戻さない。 */
    @Override
    public void fastForward(int ticks) {
        long start = System.nanoTime();
        Util.nanoTimeSupplier = () -> start + (System.nanoTime() - start) * 1000;
    }

    @Override
    public int blockLight(BlockPosition pos) {
        return level.getLightFor(EnumLightType.BLOCK, at(pos));
    }

    @Override
    public long oreSeed() {
        return oreLevel().getSeed();
    }

    @Override
    public Set<BlockPosition> ores(String block, int chunks) {
        WorldServer ores = oreLevel();
        Block wanted = IRegistry.field_212618_g.get(new ResourceLocation(block));
        Set<BlockPosition> found = new HashSet<>();
        for (int x = 0; x < chunks * 16; x++) {
            for (int z = 0; z < chunks * 16; z++) {
                // 読むときに、チャンクが作られる
                for (int y = 0; y < 128; y++) {
                    if (ores.getBlockState(new BlockPos(x, y, z)).getBlock() == wanted) {
                        found.add(BlockPosition.of(x, y, z));
                    }
                }
            }
        }
        return found;
    }

    /** {@link TckVersion} が足すワールド。 */
    /** この版の Forge は、足したワールドを、初めて使うときに読み込む。 */
    private WorldServer oreLevel() {
        return level.getServer().getWorld(TckVersion.ores());
    }

    /** 1.21.9 より前の口には、取り引きが無い。 */
    @Override
    public void inTransaction(Runnable action) {
    }

    @Override
    public void checkTransactions(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction first,
                                  net.reiga7953.crossforge2.api.world.Direction second) {
    }

    /** ほかの MOD と同じ問い合わせ方で得た、出し入れの口。 */
    private <T> LazyOptional<T> query(Capability<T> capability, BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        TileEntity be = level.getTileEntity(at(pos));
        return be == null ? LazyOptional.empty() : be.getCapability(capability, side(side));
    }

    private <T> Optional<T> find(Capability<T> capability, BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return Optional.ofNullable(query(capability, pos, side).orElse(null));
    }

    private static EnumFacing side(net.reiga7953.crossforge2.api.world.Direction side) {
        return side == null ? null : EnumFacing.valueOf(side.name());
    }

    private static BlockPos at(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }
}
