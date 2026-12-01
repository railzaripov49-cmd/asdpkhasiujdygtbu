package com.railzaripov.sandevistan.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public class SandevistanClient implements ClientModInitializer {
    private static KeyBinding activateKey;
    private static double energy = 100.0;
    private static int activeTicks = 0;
    private static int visualTicks = 0;
    private static final int MAX_ACTIVE_TICKS = 120;
    private static final double DRAIN_PER_TICK = 100.0 / MAX_ACTIVE_TICKS;
    private static final double REGEN_PER_TICK = 100.0 / 400.0;
    private static final Deque<Vec3d> trail = new ArrayDeque<>();
    private static Vec3d lastTrailPosition = Vec3d.ZERO;
    private static final DustParticleEffect CYAN_DUST =
        new DustParticleEffect(new Vector3f(0.02f, 0.82f, 1.0f), 1.35f);
    private static final DustParticleEffect BLUE_DUST =
        new DustParticleEffect(new Vector3f(0.12f, 0.28f, 1.0f), 1.0f);

    @Override
    public void onInitializeClient() {
        activateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.sandevistan.activate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V,
            "category.sandevistan"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                activeTicks = 0;
                energy = 100.0;
                trail.clear();
                return;
            }

            while (activateKey.wasPressed()) {
                if (activeTicks > 0) {
                    activeTicks = 0;
                    trail.clear();
                    client.player.networkHandler.sendChatCommand("sandevistan");
                } else if (energy >= 15.0) {
                    activeTicks = (int) Math.min(MAX_ACTIVE_TICKS, Math.floor(energy / DRAIN_PER_TICK));
                    client.player.networkHandler.sendChatCommand("sandevistan");
                } else {
                    client.player.sendMessage(Text.literal("§bСандевистан: недостаточно заряда"), true);
                }
            }

            if (activeTicks > 0) {
                activeTicks--;
                energy = Math.max(0.0, energy - DRAIN_PER_TICK);
                if (energy <= 0.0) {
                    activeTicks = 0;
                    trail.clear();
                } else {
                    renderSpeedEffects(client);
                }
            } else {
                energy = Math.min(100.0, energy + REGEN_PER_TICK);
                if (!trail.isEmpty()) trail.clear();
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
            renderHud(MinecraftClient.getInstance(), drawContext));
    }

    private static void renderSpeedEffects(MinecraftClient client) {
        ClientWorld world = client.world;
        Vec3d pos = client.player.getPos().add(0.0, 0.85, 0.0);
        Vec3d velocity = client.player.getVelocity();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);

        // Save recent player positions: old positions become a persistent-looking cyan after-trail.
        if (pos.squaredDistanceTo(lastTrailPosition) > 0.0025 || trail.isEmpty()) {
            trail.addFirst(pos);
            lastTrailPosition = pos;
        }
        while (trail.size() > 15) trail.removeLast();

        int index = 0;
        for (Vec3d point : trail) {
            double spread = 0.035 + index * 0.012;
            world.addParticle(CYAN_DUST,
                point.x + (Math.random() - 0.5) * spread,
                point.y + (Math.random() - 0.5) * spread,
                point.z + (Math.random() - 0.5) * spread,
                0.0, 0.012, 0.0);
            if (index % 3 == 0) {
                world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    point.x, point.y + 0.15, point.z,
                    (Math.random() - 0.5) * 0.08, 0.025,
                    (Math.random() - 0.5) * 0.08);
            }
            index++;
        }

        // Bright aura around the player.
        double angle = visualTicks * 0.42;
        for (int i = 0; i < 4; i++) {
            double a = angle + i * (Math.PI / 2.0);
            double radius = 0.48 + Math.sin(angle + i) * 0.08;
            double x = pos.x + Math.cos(a) * radius;
            double z = pos.z + Math.sin(a) * radius;
            world.addParticle(ParticleTypes.END_ROD, x, pos.y - 0.45, z,
                -Math.cos(a) * 0.025, 0.035, -Math.sin(a) * 0.025);
        }

        // Motion streaks and electrical sparks intensify while moving.
        if (visualTicks % 2 == 0) {
            Vec3d back = horizontalSpeed > 0.03
                ? new Vec3d(-velocity.x, 0.0, -velocity.z).normalize()
                : new Vec3d(0.0, 0.0, 0.0);
            for (int i = 0; i < 3; i++) {
                double offset = 0.45 + i * 0.38;
                world.addParticle(BLUE_DUST,
                    pos.x + back.x * offset + (Math.random() - 0.5) * 0.35,
                    pos.y - 0.35 + Math.random() * 1.15,
                    pos.z + back.z * offset + (Math.random() - 0.5) * 0.35,
                    back.x * 0.08, 0.015, back.z * 0.08);
            }
            world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                pos.x + (Math.random() - 0.5) * 0.8,
                pos.y + Math.random() * 1.5 - 0.5,
                pos.z + (Math.random() - 0.5) * 0.8,
                (Math.random() - 0.5) * 0.12, 0.04,
                (Math.random() - 0.5) * 0.12);
        }
        visualTicks++;
    }

    private static void renderHud(MinecraftClient client, DrawContext context) {
        if (client.player == null || client.options.hudHidden) return;
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        int x = width - 146;
        int y = height - 42;
        int fill = (int) Math.round(energy * 1.24);

        if (activeTicks > 0) {
            int pulse = (int) (Math.sin(visualTicks * 0.35) * 7.0 + 19.0);
            context.fill(0, 0, width, height, (pulse << 24) | 0x0000BFFF);
            for (int line = 0; line < height; line += 4) {
                context.fill(0, line, width, line + 1, 0x1700DFFF);
            }
            // Subtle cyan edge flashes.
            context.fill(0, 0, width, 2, 0xAA20E9FF);
            context.fill(0, height - 2, width, height, 0xAA20E9FF);
        }

        context.fill(x - 8, y - 8, width - 8, height - 8, 0xB9001018);
        context.drawTextWithShadow(client.textRenderer, "SANDEVISTAN", x, y - 3, 0xFF55E9FF);
        context.fill(x, y + 12, x + 124, y + 20, 0xFF263640);
        if (fill > 0) context.fill(x, y + 12, x + fill, y + 20,
            energy > 20 ? 0xFF35DDF5 : 0xFFFFB347);
        String status = activeTicks > 0 ? "ACTIVE" : "CHARGING";
        context.drawTextWithShadow(client.textRenderer,
            String.format(java.util.Locale.ROOT, "%s  %d%%", status, Math.round(energy)),
            x, y + 23, 0xFFE6F9FF);
    }
}
