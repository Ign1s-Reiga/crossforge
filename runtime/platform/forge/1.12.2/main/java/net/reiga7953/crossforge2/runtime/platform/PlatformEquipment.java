package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.runtime.TranslatedText;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentCore;
import net.reiga7953.crossforge2.spi.EquipmentEvent;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** 装備の力と戦いの通知を、ゲームのイベントにつなぐ。頼まれたものだけを聞く。イベントを受けるクラスは、public でなければならない。 */
final class PlatformEquipment implements EquipmentBackend {
    @Override
    public Optional<EquipmentKind> kind(CrossItemStack stack) {
        return EquipmentKinds.of(((PlatformStack) stack).stack());
    }

    @Override
    public void listen(Set<EquipmentEvent> needs, EquipmentCore core) {
        if (needs.contains(EquipmentEvent.BONUS)) {
            MinecraftForge.EVENT_BUS.register(new Bonuses(core));
        }
        // 説明は、クライアントだけが作る
        if (needs.contains(EquipmentEvent.TOOLTIP) && FMLCommonHandler.instance().getSide().isClient()) {
            MinecraftForge.EVENT_BUS.register(new Tooltips());
        }
        if (needs.contains(EquipmentEvent.STRIKE)) {
            MinecraftForge.EVENT_BUS.register(new Strikes(core));
        }
        if (needs.contains(EquipmentEvent.BREAKING)) {
            MinecraftForge.EVENT_BUS.register(new Breakings(core));
        }
        if (needs.contains(EquipmentEvent.KILL)) {
            MinecraftForge.EVENT_BUS.register(new Kills(core));
        }
        if (needs.contains(EquipmentEvent.SPAWN)) {
            MinecraftForge.EVENT_BUS.register(new Spawns(core));
        }
    }

    private static EntityEquipmentSlot slot(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAIN_HAND ? EntityEquipmentSlot.MAINHAND : EntityEquipmentSlot.valueOf(slot.name());
    }

    /** その生き物に無い能力値なら null。 */
    private static IAttributeInstance attribute(EntityLivingBase entity, BonusKind kind) {
        switch (kind) {
            case ATTACK_DAMAGE:
                return entity.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
            case ATTACK_SPEED:
                return entity.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED);
            case ARMOR:
                return entity.getEntityAttribute(SharedMonsterAttributes.ARMOR);
            case MAX_HEALTH:
                return entity.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
            case MOVEMENT_SPEED:
                return entity.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
            default:
                return null;
        }
    }

    /** 印は名前で決まり、同じ印のものは 1 つだけになる。 */
    private static void set(EntityLivingBase entity, String owner, BonusKind kind, double amount, boolean saved) {
        IAttributeInstance attribute = attribute(entity, kind);
        if (attribute == null) {
            return;
        }
        String name = "crossforge2:" + owner + "/" + kind.name().toLowerCase(Locale.ROOT);
        UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
        AttributeModifier old = attribute.getModifier(id);
        if ((old == null ? 0 : old.getAmount()) == amount) {
            return;
        }
        attribute.removeModifier(id);
        if (amount != 0) {
            attribute.applyModifier(new AttributeModifier(id, name, amount, kind == BonusKind.MOVEMENT_SPEED ? 1 : 0).setSaved(saved));
        }
    }

    /** 利き手で直接当てた人。とげの鎧と飛び道具は、直接の相手かダメージの名前が違う。 */
    private static EntityPlayerMP attacker(DamageSource source) {
        return source.getImmediateSource() instanceof EntityPlayerMP && source.getDamageType().equals("player") ? (EntityPlayerMP) source.getImmediateSource() : null;
    }

    public static final class Bonuses {
        private final EquipmentCore core;

        Bonuses(EquipmentCore core) {
            this.core = core;
        }

        /** ゲームは、読み込んだ直後の装備も、変わったものとして知らせる。 */
        @SubscribeEvent
        public void onChange(LivingEquipmentChangeEvent event) {
            if (event.getSlot() == EntityEquipmentSlot.OFFHAND) {
                return;
            }
            EquipmentSlot slot = event.getSlot() == EntityEquipmentSlot.MAINHAND ? EquipmentSlot.MAIN_HAND : EquipmentSlot.valueOf(event.getSlot().name());
            Map<BonusKind, Double> bonuses = core.bonuses(slot, new PlatformStack(event.getTo()));
            for (BonusKind kind : BonusKind.values()) {
                set(event.getEntityLiving(), "bonus/" + slot.name().toLowerCase(Locale.ROOT), kind, bonuses.getOrDefault(kind, 0.0), false);
            }
        }

        /** 道具が効かないブロックは、元のまま。 */
        @SubscribeEvent
        public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
            ItemStack stack = event.getEntityPlayer().getHeldItemMainhand();
            if (stack.getDestroySpeed(event.getState()) > 1) {
                event.setNewSpeed(core.miningSpeed(new PlatformStack(stack), event.getNewSpeed()));
            }
        }
    }

    public static final class Tooltips {
        @SubscribeEvent
        public void onTooltip(ItemTooltipEvent event) {
            for (TranslatedText line : CrossForgeRuntime.get().equipmentTooltip(new PlatformStack(event.getItemStack()))) {
                event.getToolTip().add(I18n.format(line.key(), line.args().toArray()));
            }
        }
    }

    /** ほかの MOD が決めたあとの値と、取り消されなかったものだけを見るように、最後に聞く。 */
    public static final class Strikes {
        private final EquipmentCore core;

        Strikes(EquipmentCore core) {
            this.core = core;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onDamage(LivingDamageEvent event) {
            EntityPlayerMP player = attacker(event.getSource());
            if (player != null) {
                core.strike(new PlatformPlayer(player), new PlatformStack(player.getHeldItemMainhand()), PlatformEntities.host(event.getEntityLiving()), event.getAmount());
            }
        }
    }

    public static final class Breakings {
        private final EquipmentCore core;

        Breakings(EquipmentCore core) {
            this.core = core;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onBreak(BlockEvent.BreakEvent event) {
            if (event.getPlayer() instanceof EntityPlayerMP && event.getState().getBlock().canHarvestBlock(event.getWorld(), event.getPos(), event.getPlayer())) {
                EntityPlayerMP player = (EntityPlayerMP) event.getPlayer();
                core.breaking(new PlatformPlayer(player), new PlatformStack(player.getHeldItemMainhand()), new PlatformWorld(event.getWorld()),
                        NativeValues.position(event.getPos()), BlockStates.of(event.getState().getActualState(event.getWorld(), event.getPos())), new Breaker(player));
            }
        }
    }

    public static final class Kills {
        private final EquipmentCore core;

        Kills(EquipmentCore core) {
            this.core = core;
        }

        /** 落とす物は、まだワールドに入っていない。 */
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onDrops(LivingDropsEvent event) {
            EntityPlayerMP player = attacker(event.getSource());
            if (player != null && !(event.getEntityLiving() instanceof EntityPlayer)) {
                core.kill(new PlatformPlayer(player), new PlatformStack(player.getHeldItemMainhand()), PlatformEntities.host(event.getEntityLiving()),
                        new Kill(player, event.getEntityLiving(), event.getDrops()));
            }
        }
    }

    /** 装備を付けるのがワールドに入れたあとになることもあるので、その tick の終わりまでためる。サーバーのスレッドだけが使う。 */
    public static final class Spawns {
        /** 済んだ印。敵と一緒に保存される。 */
        private static final String MARK = "crossforge2:spawned";

        private final EquipmentCore core;
        private List<EntityLiving> joined = new ArrayList<>();

        Spawns(EquipmentCore core) {
            this.core = core;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onJoin(EntityJoinWorldEvent event) {
            Entity entity = event.getEntity();
            if (entity instanceof EntityLiving && entity instanceof IMob && !event.getWorld().isRemote && !entity.getEntityData().hasKey(MARK)) {
                joined.add((EntityLiving) entity);
            }
        }

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || joined.isEmpty()) {
                return;
            }
            List<EntityLiving> now = joined;
            // 処理の中で湧いた敵は、次の tick に回す
            joined = new ArrayList<>();
            for (EntityLiving mob : now) {
                if (mob.isEntityAlive() && !mob.getEntityData().hasKey(MARK)) {
                    mob.getEntityData().setBoolean(MARK, true);
                    core.spawn(PlatformEntities.host(mob), new PlatformWorld(mob.world), new Spawn(mob));
                }
            }
        }
    }

    private static final class Breaker implements BreakHost {
        private final EntityPlayerMP player;

        Breaker(EntityPlayerMP player) {
            this.player = player;
        }

        @Override
        public boolean isCreative() {
            return player.capabilities.isCreativeMode;
        }

        /** この版の道具は、最大を超えたときに壊れるので、ほかの版より 1 回多い。 */
        @Override
        public int usesLeft() {
            ItemStack stack = player.getHeldItemMainhand();
            return stack.isItemStackDamageable() ? stack.getMaxDamage() - stack.getItemDamage() + 1 : Integer.MAX_VALUE;
        }

        /** ゲームの口は、掘れるブロックかを、呼ぶ側に任せている。岩盤と液体は、手では掘れない。 */
        @Override
        public boolean mine(BlockPosition position) {
            BlockPos at = NativeValues.position(position);
            IBlockState block = player.world.getBlockState(at);
            return block.getBlockHardness(player.world, at) >= 0 && !block.getMaterial().isLiquid() && player.interactionManager.tryHarvestBlock(at);
        }
    }

    private static final class Kill implements KillHost {
        private final EntityPlayerMP player;
        private final EntityLivingBase target;
        private final List<EntityItem> drops;

        Kill(EntityPlayerMP player, EntityLivingBase target, List<EntityItem> drops) {
            this.player = player;
            this.target = target;
            this.drops = drops;
        }

        @Override
        public void gatherDrops() {
            drops.forEach(drop -> drop.setPosition(player.posX, player.posY, player.posZ));
        }

        @Override
        public void addExperience(int points) {
            for (int left = points; left > 0; ) {
                int orb = EntityXPOrb.getXPSplit(left);
                left -= orb;
                target.world.spawnEntity(new EntityXPOrb(target.world, target.posX, target.posY, target.posZ, orb));
            }
        }
    }

    private static final class Spawn implements SpawnHost {
        private final EntityLiving mob;

        Spawn(EntityLiving mob) {
            this.mob = mob;
        }

        @Override
        public CrossItemStack equipment(EquipmentSlot slot) {
            return new PlatformStack(mob.getItemStackFromSlot(slot(slot)).copy());
        }

        /** 1 を超える値は、必ず、傷めずに落とす印。 */
        @Override
        public void setEquipment(EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops) {
            mob.setItemStackToSlot(slot(slot), ((PlatformStack) stack).stack());
            if (alwaysDrops) {
                mob.setDropChance(slot(slot), 2);
            }
        }

        @Override
        public void addBonus(BonusKind kind, double amount) {
            set(mob, "spawn", kind, amount, true);
            if (kind == BonusKind.MAX_HEALTH) {
                mob.setHealth(mob.getMaxHealth());
            }
        }

        /** この版の名前は文字列だけなので、翻訳のキーを持てない。サーバーの言語で書く。entity. で始まるキーは、生成器が .name を付けている。 */
        @Override
        public void setName(String key) {
            String entity = key + ".name";
            mob.setCustomNameTag(net.minecraft.util.text.translation.I18n.translateToLocal(
                    net.minecraft.util.text.translation.I18n.canTranslate(entity) ? entity : key));
        }
    }
}
