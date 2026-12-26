package com.eclipse.mod;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class Abilities {
    private static final String[] IDS = {"pressure", "shadow", "blood"};
    private static final String[] NAMES = {"แรงกดดันทมิฬ", "ร่างเงา", "คราสโลหิต"};

    // เก็บใน PlayerPersisted เพื่อให้ตายแล้วไม่หาย
    private static String get(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getString("eclipseAbility");
    }

    private static void set(Player p, String id) {
        var tag = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        tag.putString("eclipseAbility", id);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, tag);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("eclipse").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            p.sendSystemMessage(Component.literal("§5เลือกความสามารถ (กดที่ชื่อ)"));
            for (int i = 0; i < IDS.length; i++) {
                String cmd = "/eclipse " + IDS[i];
                p.sendSystemMessage(Component.literal("§d[" + NAMES[i] + "]")
                        .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))));
            }
            return 1;
        });
        for (int i = 0; i < IDS.length; i++) {
            String id = IDS[i], name = NAMES[i];
            root.then(Commands.literal(id).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                set(p, id);
                p.sendSystemMessage(Component.literal("§aได้รับความสามารถ: " + name));
                return 1;
            }));
        }
        event.getDispatcher().register(root);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        Player p = event.player;
        if (event.phase != TickEvent.Phase.END || p.level().isClientSide || p.tickCount % 20 != 0) return;
        String a = get(p);
        if (a.equals("pressure")) {
            for (Monster m : p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(8))) {
                give(m, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                give(m, MobEffects.WEAKNESS, 40, 1);
            }
        } else if (a.equals("shadow")) {
            give(p, MobEffects.MOVEMENT_SPEED, 40, 1);
            give(p, MobEffects.NIGHT_VISION, 260, 0);
        }
    }

    private static void give(net.minecraft.world.entity.LivingEntity e, MobEffect effect, int time, int level) {
        e.addEffect(new MobEffectInstance(effect, time, level, true, false));
    }

    @SubscribeEvent
    public static void kill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player p && get(p).equals("blood")) p.heal(6);
    }
}
