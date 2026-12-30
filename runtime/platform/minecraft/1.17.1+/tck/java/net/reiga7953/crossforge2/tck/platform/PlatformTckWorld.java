package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** ワールドの操作のうち、ローダーによらないもの。 */
record PlatformTckWorld(ServerLevel level, ServerPlayer player) implements TckWorld {
    @Override
    public void command(String command) {
        TckCommand.run(level.getServer(), command);
    }

    @Override
    public Path dataPacks() {
        return level.getServer().getWorldPath(LevelResource.DATAPACK_DIR);
    }

    /** 1.17.1 の平らなワールドの底は 0、1.18 からは -64。 */
    @Override
    public int ground() {
        return level.dimensionType().minY() + 4;
    }

    @Override
    public boolean isLoaded(BlockPosition pos) {
        return level.getChunkSource().getChunkNow(pos.x() >> 4, pos.z() >> 4) != null;
    }

    private LivingEntity livingEntity(BlockPosition pos) {
        return PlatformTckPlayer.livingAt(level, pos).get(0);
    }

    @Override
    public void equip(BlockPosition pos, String slot, CrossItemStack stack) {
        livingEntity(pos).setItemSlot(EquipmentSlot.valueOf(slot), (ItemStack) CrossForgeRuntime.get().backend().stacks().unwrap(stack));
    }

    @Override
    public CrossItemStack equipped(BlockPosition pos, String slot) {
        return CrossForgeRuntime.get().backend().stacks().wrap(livingEntity(pos).getItemBySlot(EquipmentSlot.valueOf(slot)));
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
        List<ExperienceOrb> orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(at(pos)).inflate(6));
        orbs.forEach(Entity::discard);
        return orbs.stream().map(ExperienceOrb::getValue).distinct().sorted().toList();
    }

    @Override
    public void protect(BlockPosition pos) {
        TckProtection.place = pos == null ? null : at(pos);
    }

    @Override
    public void force(BlockPosition pos, boolean forced) {
        level.setChunkForced(pos.x() >> 4, pos.z() >> 4, forced);
    }

    @Override
    public void rightClick(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction face, float yaw, float pitch) {
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(pitch);
        Direction side = side(face);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at(pos)).add(side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5), side, at(pos), false);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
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
        player.setOnGround(true);
        return level.getBlockState(at(pos)).getDestroyProgress(player, level, at(pos));
    }

    @Override
    public List<CrossItemStack> takeDrops(BlockPosition pos) {
        List<CrossItemStack> drops = new ArrayList<>();
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(at(pos)).inflate(8, 64, 8))) {
            drops.add(CrossForgeRuntime.get().backend().stacks().wrap(drop.getItem()));
            drop.discard();
        }
        return drops;
    }

    @Override
    public Optional<TckPort> port(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return TckPorts.find(level, at(pos), side(side));
    }

    @Override
    public void onPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        TckPorts.onInvalidated(level, at(pos), side(side), listener);
    }

    @Override
    public Optional<TckEnergyPort> energyPort(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return TckPorts.findEnergy(level, at(pos), side(side));
    }

    @Override
    public void onEnergyPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        TckPorts.onEnergyInvalidated(level, at(pos), side(side), listener);
    }

    @Override
    public void breakBlockInCreative(BlockPosition pos) {
        player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
        breakBlock(pos);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
    }

    @Override
    public Optional<TckFluidPort> fluidPort(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side) {
        return TckPorts.findFluid(level, at(pos), side(side));
    }

    @Override
    public void onFluidPortInvalidated(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction side, Runnable listener) {
        TckPorts.onFluidInvalidated(level, at(pos), side(side), listener);
    }

    @Override
    public void inTransaction(Runnable action) {
        TckPorts.inTransaction(action);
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
        return PlatformTckPlayer.join(level.getServer().getLevel(Level.NETHER), name);
    }

    @Override
    public void checkTransactions(BlockPosition pos, net.reiga7953.crossforge2.api.world.Direction first,
                                  net.reiga7953.crossforge2.api.world.Direction second) {
        TckPorts.checkTransactions(level, at(pos), side(first), side(second));
    }

    @Override
    public List<String> registered(String namespace) {
        List<String> names = new ArrayList<>();
        TckNames.registries(level.getServer()).forEach(registry -> registry.entrySet().forEach(entry -> {
            // ID を返すメソッドの名前は版で違う。文字列は、どの版でも ResourceKey[minecraft:item / examplemod:copper_hammer]
            String[] key = entry.getKey().toString().replaceAll("^ResourceKey\\[|]$", "").split(" / ");
            if (key[1].startsWith(namespace + ":")) {
                names.add(key[0] + " " + key[1]);
                TckNames.tags(entry.getValue()).forEach(tag -> names.add(key[0] + " #" + tag + " " + key[1]));
            }
        }));
        TckServer.recipes(level.getServer()).filter(id -> id.startsWith(namespace + ":")).forEach(id -> names.add("recipe " + id));
        names.sort(null);
        return names;
    }

    @Override
    public int blockLight(BlockPosition pos) {
        return level.getBrightness(LightLayer.BLOCK, at(pos));
    }

    @Override
    public long oreSeed() {
        return oreLevel().getSeed();
    }

    @Override
    public Set<BlockPosition> ores(String block, int chunks) {
        ServerLevel ores = oreLevel();
        Set<BlockPosition> found = new HashSet<>();
        for (int x = 0; x < chunks * 16; x++) {
            for (int z = 0; z < chunks * 16; z++) {
                // 読むときに、チャンクが作られる
                for (int y = -64; y < 128; y++) {
                    if (ores.getBlockState(new BlockPos(x, y, z)).toString().contains("{" + block + "}")) {
                        found.add(BlockPosition.of(x, y, z));
                    }
                }
            }
        }
        return found;
    }

    @Override
    public List<String> spawns(BlockPosition pos) {
        return TckSpawns.creatures(level, at(pos));
    }

    @Override
    public List<Position> projectiles() {
        List<Position> found = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.getClass().getSimpleName().equals("CrossForgeProjectile")) {
                found.add(Position.of(entity.getX(), entity.getY(), entity.getZ()));
            }
        }
        return found;
    }

    @Override
    public List<String> spawnsIn(String biome, BlockPosition pos) {
        return TckBiomes.creatures(level, biome, () -> TckWorld.super.spawnsIn(biome, pos));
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

    /** data/crossforge2_tck/dimension/ores.json のワールド。 */
    private ServerLevel oreLevel() {
        for (ServerLevel found : level.getServer().getAllLevels()) {
            if (found.dimension().toString().contains("crossforge2_tck:ores")) {
                return found;
            }
        }
        throw new IllegalStateException("鉱石のワールドがありません");
    }

    @Override
    public void fastForward(int ticks) {
        TckServer.fastForward(level.getServer(), ticks);
    }

    private static Direction side(net.reiga7953.crossforge2.api.world.Direction side) {
        return side == null ? null : Direction.valueOf(side.name());
    }

    private static BlockPos at(BlockPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }
}
