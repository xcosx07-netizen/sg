package com.srtking11.jujutsu;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 0 = original, 1 = yuji, 2 = gojo, 3 = sukuna */
public final class Powers {
    private static final double RADIUS = 16;
    private static final int DURATION = 200, COOLDOWN = 1200;

    private static final class Data {
        boolean sukuna;
        int fingers, skin, sentLook, domainTicks, cooldown;
        boolean domainSukuna;
        Vec3 center;
        ServerLevel level;
    }

    private static final Map<UUID, Data> DATA = new HashMap<>();

    private static Data data(ServerPlayer p) { return DATA.computeIfAbsent(p.getUUID(), k -> new Data()); }

    private static boolean gojo(ServerPlayer p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(Jujutsu.GOJO_CLOTHES);
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("msg.jujutsu." + key, args), true);
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Powers::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            for (ServerPlayer other : PlayerLookup.all(server)) {
                sender.sendPacket(new Net.Look(other.getUUID(), data(other).sentLook));
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DATA.clear());
    }

    static void eatFinger(ServerPlayer p) {
        Data d = data(p);
        d.fingers = Math.min(20, d.fingers + 1);
        d.sukuna = true;
        say(p, "sukuna", d.fingers);
    }

    static void action(ServerPlayer p, int action) {
        if (!p.isAlive() || p.isSpectator()) return;
        Data d = data(p);
        if (action == Net.REVERT && d.sukuna) {
            d.sukuna = false;
            say(p, "revert");
        } else if (action == Net.SKIN) {
            d.skin = (d.skin + 1) % 3;
            say(p, "skin" + d.skin);
        } else if (action == Net.DOMAIN) {
            if (!d.sukuna && !gojo(p)) { say(p, "nopower"); return; }
            if (d.cooldown > 0) { say(p, "cooldown", d.cooldown / 20); return; }
            d.domainSukuna = d.sukuna;
            d.domainTicks = DURATION;
            d.cooldown = COOLDOWN;
            d.center = p.position();
            d.level = p.level();
            say(p, d.domainSukuna ? "shrine" : "void");
        }
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, 40, amplifier, false, false, true));
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Data d = data(p);
            if (!p.isAlive()) { d.sukuna = false; d.domainTicks = 0; }
            if (d.cooldown > 0) d.cooldown--;

            if (p.tickCount % 20 == 0 && p.isAlive()) {
                if (d.sukuna) {
                    effect(p, MobEffects.STRENGTH, Math.min(3, d.fingers / 5));
                    effect(p, MobEffects.SPEED, 1);
                } else if (gojo(p)) {
                    effect(p, MobEffects.RESISTANCE, 2);
                    effect(p, MobEffects.SPEED, 1);
                }
            }

            if (d.domainTicks > 0) {
                d.domainTicks--;
                if (p.level() != d.level) d.domainTicks = 0;
                else domain(p, d);
            }

            int look = d.sukuna ? 3 : gojo(p) ? 2 : d.skin;
            if (look != d.sentLook) {
                d.sentLook = look;
                for (ServerPlayer other : PlayerLookup.all(server)) {
                    ServerPlayNetworking.send(other, new Net.Look(p.getUUID(), look));
                }
            }
        }
    }

    private static void domain(ServerPlayer owner, Data d) {
        if (d.domainTicks % 10 != 0) return;
        Vec3 c = d.center;
        ParticleOptions shell = d.domainSukuna ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.END_ROD;
        for (int i = 0; i < 200; i++) {
            double a = d.level.random.nextDouble() * Math.PI * 2;
            double up = d.level.random.nextDouble();
            double flat = Math.sqrt(1 - up * up);
            d.level.sendParticles(shell, c.x + Math.cos(a) * flat * RADIUS, c.y + up * RADIUS,
                    c.z + Math.sin(a) * flat * RADIUS, 1, 0, 0, 0, 0);
        }
        for (LivingEntity e : d.level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(RADIUS),
                e -> e != owner && e.isAlive() && e.position().distanceTo(c) <= RADIUS)) {
            if (e instanceof Player other && (other.isCreative() || other.isSpectator())) continue;
            if (e.isAlliedTo(owner)) continue;
            if (d.domainSukuna) {
                e.hurtServer(d.level, d.level.damageSources().magic(), 2 + d.fingers * 0.2f);
                d.level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + 1, e.getZ(), 3, 0.4, 0.5, 0.4, 0);
            } else {
                effect(e, MobEffects.SLOWNESS, 9);
                effect(e, MobEffects.MINING_FATIGUE, 4);
                effect(e, MobEffects.WEAKNESS, 4);
                effect(e, MobEffects.DARKNESS, 0);
                d.level.sendParticles(ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + 1.8, e.getZ(), 15, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }
}
