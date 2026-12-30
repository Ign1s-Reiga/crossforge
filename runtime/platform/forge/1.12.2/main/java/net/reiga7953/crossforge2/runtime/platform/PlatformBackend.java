package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.FMLLaunchHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.Side;
import net.reiga7953.crossforge2.api.Target;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.spi.AttachmentBackend;
import net.reiga7953.crossforge2.spi.BlockEntityBackend;
import net.reiga7953.crossforge2.spi.CrossForgeBackend;
import net.reiga7953.crossforge2.spi.EnchantmentBackend;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.FluidBackend;
import net.reiga7953.crossforge2.spi.GearBackend;
import net.reiga7953.crossforge2.spi.LootBackend;
import net.reiga7953.crossforge2.spi.MobBackend;
import net.reiga7953.crossforge2.spi.NetworkBackend;
import net.reiga7953.crossforge2.spi.ProjectileBackend;
import net.reiga7953.crossforge2.spi.RecipeBackend;
import net.reiga7953.crossforge2.spi.RegistryBackend;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.StackBackend;
import net.reiga7953.crossforge2.spi.WorldDataBackend;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Optional;

/** 登録、プレイヤーのデータ、通信の部品を束ねる。 */
public final class PlatformBackend implements CrossForgeBackend, StackBackend {
    private static final Logger LOG = LogManager.getLogger("CrossForge");

    final Registration registration = new Registration();
    final PlatformAttachments attachments = new PlatformAttachments();
    final PlatformScreens screens = new PlatformScreens();
    final PlatformMobs mobs = new PlatformMobs();
    final PlatformProjectiles projectiles = new PlatformProjectiles();
    final PlatformEnchantments enchantments = new PlatformEnchantments();
    private final PlatformNetwork network = new PlatformNetwork();

    @Override
    public Target target() {
        return PlatformTarget.CURRENT;
    }

    @Override
    public int spiLevel() {
        return SPI_LEVEL;
    }

    @Override
    public Side physicalSide() {
        return FMLCommonHandler.instance().getSide().isClient() ? Side.CLIENT : Side.DEDICATED_SERVER;
    }

    @Override
    public boolean isDevelopment() {
        return FMLLaunchHandler.isDeobfuscatedEnvironment();
    }

    @Override
    public void warn(String message) {
        LOG.warn(message);
    }

    /** この版のローダーは、専用の例外でなければエラー画面ではなくクラッシュレポートになる。 */
    @Override
    public RuntimeException startupFailure(RuntimeException problem) {
        return physicalSide() == Side.CLIENT ? StartupErrorScreen.create(problem) : problem;
    }

    @Override
    public RegistryBackend registry() {
        return registration;
    }

    @Override
    public StackBackend stacks() {
        return this;
    }

    @Override
    public NetworkBackend network() {
        return network;
    }

    @Override
    public Optional<AttachmentBackend> attachments() {
        return Optional.of(attachments);
    }

    @Override
    public Optional<FluidBackend> fluids() {
        return Optional.of(Fluids::register);
    }

    @Override
    public Optional<BlockEntityBackend> blockEntities() {
        return Optional.of(registration.blockEntities);
    }

    @Override
    public Optional<EntityBackend> entities() {
        return Optional.of(new PlatformEntities());
    }

    @Override
    public Optional<MobBackend> mobs() {
        return Optional.of(mobs);
    }

    @Override
    public Optional<GearBackend> gear() {
        return Optional.of(registration.gears);
    }

    @Override
    public Optional<ProjectileBackend> projectiles() {
        return Optional.of(projectiles);
    }

    @Override
    public Optional<EquipmentBackend> equipment() {
        return Optional.of(new PlatformEquipment());
    }

    @Override
    public Optional<LootBackend> loot() {
        return Optional.of(new ChestLoot());
    }

    @Override
    public Optional<EnchantmentBackend> enchantments() {
        return Optional.of(enchantments);
    }

    @Override
    public Optional<WorldDataBackend> worldData() {
        return Optional.of(new PlatformWorldData());
    }

    @Override
    public Optional<ScreenBackend> screens() {
        return Optional.of(screens);
    }

    @Override
    public Optional<RecipeBackend> recipes() {
        return Optional.of(new PlatformRecipes());
    }

    @Override
    public CrossItemStack wrap(Object nativeStack) {
        return new PlatformStack((ItemStack) nativeStack);
    }

    @Override
    public Object unwrap(CrossItemStack stack) {
        return ((PlatformStack) stack).stack();
    }

    @Override
    public Optional<CrossItemStack> create(Id item, int count) {
        return PlatformStack.find(item, count).map(PlatformStack::new);
    }

    @Override
    public CrossItemStack copy(CrossItemStack stack, int count) {
        return new PlatformStack(ItemHandlerHelper.copyStackWithSize(((PlatformStack) stack).stack(), count));
    }

    @Override
    public boolean sameItemAndData(CrossItemStack a, CrossItemStack b) {
        return PlatformStack.same(((PlatformStack) a).stack(), ((PlatformStack) b).stack());
    }

    @Override
    public int maxStackSize(CrossItemStack stack) {
        return ((PlatformStack) stack).stack().getMaxStackSize();
    }

    @Override
    public int maxStackSize(Id item) {
        return PlatformStack.find(item, 1).map(ItemStack::getMaxStackSize).orElse(0);
    }
}
