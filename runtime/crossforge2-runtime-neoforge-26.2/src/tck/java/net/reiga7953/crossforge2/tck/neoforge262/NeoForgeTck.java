package net.reiga7953.crossforge2.tck.neoforge262;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.event.Hand;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.tck.TckHost;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;
import net.reiga7953.crossforge2.tck.TckScenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/** 適合性テストの NeoForge 側。サーバーが起動したら手順を実行し、保存して止める。 */
@Mod(TckMod.MOD_ID)
public final class NeoForgeTck {
    private static final Identifier FOREIGN = Identifier.fromNamespaceAndPath(TckMod.MOD_ID, "odd-name.v2");

    private final List<String> sounds = new ArrayList<>();
    private final List<String> drops = new ArrayList<>();

    public NeoForgeTck(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, event -> event.register(Registries.ITEM, FOREIGN,
                () -> new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, FOREIGN)))));
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, event -> {
            if (event.getSound() != null) {
                sounds.add(event.getSound().value().location().toString());
            }
        });
        NeoForge.EVENT_BUS.addListener(BlockDropsEvent.class, event -> event.getDrops().forEach(drop -> drops.add(describe(drop.getItem()))));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, this::run);
    }

    private void run(ServerStartedEvent event) {
        if (TckNetwork.ENABLED) {
            TckNetwork.serverStarted();
            NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, logout -> event.getServer().halt(false));
            return;
        }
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
        /** tckCompat の 2 回のサーバーの間で、プレイヤーを引き継ぐファイル。 */
        private static final Path SAVED_PLAYER = Path.of("tck-player.dat");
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
        public void reloadPlayer() {
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            player.saveWithoutId(saved);
            player = new FakePlayer(level, player.getGameProfile());
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        }

        @Override
        public String storedAttachment(Id attachment) {
            return savedPlayer().getCompound("neoforge:attachments")
                    .flatMap(attachments -> Optional.ofNullable(attachments.get(attachment.toString())))
                    .map(Object::toString).orElse("missing");
        }

        @Override
        public String storedComponent(Id component) {
            return BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(Identifier.parse(component.toString()))
                    .map(type -> (Object) player.getItemInHand(hand).get(type))
                    .map(Object::toString).orElse("missing");
        }

        @Override
        public void savePlayer() {
            try {
                NbtIo.writeCompressed(savedPlayer(), SAVED_PLAYER);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void loadPlayer() {
            try {
                CompoundTag saved = NbtIo.readCompressed(SAVED_PLAYER, NbtAccounter.unlimitedHeap());
                player = new FakePlayer(level, player.getGameProfile());
                player.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        private CompoundTag savedPlayer() {
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            player.saveWithoutId(saved);
            return saved.buildResult();
        }

        @Override
        public void respawnPlayer() {
            FakePlayer dead = player;
            player = new FakePlayer(level, dead.getGameProfile());
            player.restoreFrom(dead, false);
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
            CraftingInput input = CraftingInput.of(3, 3, Stream.of(grid)
                    .map(id -> id.isEmpty() ? ItemStack.EMPTY
                            : id.equals(HELD) ? player.getMainHandItem().copy() : new ItemStack(item(id))).toList());
            return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input))
                    .map(NeoForgeTck::describe)
                    .orElse("");
        }

        @Override
        public boolean hasContent(String kind, String id) {
            Identifier name = Identifier.parse(id);
            return switch (kind) {
                case "ITEM" -> BuiltInRegistries.ITEM.containsKey(name);
                case "GROUP" -> BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, name)).filter(tag -> tag.size() > 0).isPresent();
                default -> BuiltInRegistries.SOUND_EVENT.containsKey(name);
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
