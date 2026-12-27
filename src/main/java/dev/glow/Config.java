package dev.glow;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    // Colour mode: 0 = own, 1 = accent, 2..7 = presets, 8 = your custom hex
    public static final String[] MODES = {"Own", "Accent", "Red", "Gold", "Green", "Cyan", "Blue", "Pink", "Custom"};
    private static final int[] PRESETS = {0xFF4455, 0xFFC93C, 0x55E68A, 0x45E0FF, 0x5577FF, 0xFF6EC7};

    public int accent = 0; // 0..5 = presets, 6 = custom
    public String accentHex = "#B48CFF";

    public int haloColour, auraColour, orbColour, particleColour;
    public int skyColour = -1; // -1 = normal Minecraft sky
    public int haloStyle = 1, auraStyle = 2, orbCount = 1, particleAmount = 2;

    public int wingColour, trailColour, stepColour;
    public int wingStyle = 1;
    public boolean trail = true, steps = true;
    public String wingHex = "#FFFFFF", trailHex = "#FFFFFF", stepHex = "#FFFFFF";

    public String haloHex = "#FFFFFF", auraHex = "#FFFFFF", skyHex = "#2A1B5E",
            orbHex = "#FFFFFF", particleHex = "#FFFFFF";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("glow.json");

    public int accentRgb() {
        return accent >= 0 && accent < PRESETS.length ? PRESETS[accent] : hex(accentHex);
    }

    public int rgb(int mode, int own, String custom) {
        if (mode == 1) return accentRgb();
        if (mode >= 2 && mode <= 7) return PRESETS[mode - 2];
        if (mode == 8) return hex(custom);
        return own;
    }

    private static int hex(String s) {
        try {
            return Integer.parseInt(s.replace("#", ""), 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return 0xFFFFFF;
        }
    }

    public static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            System.err.println("[Glow] Could not read glow.json: " + e.getMessage());
            return new Config();
        }
        Config fresh = new Config();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[Glow] Could not save glow.json: " + e.getMessage());
        }
    }
}
