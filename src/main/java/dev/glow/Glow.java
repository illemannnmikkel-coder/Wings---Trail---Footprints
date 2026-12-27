package dev.glow;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class Glow implements ClientModInitializer {
    public static Config config;

    static final String[] HALO = {"Off", "Ring", "Double ring", "Crown"};
    static final String[] AURA = {"Off", "Soft", "Normal", "Bright"};
    static final String[] WINGS = {"Off", "Angel", "Butterfly", "Demon", "Fairy", "Crystal"};
    // Wing outlines as lines of (out, up) pairs
    private static final double[][][] SHAPES = {
            { // Butterfly: big upper lobe, small lower lobe
                    {0, 0, 0.35, 0.65, 0.85, 0.85, 1.15, 0.65, 1.05, 0.25, 0.6, 0, 0, 0},
                    {0, -0.05, 0.6, -0.15, 0.8, -0.5, 0.6, -0.8, 0.3, -0.7, 0, -0.05},
                    {0, 0, 0.8, 0.6}, {0, -0.05, 0.55, -0.55}},
            { // Demon: bony arm with a scalloped membrane
                    {0, 0, 0.45, 0.6, 0.75, 0.75, 1.35, 0.45},
                    {1.35, 0.45, 1.05, 0.15, 1.1, -0.35, 0.75, -0.15, 0.6, -0.6, 0.35, -0.25, 0, -0.4},
                    {0.75, 0.75, 1.1, -0.35}, {0.75, 0.75, 0.6, -0.6}},
            { // Fairy: two pairs of narrow wings
                    {0, 0, 0.3, 0.45, 0.8, 0.9, 1.05, 0.9, 0.9, 0.55, 0.45, 0.15, 0, 0},
                    {0, -0.05, 0.5, -0.1, 0.8, -0.35, 0.7, -0.5, 0.35, -0.4, 0, -0.05}},
            { // Crystal: separate sharp shards
                    {0.15, 0.2, 0.55, 0.8, 0.4, 0.3, 0.15, 0.2},
                    {0.25, 0.05, 1.3, 0.4, 0.55, -0.05, 0.25, 0.05},
                    {0.2, -0.15, 0.95, -0.4, 0.4, -0.3, 0.2, -0.15},
                    {0.1, -0.3, 0.4, -0.85, 0.2, -0.45, 0.1, -0.3}}};
    static final int[] ORBS = {0, 6, 12, 20};
    static final String[] AMOUNT = {"Off", "Low", "Medium", "High"};

    private record Bind(KeyMapping key, Supplier<String> action) {}
    private final List<Bind> binds = new ArrayList<>();
    private KeyMapping.Category category;
    private KeyMapping menuKey;
    private final RandomSource random = RandomSource.create();
    static long ticks;
    private final List<Fx> lights = new ArrayList<>();
    private ClientLevel lastLevel;
    private String built = "";
    private Vec3 lastPos;
    private double stepDistance;
    private boolean leftFoot;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("glow", "main"));
        String[] m = Config.MODES;

        bind("halo_colour", GLFW.GLFW_KEY_H, () -> "Halo colour: " + m[config.haloColour = (config.haloColour + 1) % m.length]);
        bind("halo_style", GLFW.GLFW_KEY_J, () -> "Halo: " + HALO[config.haloStyle = (config.haloStyle + 1) % 4]);
        bind("aura_colour", GLFW.GLFW_KEY_U, () -> "Aura colour: " + m[config.auraColour = (config.auraColour + 1) % m.length]);
        bind("aura_style", GLFW.GLFW_KEY_I, () -> "Aura: " + AURA[config.auraStyle = (config.auraStyle + 1) % 4]);
        bind("sky_colour", GLFW.GLFW_KEY_K, () -> {
            config.skyColour = config.skyColour + 1 >= m.length ? -1 : config.skyColour + 1;
            return "Sky: " + (config.skyColour < 0 ? "Normal" : m[config.skyColour]);
        });
        bind("orb_colour", GLFW.GLFW_KEY_O, () -> "Star colour: " + m[config.orbColour = (config.orbColour + 1) % m.length]);
        bind("orb_count", GLFW.GLFW_KEY_Y, () -> "Stars: " + ORBS[config.orbCount = (config.orbCount + 1) % 4]);
        bind("particle_colour", GLFW.GLFW_KEY_N, () -> "Particle colour: " + m[config.particleColour = (config.particleColour + 1) % m.length]);
        bind("particle_amount", GLFW.GLFW_KEY_M, () -> "Particles: " + AMOUNT[config.particleAmount = (config.particleAmount + 1) % 4]);
        bind("accent", GLFW.GLFW_KEY_B, () -> {
            config.accent = (config.accent + 1) % 7;
            return "Accent: " + (config.accent == 6 ? "Custom" : m[config.accent + 2]);
        });

        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.glow.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        bind("wing_colour", GLFW.GLFW_KEY_R, () -> "Wing colour: " + m[config.wingColour = (config.wingColour + 1) % m.length]);
        bind("wing_style", GLFW.GLFW_KEY_V, () -> "Wings: " + WINGS[config.wingStyle = (config.wingStyle + 1) % WINGS.length]);
        bind("trail_colour", GLFW.GLFW_KEY_LEFT, () -> "Trail colour: " + m[config.trailColour = (config.trailColour + 1) % m.length]);
        bind("trail_toggle", GLFW.GLFW_KEY_RIGHT, () -> "Sparkle trail: " + ((config.trail = !config.trail) ? "On" : "Off"));
        bind("step_colour", GLFW.GLFW_KEY_DOWN, () -> "Footprint colour: " + m[config.stepColour = (config.stepColour + 1) % m.length]);
        bind("step_toggle", GLFW.GLFW_KEY_UP, () -> "Footprints: " + ((config.steps = !config.steps) ? "On" : "Off"));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void bind(String name, int key, Supplier<String> action) {
        KeyMapping mapping = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.glow." + name, InputConstants.Type.KEYSYM, key, category));
        binds.add(new Bind(mapping, action));
    }

    private void tick(Minecraft client) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null) return;

        while (menuKey.consumeClick()) {
            client.gui.setScreen(new GlowScreen());
        }
        for (Bind b : binds) {
            while (b.key().consumeClick()) {
                player.sendOverlayMessage(Component.literal(b.action().get()));
                config.save();
            }
        }
        if (client.isPaused()) return;
        ticks++;

        boolean hidden = player.isSpectator() || player.isInvisible();
        // Rebuild the lights after a setting, world or resource change
        String wanted = hidden ? "" : config.haloStyle + "," + config.auraStyle + "," + config.orbCount + "," + config.wingStyle;
        boolean stale = lights.stream().anyMatch(f -> !f.isAlive() || f.lastTick < ticks - 3);
        if (level != lastLevel || !wanted.equals(built) || stale) {
            lights.forEach(Fx::remove);
            lights.clear();
            lastLevel = level;
            built = wanted;
            if (!hidden) {
                halo(level, player);
                aura(level, player);
                stars(level, player);
                wings(level, player);
            }
        }
        if (!hidden) ambient(level, player.position());

        Vec3 now = player.position();
        Vec3 move = lastPos == null ? Vec3.ZERO : now.subtract(lastPos);
        lastPos = now;
        double walked = Math.hypot(move.x, move.z);
        if (!hidden && move.length() < 3) { // ignore teleports
            if (config.trail && move.length() > 0.04) trail(level, now, move);
            if (config.steps && player.onGround() && walked > 0.01) {
                stepDistance += walked;
                if (stepDistance > 0.7) {
                    stepDistance = 0;
                    footprint(level, now, move.x / walked, move.z / walked);
                }
            }
        }
    }

    private void light(ClientLevel level, LocalPlayer player, String texture, Fx.Path path) {
        lights.add(Fx.spawn(level, texture, player.position(), Integer.MAX_VALUE, path));
    }

    // Smooth ring that floats gently up and down above the head
    private void halo(ClientLevel level, LocalPlayer player) {
        if (config.haloStyle == 0) return;
        ring(level, player, 0.34, 0.34, 96, 0.032f, 0.7f, 1f);
        ring(level, player, 0.34, 0.34, 48, 0.1f, 0.1f, 0.13f); // soft outer glow
        if (config.haloStyle == 2) ring(level, player, 0.23, 0.48, 70, 0.025f, 0.7f, 1f);
        if (config.haloStyle == 3) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                light(level, player, "star", fx -> {
                    fx.look(haloColour(), 0.4f, 0.09f, 1f);
                    return haloPoint(player, a, 0.34, 0.46);
                });
            }
        }
    }

    private void ring(ClientLevel level, LocalPlayer player, double radius, double lift, int points,
                      float size, float whiten, float opacity) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            light(level, player, "dot", fx -> {
                fx.look(haloColour(), whiten, size, opacity);
                return haloPoint(player, a, radius, lift);
            });
        }
    }

    private int haloColour() {
        return config.rgb(config.haloColour, 0xFFB3D1, config.haloHex);
    }

    private Vec3 haloPoint(LocalPlayer player, double a, double radius, double lift) {
        double bob = Math.sin(ticks * 0.08) * 0.06;
        return player.position().add(Math.cos(a) * radius, player.getBbHeight() + lift + bob, Math.sin(a) * radius);
    }

    // Ribbons of light that spiral up and down around the body
    private void aura(ClientLevel level, LocalPlayer player) {
        for (int ribbon = 0; ribbon < config.auraStyle; ribbon++) {
            double phase = ribbon * Math.PI * 2 / config.auraStyle;
            for (int i = 0; i < 48; i++) {
                int n = i;
                float tail = 1f - n / 48f;
                light(level, player, "dot", fx -> {
                    double t = ticks - n * 0.4;
                    double a = t * 0.14 + phase;
                    boolean inView = Minecraft.getInstance().options.getCameraType().isFirstPerson();
                    fx.look(config.rgb(config.auraColour, 0xFF9EC4, config.auraHex), 0.35f * tail,
                            0.025f + 0.065f * tail, inView ? 0f : 0.7f * tail);
                    return player.position().add(Math.cos(a) * 0.75,
                            0.95 + Math.sin(t * 0.045 + phase) * 0.8, Math.sin(a) * 0.75);
                });
            }
        }
    }

    // Small twinkling stars that circle at different heights and speeds
    private void stars(ClientLevel level, LocalPlayer player) {
        int count = ORBS[config.orbCount];
        for (int i = 0; i < count; i++) {
            double phase = i * 2.4; // golden angle keeps them spread out
            double radius = 0.8 + (i % 4) * 0.25;
            double height = 0.2 + (i * 0.618 % 1) * 2.0;
            double speed = 0.015 + (i % 3) * 0.008;
            light(level, player, "star", fx -> {
                float twinkle = (float) (0.5 + 0.5 * Math.sin(ticks * 0.2 + phase * 3));
                fx.look(config.rgb(config.orbColour, 0xFFD6E6, config.orbHex), 0.3f,
                        0.06f + 0.07f * twinkle, 0.5f + 0.5f * twinkle);
                double a = phase + ticks * speed;
                return player.position().add(Math.cos(a) * radius,
                        height + Math.sin(ticks * 0.05 + phase) * 0.15, Math.sin(a) * radius);
            });
        }
    }

    // Feathered wings of light that flap slowly behind the shoulders
    private void wings(ClientLevel level, LocalPlayer player) {
        if (config.wingStyle == 0) return;
        if (config.wingStyle > 1) {
            outlineWings(level, player, SHAPES[config.wingStyle - 2]);
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i <= 30; i++) {
                double p = i / 30.0;
                wingPoint(level, player, side, 1.25 * p, 1.2 * p - 0.75 * p * p, 0.065f, 0.8f);
            }
            for (int feather = 0; feather < 7; feather++) {
                double p = 0.2 + feather * 0.8 / 6;
                for (int i = 1; i <= 10; i++) {
                    double k = i / 10.0;
                    wingPoint(level, player, side, 1.25 * p + k * (0.1 + 0.2 * p),
                            1.2 * p - 0.75 * p * p - k * (0.35 + 0.45 * p),
                            (float) (0.06 - 0.035 * k), (float) (0.65 - 0.4 * k));
                }
            }
        }
    }

    private void outlineWings(ClientLevel level, LocalPlayer player, double[][] lines) {
        for (int side = -1; side <= 1; side += 2) {
            for (double[] line : lines) {
                for (int i = 0; i + 3 < line.length; i += 2) {
                    double du = line[i + 2] - line[i], dv = line[i + 3] - line[i + 1];
                    int points = (int) Math.ceil(Math.hypot(du, dv) / 0.045);
                    for (int j = 0; j < points; j++) {
                        double k = j / (double) points;
                        wingPoint(level, player, side, line[i] + du * k, line[i + 1] + dv * k, 0.05f, 0.75f);
                    }
                }
            }
        }
    }

    private void wingPoint(ClientLevel level, LocalPlayer player, int side, double out, double up,
                           float size, float opacity) {
        light(level, player, "dot", fx -> {
            boolean inView = Minecraft.getInstance().options.getCameraType().isFirstPerson();
            fx.look(config.rgb(config.wingColour, 0xFFC4DD, config.wingHex), 0.3f, size, inView ? 0f : opacity);
            double yaw = Math.toRadians(player.yBodyRot);
            // butterfly and fairy wings beat faster than the others
            double speed = config.wingStyle == 2 ? 0.2 : config.wingStyle == 4 ? 0.45 : 0.12;
            double sweep = 0.45 + Math.sin(ticks * speed) * 0.35;
            double across = side * (0.08 + out * Math.cos(sweep));
            double back = 0.22 + out * Math.sin(sweep);
            double height = (player.isCrouching() ? 1.05 : 1.3) + up;
            return player.position().add(-Math.cos(yaw) * across + Math.sin(yaw) * back, height,
                    -Math.sin(yaw) * across - Math.cos(yaw) * back);
        });
    }

    // Sparkles left behind while you move
    private void trail(ClientLevel level, Vec3 feet, Vec3 move) {
        for (int i = 0; i < 2; i++) {
            Vec3 start = feet.subtract(move.scale(random.nextDouble())).add((random.nextDouble() - 0.5) * 0.5,
                    0.15 + random.nextDouble() * 1.1, (random.nextDouble() - 0.5) * 0.5);
            float size = 0.05f + random.nextFloat() * 0.07f;
            Fx.spawn(level, random.nextBoolean() ? "star" : "dot", start, 30, fx -> {
                fx.look(config.rgb(config.trailColour, 0xFFD6E6, config.trailHex), 0.3f, size,
                        1f - fx.age() / 30f);
                return start.add(0, -0.008 * fx.age(), 0);
            });
        }
    }

    // A glowing print on the ground that fades after a few seconds
    private void footprint(ClientLevel level, Vec3 feet, double dx, double dz) {
        leftFoot = !leftFoot;
        double side = leftFoot ? 0.14 : -0.14;
        for (int i = 0; i < 5; i++) {
            double along = (i - 2) * 0.055;
            Vec3 spot = feet.add(dx * along + dz * side, 0.07, dz * along - dx * side);
            Fx.spawn(level, "dot", spot, 100, fx -> {
                fx.look(config.rgb(config.stepColour, 0xFF9EC4, config.stepHex), 0.2f, 0.065f,
                        0.8f * (1f - fx.age() / 100f));
                return spot;
            });
        }
    }

    // Soft motes drifting through the world around you
    private void ambient(ClientLevel level, Vec3 feet) {
        for (int i = 0; i < config.particleAmount; i++) {
            Vec3 start = feet.add((random.nextDouble() - 0.5) * 20, random.nextDouble() * 6,
                    (random.nextDouble() - 0.5) * 20);
            Vec3 drift = new Vec3(random.nextDouble() - 0.5, random.nextDouble() * 0.6, random.nextDouble() - 0.5)
                    .scale(0.02);
            float size = 0.03f + random.nextFloat() * 0.05f;
            Fx.spawn(level, random.nextInt(5) == 0 ? "star" : "dot", start, 100, fx -> {
                fx.look(config.rgb(config.particleColour, 0xFFC2DA, config.particleHex), 0.3f, size, fx.fade());
                return start.add(drift.scale(fx.age()));
            });
        }
    }
}
