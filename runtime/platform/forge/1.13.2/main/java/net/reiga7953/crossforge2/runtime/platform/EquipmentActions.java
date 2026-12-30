package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.block.BlockFlowingFluid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.ForgeHooks;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.equipment.EquipmentSlot;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.TranslatedText;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentCore;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;

/** 装備の力と戦いの通知のうち、イベントの形に関わらない所。イベントの受け口は PlatformEquipment にある。 */
final class EquipmentActions {
    private EquipmentActions() {
    }

    private static EntityEquipmentSlot slot(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAIN_HAND ? EntityEquipmentSlot.MAINHAND : EntityEquipmentSlot.valueOf(slot.name());
    }

    /** 装備が変わった。ゲームは、読み込んだ直後の装備も、変わったものとして知らせる。 */
    static void changed(EquipmentCore core, EntityLivingBase entity, EntityEquipmentSlot at, ItemStack now) {
        if (at == EntityEquipmentSlot.OFFHAND) {
            return;
        }
        EquipmentSlot slot = at == EntityEquipmentSlot.MAINHAND ? EquipmentSlot.MAIN_HAND : EquipmentSlot.valueOf(at.name());
        Map<BonusKind, Double> bonuses = core.bonuses(slot, new PlatformStack(now));
        for (BonusKind kind : BonusKind.values()) {
            BonusModifiers.set(entity, "bonus/" + slot.name().toLowerCase(Locale.ROOT), kind, bonuses.getOrDefault(kind, 0.0), false);
        }
    }

    /** @return 道具が効かないブロックなら、元のまま */
    static float miningSpeed(EquipmentCore core, EntityLivingBase player, IBlockState block, float speed) {
        ItemStack stack = player.getHeldItemMainhand();
        return stack.getDestroySpeed(block) > 1 ? core.miningSpeed(new PlatformStack(stack), speed) : speed;
    }

    /** 利き手で直接当てた人。とげの鎧と飛び道具は、直接の相手かダメージの名前が違う。 */
    private static EntityPlayerMP attacker(DamageSource source) {
        return source.getImmediateSource() instanceof EntityPlayerMP && source.getDamageType().equals("player") ? (EntityPlayerMP) source.getImmediateSource() : null;
    }

    static void strike(EquipmentCore core, DamageSource source, EntityLivingBase target, float damage) {
        EntityPlayerMP player = attacker(source);
        if (player != null) {
            core.strike(new PlatformPlayer(player), new PlatformStack(player.getHeldItemMainhand()), PlatformEntities.host(target), damage);
        }
    }

    static void breaking(EquipmentCore core, EntityPlayer by, BlockPos pos, IBlockState block) {
        if (by instanceof EntityPlayerMP && ForgeHooks.canHarvestBlock(block, by, by.world, pos)) {
            EntityPlayerMP player = (EntityPlayerMP) by;
            core.breaking(new PlatformPlayer(player), new PlatformStack(player.getHeldItemMainhand()), new PlatformWorld(player.world), NativeValues.position(pos),
                    BlockStates.of(block), new Breaker(player));
        }
    }

    /** @param drops これから出す物。まだワールドに入っていない */
    static void kill(EquipmentCore core, DamageSource source, EntityLivingBase target, Collection<EntityItem> drops) {
        EntityPlayerMP player = attacker(source);
        if (player != null && !(target instanceof EntityPlayer)) {
            core.kill(new PlatformPlayer(player), new PlatformStack(player.getHeldItemMainhand()), PlatformEntities.host(target), new Kill(player, target, drops));
        }
    }

    private static final class Breaker implements EquipmentBackend.BreakHost {
        private final EntityPlayerMP player;

        Breaker(EntityPlayerMP player) {
            this.player = player;
        }

        @Override
        public boolean isCreative() {
            return player.isCreative();
        }

        @Override
        public int usesLeft() {
            ItemStack stack = player.getHeldItemMainhand();
            return stack.isDamageable() ? stack.getMaxDamage() - stack.getDamage() : Integer.MAX_VALUE;
        }

        /** ゲームの口は、掘れるブロックかを、呼ぶ側に任せている。岩盤と液体は、手では掘れない。 */
        @Override
        public boolean mine(BlockPosition position) {
            BlockPos at = NativeValues.position(position);
            IBlockState block = player.world.getBlockState(at);
            return block.getBlockHardness(player.world, at) >= 0 && !(block.getBlock() instanceof BlockFlowingFluid) && player.interactionManager.tryHarvestBlock(at);
        }
    }

    private static final class Kill implements EquipmentBackend.KillHost {
        private final EntityPlayerMP player;
        private final EntityLivingBase target;
        private final Collection<EntityItem> drops;

        Kill(EntityPlayerMP player, EntityLivingBase target, Collection<EntityItem> drops) {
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

    static final class Spawn implements EquipmentBackend.SpawnHost {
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
            BonusModifiers.set(mob, "spawn", kind, amount, true);
            if (kind == BonusKind.MAX_HEALTH) {
                mob.setHealth(mob.getMaxHealth());
            }
        }

        @Override
        public void setName(String key) {
            mob.setCustomName(Texts.of(new TranslatedText(key, Collections.emptyList())));
        }
    }
}
