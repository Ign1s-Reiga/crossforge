package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.GameType;
import net.minecraft.world.LightType;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.TicketType;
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

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** ワールドの操作。 */
final class PlatformTckWorld implements TckWorld {
    private final ServerWorld level;
    private final ServerPlayerEntity player;

    PlatformTckWorld(ServerWorld level, ServerPlayerEntity player) {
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
        return TckSpawns.list(level, at(pos));
    }

    /** 前提MODの外に見せているのは、クラスだけ。 */
    @Override
    public List<Position> projectiles() {
        return level.getEntities().filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && entity.isAlive())
                .map(entity -> Position.of(entity.getPositionVec().x, entity.getPositionVec().y, entity.getPositionVec().z)).collect(Collectors.toList());
    }

    @Override
    public List<String> spawnsIn(String biome, BlockPosition pos) {
        Biome found = ForgeRegistries.BIOMES.getValue(new ResourceLocation(biome));
        return found == null ? Collections.emptyList() : found.getSpawns(EntityClassification.CREATURE).stream()
                .map(entry -> EntityType.getKey(entry.entityType) + " " + entry.itemWeight + " " + entry.minGroupCount + "-" + entry.maxGroupCount)
                .collect(Collectors.toList());
    }

    private LivingEntity livingEntity(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(level, pos).get(0);
    }

    @Override
    public void equip(BlockPosition pos, String slot, CrossItemStack stack) {
        livingEntity(pos).setItemStackToSlot(EquipmentSlotType.valueOf(slot), (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    @Override
    public CrossItemStack equipped(BlockPosition pos, String slot) {
        return CrossForgeRuntime.get().backend().stacks().wrap(livingEntity(pos).getItemStackFromSlot(EquipmentSlotType.valueOf(slot)));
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
        List<ExperienceOrbEntity> orbs = level.getEntitiesWithinAABB(ExperienceOrbEntity.class, new AxisAlignedBB(at(pos)).grow(6));
        orbs.forEach(ExperienceOrbEntity::remove);
        return orbs.stream().map(ExperienceOrbEntity::getXpValue).distinct().sorted().collect(Collectors.toList());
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
        return level.getChunkProvider().chunkExists(pos.x() >> 4, pos.z() >> 4);
    }

    @Override
    public void force(BlockPosition pos, boolean forced) {
        level.forceChunk(pos.x() >> 4, pos.z() >> 4, forced);
        // 1.14.2 の強制読み込みでは、ブロックは動くが、生き物は動かない。近くにプレイヤーが居るときと同じ段にする（1.14.3 の強制読み込みと同じ）
        ChunkPos chunk = new ChunkPos(at(pos));
        if (forced) {
            level.getChunkProvider().registerTicket(TicketType.FORCED, chunk, 2, chunk);
        } else {
            level.getChunkProvider().releaseTicket(TicketType.FORCED, chunk, 2, chunk);
        }
    }

    @Override
    public void rightClick(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction face, float yaw, float pitch) {
        player.rotationYaw = yaw;
        player.rotationYawHead = yaw;
        player.rotationPitch = pitch;
        player.interactionManager.func_219441_a(player, level, player.getHeldItemMainhand(), Hand.MAIN_HAND, TckVersion.hit(at(pos), side(face)));
    }

    @Override
    public String stateAt(BlockPosition pos) {
        // 状態の無いブロックは Block{minecraft:air}、あるブロックは Block{minecraft:furnace}[...] と書かれる
        return level.getBlockState(at(pos)).toString().replace("Block{", "").replace("}", "");
    }

    @Override
    public String shapeAt(BlockPosition pos) {
        BlockState state = level.getBlockState(at(pos));
        return state.getCollisionShape(level, at(pos)).toBoundingBoxList().stream()
                .map(box -> Stream.of(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ).map(edge -> String.valueOf(Math.round(edge * 16)))
                        .collect(Collectors.joining(","))).sorted().collect(Collectors.toList())
                + " hides=" + state.isSolid() + " suffocates=" + TckSuffocation.at(state, level, at(pos));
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
        // 1.17 からと同じに、チャンクの準備が終わるまでは見えないことにする。この版は、見えても、ブロックエンティティの tick はまだ始まらない
        if (!level.getChunkProvider().canTick(at(pos))) {
            return Collections.emptyList();
        }
        // 取り除いたものも、次の tick まではワールドに残っている
        List<CrossItemStack> drops = new ArrayList<>();
        for (ItemEntity drop : level.getEntitiesWithinAABB(ItemEntity.class, new AxisAlignedBB(at(pos)).grow(8, 64, 8), ItemEntity::isAlive)) {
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
        return PlatformTckPlayer.join(TckVersion.nether(level.getServer()), name);
    }

    /** 採掘の道具は、この版ではタグではなくブロックが持つ。期待値を全ターゲットで 1 組にするため、現代版のタグの名前で並べる。 */
    @Override
    public List<String> registered(String namespace) {
        List<String> names = new ArrayList<>();
        for (ResourceLocation registry : Registry.REGISTRY.keySet()) {
            for (ResourceLocation id : Registry.REGISTRY.getOrDefault(registry).keySet()) {
                if (id.getNamespace().equals(namespace)) {
                    names.add(registry + " " + id);
                }
            }
        }
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block.getRegistryName().getNamespace().equals(namespace)) {
                BlockTags.getCollection().getOwningTags(block).forEach(tag -> names.add("minecraft:block #" + tag + " " + block.getRegistryName()));
                ToolType tool = block.getHarvestTool(block.getDefaultState());
                if (tool != null) {
                    names.add("minecraft:block #minecraft:mineable/" + tool.getName() + " " + block.getRegistryName());
                }
            }
        }
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getRegistryName().getNamespace().equals(namespace)) {
                ItemTags.getCollection().getOwningTags(item).forEach(tag -> names.add("minecraft:item #" + tag + " " + item.getRegistryName()));
            }
        }
        level.getServer().getRecipeManager().getRecipes().stream().filter(recipe -> recipe.getId().getNamespace().equals(namespace))
                .forEach(recipe -> names.add("recipe " + recipe.getId()));
        names.sort(null);
        return names;
    }

    /** サーバーは次の tick の時刻まで待つので、時計のほうを速くする。戻さない。 */
    @Override
    public void fastForward(int ticks) {
        long start = System.nanoTime();
        Util.nanoTimeSupplier = () -> start + (System.nanoTime() - start) * 1000;
    }

    @Override
    public int blockLight(BlockPosition pos) {
        return level.func_175642_b(LightType.BLOCK, at(pos));
    }

    @Override
    public long oreSeed() {
        return oreLevel().getSeed();
    }

    @Override
    public Set<BlockPosition> ores(String block, int chunks) {
        ServerWorld ores = oreLevel();
        Block wanted = Registry.BLOCK.getOrDefault(new ResourceLocation(block));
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

    /** {@link TckVersion} が足すワールド。この版の Forge は、初めて使うときに読み込む。 */
    private ServerWorld oreLevel() {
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

    private static Direction side(net.reiga7953.crossforge2.api.world.Direction side) {
        return side == null ? null : Direction.valueOf(side.name());
    }

    private static BlockPos at(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }
}
