package com.eclipse.mod;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EclipseSword extends SwordItem {
    private static final String[] NAMES = {"คลื่นดาบคราส", "พุ่งเงา", "ตะวันดับ"};

    public EclipseSword() {
        super(Tiers.NETHERITE, 5, -2.4f, new Properties().fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            int skill = stack.getOrCreateTag().getInt("skill");
            if (player.isShiftKeyDown()) {
                skill = (skill + 1) % NAMES.length;
                stack.getOrCreateTag().putInt("skill", skill);
                player.displayClientMessage(Component.literal("§5สกิล: " + NAMES[skill]), true);
            } else {
                cast(server, player, skill);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void cast(ServerLevel level, Player player, int skill) {
        Vec3 look = player.getLookAngle();
        if (skill == 0) {
            for (int i = 2; i <= 10; i += 2) {
                Vec3 p = player.getEyePosition().add(look.scale(i));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 3, 0.5, 0.2, 0.5, 0);
            }
            for (LivingEntity e : near(player, 10)) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(player.getEyePosition());
                if (to.normalize().dot(look) > 0.85 && player.hasLineOfSight(e))
                    e.hurt(player.damageSources().playerAttack(player), 12);
            }
            player.getCooldowns().addCooldown(this, 60);
        } else if (skill == 1) {
            player.setDeltaMovement(look.x * 2.2, 0.35, look.z * 2.2);
            player.hurtMarked = true;
            for (LivingEntity e : near(player, 4))
                e.hurt(player.damageSources().playerAttack(player), 8);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 40, 0.5, 0.5, 0.5, 0.05);
            player.getCooldowns().addCooldown(this, 80);
        } else {
            for (LivingEntity e : near(player, 8)) {
                e.hurt(player.damageSources().playerAttack(player), 18);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
            }
            level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 400, 4, 1, 4, 0.1);
            player.getCooldowns().addCooldown(this, 400);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.7f, 0.6f);
    }

    // ไม่โดนตัวเองและสัตว์เลี้ยง/ผู้เล่นทีมเดียวกัน
    private static List<LivingEntity> near(Player player, double r) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                e -> e != player && e.isAlive() && !player.isAlliedTo(e));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§7คลิกขวา: ใช้สกิล"));
        tip.add(Component.literal("§7Shift + คลิกขวา: เปลี่ยนสกิล"));
        tip.add(Component.literal("§7พิมพ์ /eclipse เพื่อเลือกความสามารถ"));
    }
}
