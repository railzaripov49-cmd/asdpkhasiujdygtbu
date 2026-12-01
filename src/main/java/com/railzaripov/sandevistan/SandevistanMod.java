package com.railzaripov.sandevistan;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SandevistanMod implements ModInitializer {
    public static final int ACTIVE_TICKS = 120; // 6 seconds
    public static final double FREEZE_RADIUS = 16.0;
    public static final double MAX_ENERGY = 100.0;
    private static final double ENERGY_DRAIN_PER_TICK = MAX_ENERGY / ACTIVE_TICKS;
    private static final double ENERGY_REGEN_PER_TICK = MAX_ENERGY / 400.0; // 20 seconds to refill
    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();
    private static final Map<UUID, Double> ENERGY = new HashMap<>();

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("sandevistan")
                .executes(context -> activate(context.getSource().getPlayer()))));

        ServerTickEvents.END_SERVER_TICK.register(SandevistanMod::tickServer);
    }

    private static int activate(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        double energy = ENERGY.getOrDefault(id, MAX_ENERGY);
        if (ACTIVE.getOrDefault(id, 0) > 0) {
            ACTIVE.remove(id);
            player.sendMessage(Text.literal("§b⚡ SANDEVISTAN §7ДЕАКТИВИРОВАН"), true);
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.7f, 1.2f);
            return Command.SINGLE_SUCCESS;
        }
        if (energy < 15.0) {
            player.sendMessage(Text.literal("§bSANDEVISTAN §7недостаточно заряда батареи"), true);
            return 0;
        }

        int duration = (int) Math.min(ACTIVE_TICKS, Math.floor(energy / ENERGY_DRAIN_PER_TICK));
        ACTIVE.put(id, duration);
        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.65f);
        player.sendMessage(Text.literal("§b⚡ SANDEVISTAN §fАКТИВИРОВАН"), true);
        return Command.SINGLE_SUCCESS;
    }

    private static void tickServer(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID id = player.getUuid();
            double energy = ENERGY.getOrDefault(id, MAX_ENERGY);
            int remaining = ACTIVE.getOrDefault(id, 0);
            if (remaining > 0) {
                energy = Math.max(0.0, energy - ENERGY_DRAIN_PER_TICK);
                remaining--;
                if (remaining == 0 || energy <= 0.0) {
                    ACTIVE.remove(id);
                    player.sendMessage(Text.literal("§bSANDEVISTAN §7батарея разряжена"), true);
                } else {
                    ACTIVE.put(id, remaining);
                }
            } else {
                energy = Math.min(MAX_ENERGY, energy + ENERGY_REGEN_PER_TICK);
            }
            ENERGY.put(id, energy);
        }
    }

    public static boolean isActiveNear(net.minecraft.entity.Entity entity) {
        if (entity.getWorld().isClient()) return false;
        Vec3d entityPos = entity.getPos();
        for (ServerPlayerEntity player : ((ServerWorld) entity.getWorld()).getPlayers()) {
            if (ACTIVE.getOrDefault(player.getUuid(), 0) > 0
                    && player.squaredDistanceTo(entityPos) <= FREEZE_RADIUS * FREEZE_RADIUS) {
                return true;
            }
        }
        return false;
    }

    public static boolean shouldFreeze(MobEntity mob) {
        if (mob.getWorld().isClient()) return false;
        Vec3d mobPos = mob.getPos();
        for (ServerPlayerEntity player : ((ServerWorld) mob.getWorld()).getPlayers()) {
            if (ACTIVE.getOrDefault(player.getUuid(), 0) > 0
                    && player.squaredDistanceTo(mobPos) <= FREEZE_RADIUS * FREEZE_RADIUS) {
                return true;
            }
        }
        return false;
    }
}
