package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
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
import net.minecraft.util.registry.Registry;
import net.minecraft.world.GameType;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeContainer;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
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
import java.util.Arrays;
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
        level.getServer().getCommands().performCommand(level.getServer().createCommandSourceStack(), command);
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
        return TckSpawns.creatures(level, at(pos));
    }

    /** 前提MODの外に見せているのは、クラスだけ。 */
    @Override
    public List<Position> projectiles() {
        return level.getEntities().filter(entity -> entity.getClass().getSimpleName().equals("CrossForgeProjectile") && entity.isAlive())
                .map(entity -> Position.of(entity.getX(), entity.getY(), entity.getZ())).collect(Collectors.toList());
    }

    @Override
    public List<String> spawnsIn(String biome, BlockPosition pos) {
        // この版の前提MODは、場所のバイオームを見て足すことがある。チャンクのバイオームを、すべて書き換えて調べる
        Biome found = level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getOptional(new ResourceLocation(biome)).orElse(null);
        if (found == null) {
            return Collections.emptyList();
        }
        for (Field field : BiomeContainer.class.getDeclaredFields()) {
            if (field.getType() == Biome[].class) {
                try {
                    field.setAccessible(true);
                    Arrays.fill((Biome[]) field.get(level.getChunkAt(at(pos)).getBiomes()), found);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return spawns(pos);
    }

    private LivingEntity livingEntity(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(level, pos).get(0);
    }

    @Override
    public void equip(BlockPosition pos, String slot, CrossItemStack stack) {
        livingEntity(pos).setItemSlot(EquipmentSlotType.valueOf(slot), (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    @Override
    public CrossItemStack equipped(BlockPosition pos, String slot) {
        return CrossForgeRuntime.get().backend().stacks().wrap(livingEntity(pos).getItemBySlot(EquipmentSlotType.valueOf(slot)));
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
        List<ExperienceOrbEntity> orbs = level.getEntitiesOfClass(ExperienceOrbEntity.class, new AxisAlignedBB(at(pos)).inflate(6));
        orbs.forEach(ExperienceOrbEntity::remove);
        return orbs.stream().map(ExperienceOrbEntity::getValue).distinct().sorted().collect(Collectors.toList());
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
        return level.getChunkSource().getChunkNow(pos.x() >> 4, pos.z() >> 4) != null;
    }

    @Override
    public void force(BlockPosition pos, boolean forced) {
        level.setChunkForced(pos.x() >> 4, pos.z() >> 4, forced);
    }

    @Override
    public void rightClick(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction face, float yaw, float pitch) {
        player.yRot = yaw;
        player.yHeadRot = yaw;
        player.xRot = pitch;
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), Hand.MAIN_HAND, TckVersion.hit(at(pos), side(face)));
    }

    @Override
    public String stateAt(BlockPosition pos) {
        // 状態の無いブロックは Block{minecraft:air}、あるブロックは Block{minecraft:furnace}[...] と書かれる
        return level.getBlockState(at(pos)).toString().replace("Block{", "").replace("}", "");
    }

    @Override
    public String shapeAt(BlockPosition pos) {
        BlockState state = level.getBlockState(at(pos));
        return state.getCollisionShape(level, at(pos)).toAabbs().stream()
                .map(box -> Stream.of(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ).map(edge -> String.valueOf(Math.round(edge * 16)))
                        .collect(Collectors.joining(","))).sorted().collect(Collectors.toList())
                + " hides=" + state.canOcclude() + " suffocates=" + state.isSuffocating(level, at(pos));
    }

    @Override
    public void breakBlock(BlockPosition pos) {
        player.gameMode.destroyBlock(at(pos));
    }

    @Override
    public float breakProgress(BlockPosition pos) {
        TckVersion.setOnGround(player);
        return level.getBlockState(at(pos)).getDestroyProgress(player, level, at(pos));
    }

    @Override
    public List<CrossItemStack> takeDrops(BlockPosition pos) {
        // 1.17 からと同じに、チャンクの準備が終わるまでは見えないことにする。この版は、見えても、ブロックエンティティの tick はまだ始まらない
        if (!level.getChunkSource().isTickingChunk(at(pos))) {
            return Collections.emptyList();
        }
        // 取り除いたものも、次の tick まではワールドに残っている
        List<CrossItemStack> drops = new ArrayList<>();
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AxisAlignedBB(at(pos)).inflate(8, 64, 8), ItemEntity::isAlive)) {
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
        return find(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, pos, side).map(TckFluidHandler::new);
    }

    @Override
    public void onFluidPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        query(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, pos, side).addListener(old -> listener.run());
    }

    @Override
    public void breakBlockInCreative(BlockPosition pos) {
        player.gameMode.setGameModeForPlayer(GameType.CREATIVE);
        breakBlock(pos);
        player.gameMode.setGameModeForPlayer(GameType.SURVIVAL);
    }

    @Override
    public TckPlayer player(String name) {
        return new PlatformTckPlayer(level.getServer().getPlayerList().getPlayerByName(name), null);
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
        return PlatformTckPlayer.join(level.getServer().getLevel(World.NETHER), name);
    }

    /** 採掘の道具は、この版ではタグではなくブロックが持つ。期待値を全ターゲットで 1 組にするため、現代版のタグの名前で並べる。 */
    @Override
    public List<String> registered(String namespace) {
        List<String> names = new ArrayList<>();
        for (ResourceLocation registry : Registry.REGISTRY.keySet()) {
            for (ResourceLocation id : Registry.REGISTRY.get(registry).keySet()) {
                if (id.getNamespace().equals(namespace)) {
                    names.add(registry + " " + id);
                }
            }
        }
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block.getRegistryName().getNamespace().equals(namespace)) {
                BlockTags.getAllTags().getMatchingTags(block).forEach(tag -> names.add("minecraft:block #" + tag + " " + block.getRegistryName()));
                ToolType tool = block.getHarvestTool(block.defaultBlockState());
                if (tool != null) {
                    names.add("minecraft:block #minecraft:mineable/" + tool.getName() + " " + block.getRegistryName());
                }
            }
        }
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getRegistryName().getNamespace().equals(namespace)) {
                ItemTags.getAllTags().getMatchingTags(item).forEach(tag -> names.add("minecraft:item #" + tag + " " + item.getRegistryName()));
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
        Util.timeSource = () -> start + (System.nanoTime() - start) * 1000;
    }

    @Override
    public int blockLight(BlockPosition pos) {
        return level.getBrightness(LightType.BLOCK, at(pos));
    }

    @Override
    public long oreSeed() {
        return oreLevel().getSeed();
    }

    @Override
    public Set<BlockPosition> ores(String block, int chunks) {
        ServerWorld ores = oreLevel();
        Block wanted = Registry.BLOCK.get(new ResourceLocation(block));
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
    private ServerWorld oreLevel() {
        for (ServerWorld found : level.getServer().getAllLevels()) {
            if (TckVersion.dimension(found).equals("crossforge2_tck:ores")) {
                return found;
            }
        }
        throw new IllegalStateException("鉱石のワールドがありません");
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
        TileEntity be = level.getBlockEntity(at(pos));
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
