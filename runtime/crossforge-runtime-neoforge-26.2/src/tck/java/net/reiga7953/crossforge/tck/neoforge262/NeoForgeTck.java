package net.reiga7953.crossforge.tck.neoforge262;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.item.CrossItemStack;
import net.reiga7953.crossforge.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge.tck.TckHost;
import net.reiga7953.crossforge.tck.TckMod;
import net.reiga7953.crossforge.tck.TckScenario;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** 適合性テストの NeoForge 側。サーバーが起動したら手順を実行し、保存して止める。 */
@Mod(TckMod.MOD_ID)
public final class NeoForgeTck {
    private final List<String> sounds = new ArrayList<>();
    private final List<String> drops = new ArrayList<>();

    public NeoForgeTck() {
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "1.0", new TckMod());
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, event -> {
            if (event.getSound() != null) {
                sounds.add(event.getSound().value().location().toString());
            }
        });
        NeoForge.EVENT_BUS.addListener(BlockDropsEvent.class, event -> event.getDrops().forEach(drop -> drops.add(describe(drop.getItem()))));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, this::run);
    }

    private void run(ServerStartedEvent event) {
        try {
            TckScenario.run(new Host(event.getServer().overworld()), Path.of("tck-results"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } finally {
            event.getServer().halt(false);
        }
    }

    private static String describe(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()) + " x" + stack.getCount();
    }

    private final class Host implements TckHost {
        private static final BlockPos CHEST = new BlockPos(0, 100, 0);
        private static final BlockPos COLUMN = new BlockPos(4, 100, 0);

        private final ServerLevel level;
        private final FakePlayer player;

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
        public void holdNew(Id item) {
            hold(new ItemStack(item(item.toString())));
        }

        private void hold(ItemStack stack) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        }

        @Override
        public CrossItemStack held() {
            return CrossForgeRuntime.get().backend().stacks().wrap(player.getMainHandItem());
        }

        @Override
        public void rightClick() {
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
        }

        @Override
        public List<String> drainSounds() {
            List<String> drained = List.copyOf(sounds);
            sounds.clear();
            return drained;
        }

        @Override
        public String craft(String... grid) {
            CraftingInput input = CraftingInput.of(3, 3, Stream.of(grid)
                    .map(id -> id.isEmpty() ? ItemStack.EMPTY
                            : id.equals(HELD) ? player.getMainHandItem().copy() : new ItemStack(item(id))).toList());
            return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input))
                    .map(NeoForgeTck::describe)
                    .orElse("");
        }

        @Override
        public boolean hasContent(String kind, String id, Integer meta) {
            Identifier name = Identifier.parse(id);
            return switch (kind) {
                case "ITEM" -> meta == null && BuiltInRegistries.ITEM.containsKey(name);
                case "GROUP" -> BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, name)).filter(tag -> tag.size() > 0).isPresent();
                default -> BuiltInRegistries.SOUND_EVENT.containsKey(name);
            };
        }

        @Override
        public void rightClickColumn(int height) {
            BlockPos pos = COLUMN.above(height);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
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
            return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id))
                    .orElseThrow(() -> new IllegalStateException("登録されていません: " + id));
        }
    }
}
