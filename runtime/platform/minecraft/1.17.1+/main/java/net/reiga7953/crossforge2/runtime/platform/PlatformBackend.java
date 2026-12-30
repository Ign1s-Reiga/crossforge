package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.world.item.ItemStack;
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
import net.reiga7953.crossforge2.spi.ProjectileBackend;
import net.reiga7953.crossforge2.spi.RecipeBackend;
import net.reiga7953.crossforge2.spi.RegistryBackend;
import net.reiga7953.crossforge2.spi.ScreenBackend;
import net.reiga7953.crossforge2.spi.StackBackend;
import net.reiga7953.crossforge2.spi.WorldDataBackend;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Optional;

/** 登録、プレイヤーのデータ、通信の部品を束ねる。部品の中身は、ローダーとバージョンの範囲ごとにある。 */
public final class PlatformBackend implements CrossForgeBackend, StackBackend {
    /** SLF4J は 1.18 から。 */
    private static final Logger LOG = LogManager.getLogger("CrossForge");

    final Registration registration = new Registration();
    private final PlatformNetwork network = new PlatformNetwork();
    final PlatformAttachments attachments = new PlatformAttachments();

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
        return PlatformEnvironment.side();
    }

    @Override
    public boolean isDevelopment() {
        return PlatformEnvironment.isDevelopment();
    }

    @Override
    public void warn(String message) {
        LOG.warn(message);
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
    public CrossItemStack wrap(Object nativeStack) {
        return new PlatformStack((ItemStack) nativeStack);
    }

    @Override
    public Object unwrap(CrossItemStack stack) {
        return ((PlatformStack) stack).stack();
    }

    @Override
    public PlatformNetwork network() {
        return network;
    }

    @Override
    public Optional<AttachmentBackend> attachments() {
        return Optional.of(attachments);
    }

    @Override
    public Optional<FluidBackend> fluids() {
        return Optional.of(registration.fluids);
    }

    @Override
    public Optional<BlockEntityBackend> blockEntities() {
        return Optional.of(registration.blockEntities);
    }

    @Override
    public Optional<ScreenBackend> screens() {
        return Optional.of(registration.screens);
    }

    @Override
    public Optional<RecipeBackend> recipes() {
        return Optional.of(new PlatformRecipes());
    }

    @Override
    public Optional<EntityBackend> entities() {
        return Optional.of(new PlatformEntities());
    }

    @Override
    public Optional<MobBackend> mobs() {
        return MobSupport.backend();
    }

    @Override
    public Optional<GearBackend> gear() {
        return GearSupport.backend();
    }

    @Override
    public Optional<ProjectileBackend> projectiles() {
        return ProjectileSupport.backend();
    }

    @Override
    public Optional<EquipmentBackend> equipment() {
        return EquipmentSupport.backend();
    }

    @Override
    public Optional<LootBackend> loot() {
        return LootSupport.backend();
    }

    @Override
    public Optional<EnchantmentBackend> enchantments() {
        return EnchantmentSupport.backend();
    }

    @Override
    public Optional<WorldDataBackend> worldData() {
        return Optional.of(new PlatformWorldData());
    }

    @Override
    public Optional<CrossItemStack> create(Id item, int count) {
        return PlatformStack.create(item, count);
    }

    @Override
    public CrossItemStack copy(CrossItemStack stack, int count) {
        return new PlatformStack(PlatformStack.copy(((PlatformStack) stack).stack(), count));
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
        return PlatformStack.maxStackSize(item);
    }
}
