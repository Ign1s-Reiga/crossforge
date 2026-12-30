package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.reiga7953.crossforge2.api.equipment.BonusKind;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.runtime.TranslatedText;
import net.reiga7953.crossforge2.spi.EquipmentBackend;
import net.reiga7953.crossforge2.spi.EquipmentCore;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 装備の力と戦いの通知のうち、どの版でも同じ所。イベントの受け口は、版ごとの PlatformEquipment にある。 */
final class EquipmentActions {
    private EquipmentActions() {
    }

    /** @return 対象にしない場所なら null */
    private static net.reiga7953.crossforge2.api.equipment.EquipmentSlot slot(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> net.reiga7953.crossforge2.api.equipment.EquipmentSlot.MAIN_HAND;
            case HEAD -> net.reiga7953.crossforge2.api.equipment.EquipmentSlot.HEAD;
            case CHEST -> net.reiga7953.crossforge2.api.equipment.EquipmentSlot.CHEST;
            case LEGS -> net.reiga7953.crossforge2.api.equipment.EquipmentSlot.LEGS;
            case FEET -> net.reiga7953.crossforge2.api.equipment.EquipmentSlot.FEET;
            default -> null;
        };
    }

    private static EquipmentSlot slot(net.reiga7953.crossforge2.api.equipment.EquipmentSlot slot) {
        return slot == net.reiga7953.crossforge2.api.equipment.EquipmentSlot.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.valueOf(slot.name());
    }

    /** その生き物に無い能力値なら null。 */
    private static AttributeInstance attribute(LivingEntity entity, BonusKind kind) {
        return switch (kind) {
            case ATTACK_DAMAGE -> entity.getAttribute(Attributes.ATTACK_DAMAGE);
            case ATTACK_SPEED -> entity.getAttribute(Attributes.ATTACK_SPEED);
            case ARMOR -> entity.getAttribute(Attributes.ARMOR);
            case MAX_HEALTH -> entity.getAttribute(Attributes.MAX_HEALTH);
            case MOVEMENT_SPEED -> entity.getAttribute(Attributes.MOVEMENT_SPEED);
            case MINING_SPEED -> null;
        };
    }

    private static void set(LivingEntity entity, String owner, BonusKind kind, double amount, boolean saved) {
        AttributeInstance attribute = attribute(entity, kind);
        if (attribute != null) {
            BonusModifiers.set(attribute, owner + "/" + kind.name().toLowerCase(Locale.ROOT), amount, kind == BonusKind.MOVEMENT_SPEED, saved);
        }
    }

    /** 装備が変わった。ゲームは、読み込んだ直後の装備も、変わったものとして知らせる。 */
    static void changed(EquipmentCore core, LivingEntity entity, EquipmentSlot at, ItemStack now) {
        var slot = slot(at);
        if (slot == null) {
            return;
        }
        Map<BonusKind, Double> bonuses = core.bonuses(slot, new PlatformStack(now));
        for (BonusKind kind : BonusKind.values()) {
            set(entity, "bonus/" + slot.name().toLowerCase(Locale.ROOT), kind, bonuses.getOrDefault(kind, 0.0), false);
        }
    }

    /** @return 道具が効かないブロックなら、元のまま */
    static float miningSpeed(EquipmentCore core, LivingEntity player, BlockState block, float speed) {
        ItemStack stack = player.getMainHandItem();
        return stack.getDestroySpeed(block) > 1 ? core.miningSpeed(new PlatformStack(stack), speed) : speed;
    }

    /** 利き手で直接当てた人。とげの鎧と飛び道具は、直接の相手かダメージの名前が違う。 */
    private static ServerPlayer attacker(DamageSource source) {
        return source.getDirectEntity() instanceof ServerPlayer player && source.getMsgId().equals("player") ? player : null;
    }

    static void strike(EquipmentCore core, DamageSource source, LivingEntity target, float damage) {
        ServerPlayer player = attacker(source);
        if (player != null) {
            core.strike(new PlatformPlayer(player), new PlatformStack(player.getMainHandItem()), PlatformEntities.host(target), damage);
        }
    }

    static void breaking(EquipmentCore core, Player by, BlockPos pos, BlockState block) {
        if (by instanceof ServerPlayer player && block.canHarvestBlock(Levels.of(player), pos, player)) {
            core.breaking(new PlatformPlayer(player), new PlatformStack(player.getMainHandItem()), new PlatformWorld(Levels.of(player)), NativeValues.position(pos),
                    BlockStates.of(block), new Breaker(player));
        }
    }

    /** @param drops これから出す物。まだワールドに入っていない */
    static void kill(EquipmentCore core, DamageSource source, LivingEntity target, Collection<ItemEntity> drops) {
        ServerPlayer player = attacker(source);
        if (player != null && !(target instanceof Player)) {
            core.kill(new PlatformPlayer(player), new PlatformStack(player.getMainHandItem()), PlatformEntities.host(target), new Kill(player, target, drops));
        }
    }

    private record Breaker(ServerPlayer player) implements EquipmentBackend.BreakHost {
        @Override
        public boolean isCreative() {
            return player.isCreative();
        }

        @Override
        public int usesLeft() {
            ItemStack stack = player.getMainHandItem();
            return stack.isDamageableItem() ? stack.getMaxDamage() - stack.getDamageValue() : Integer.MAX_VALUE;
        }

        /** ゲームの口は、掘れるブロックかを、呼ぶ側に任せている。岩盤と液体は、手では掘れない。 */
        @Override
        public boolean mine(BlockPosition position) {
            BlockPos at = NativeValues.position(position);
            BlockState block = Levels.of(player).getBlockState(at);
            return block.getDestroySpeed(Levels.of(player), at) >= 0 && !(block.getBlock() instanceof LiquidBlock) && player.gameMode.destroyBlock(at);
        }
    }

    private record Kill(ServerPlayer player, LivingEntity target, Collection<ItemEntity> drops) implements EquipmentBackend.KillHost {
        @Override
        public void gatherDrops() {
            drops.forEach(drop -> drop.setPos(player.getX(), player.getY(), player.getZ()));
        }

        @Override
        public void addExperience(int points) {
            ExperienceOrb.award((ServerLevel) Levels.of(target), target.position(), points);
        }
    }

    record Spawn(Mob mob) implements EquipmentBackend.SpawnHost {
        @Override
        public CrossItemStack equipment(net.reiga7953.crossforge2.api.equipment.EquipmentSlot slot) {
            return new PlatformStack(mob.getItemBySlot(slot(slot)).copy());
        }

        @Override
        public void setEquipment(net.reiga7953.crossforge2.api.equipment.EquipmentSlot slot, CrossItemStack stack, boolean alwaysDrops) {
            mob.setItemSlot(slot(slot), ((PlatformStack) stack).stack());
            if (alwaysDrops) {
                mob.setGuaranteedDrop(slot(slot));
            }
        }

        @Override
        public void addBonus(BonusKind kind, double amount) {
            set(mob, "spawn", kind, amount, true);
            if (kind == BonusKind.MAX_HEALTH) {
                mob.setHealth(mob.getMaxHealth());
            }
        }

        @Override
        public void setName(String key) {
            mob.setCustomName(Texts.of(new TranslatedText(key, List.of())));
        }
    }
}
