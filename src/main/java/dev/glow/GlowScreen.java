package dev.glow;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GlowScreen extends Screen {
    private static final String[] ITEMS = {"Halo", "Aura", "Sky", "Stars", "Particles", "Accent", "Wings", "Trail", "Steps"};
    private static final int[] OWN = {0xFFB3D1, 0xFF9EC4, 0x3B2A8C, 0xFFD6E6, 0xFFC2DA, 0, 0xFFC4DD, 0xFFD6E6, 0xFF9EC4};
    private static final int ACCENT = 5;
    private static int selected = 0;

    private EditBox hexBox;

    public GlowScreen() {
        super(Component.literal("Glow settings"));
    }

    @Override
    protected void init() {
        Config c = Glow.config;
        int left = width / 2 - 150;
        int top = Math.max(8, height / 2 - 100);

        for (int i = 0; i < ITEMS.length; i++) {
            int item = i;
            String label = i == selected ? "[" + ITEMS[i] + "]" : ITEMS[i];
            button(label, left + (i % 5) * 60, top + (i / 5) * 22, 60, () -> selected = item);
        }

        top += 22; // room for the second row of tabs
        String mode = selected == ACCENT
                ? (c.accent == 6 ? "Custom" : Config.MODES[c.accent + 2])
                : (mode() < 0 ? "Normal Minecraft" : Config.MODES[mode()]);
        button("Colour: " + mode, left, top + 26, 148, () -> {
            if (selected == ACCENT) c.accent = (c.accent + 1) % 7;
            else {
                int next = mode() + 1;
                setMode(next >= Config.MODES.length ? (selected == 2 ? -1 : 0) : next);
            }
        });

        String style = switch (selected) {
            case 0 -> "Shape: " + Glow.HALO[c.haloStyle];
            case 1 -> "Strength: " + Glow.AURA[c.auraStyle];
            case 3 -> "Count: " + Glow.ORBS[c.orbCount];
            case 4 -> "Amount: " + Glow.AMOUNT[c.particleAmount];
            case 6 -> "Style: " + Glow.WINGS[c.wingStyle];
            case 7 -> "Trail: " + (c.trail ? "On" : "Off");
            case 8 -> "Footprints: " + (c.steps ? "On" : "Off");
            default -> null;
        };
        if (style != null) {
            int row = top;
            button(style, left + 152, row + 26, 148, () -> {
                if (selected == 6) c.wingStyle = (c.wingStyle + 1) % Glow.WINGS.length;
                if (selected == 7) c.trail = !c.trail;
                if (selected == 8) c.steps = !c.steps;
                if (selected == 0) c.haloStyle = (c.haloStyle + 1) % 4;
                if (selected == 1) c.auraStyle = (c.auraStyle + 1) % 4;
                if (selected == 3) c.orbCount = (c.orbCount + 1) % 4;
                if (selected == 4) c.particleAmount = (c.particleAmount + 1) % 4;
            });
        }

        addRenderableWidget(new Channel(left, top + 52, "Red", 16));
        addRenderableWidget(new Channel(left, top + 74, "Green", 8));
        addRenderableWidget(new Channel(left, top + 96, "Blue", 0));

        hexBox = new EditBox(font, left, top + 122, 148, 20, Component.literal("Hex colour"));
        hexBox.setMaxLength(7);
        hexBox.setValue(hex(current()));
        addRenderableWidget(hexBox);
        button("Use this hex", left + 152, top + 122, 148, () -> {
            String text = hexBox.getValue().trim().replace("#", "");
            if (text.matches("[0-9a-fA-F]{6}")) setCustom(Integer.parseInt(text, 16));
        });

        button("Done", left + 75, top + 150, 150, this::onClose);
    }

    // Runs the action, then redraws the labels (unless the menu was closed)
    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            if (!label.equals("Done")) rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    private int mode() {
        Config c = Glow.config;
        return switch (selected) {
            case 0 -> c.haloColour;
            case 1 -> c.auraColour;
            case 2 -> c.skyColour;
            case 3 -> c.orbColour;
            case 6 -> c.wingColour;
            case 7 -> c.trailColour;
            case 8 -> c.stepColour;
            default -> c.particleColour;
        };
    }

    private void setMode(int mode) {
        Config c = Glow.config;
        switch (selected) {
            case 0 -> c.haloColour = mode;
            case 1 -> c.auraColour = mode;
            case 2 -> c.skyColour = mode;
            case 3 -> c.orbColour = mode;
            case 6 -> c.wingColour = mode;
            case 7 -> c.trailColour = mode;
            case 8 -> c.stepColour = mode;
            default -> c.particleColour = mode;
        }
    }

    private int current() {
        Config c = Glow.config;
        if (selected == ACCENT) return c.accentRgb();
        String custom = switch (selected) {
            case 0 -> c.haloHex;
            case 1 -> c.auraHex;
            case 2 -> c.skyHex;
            case 3 -> c.orbHex;
            case 6 -> c.wingHex;
            case 7 -> c.trailHex;
            case 8 -> c.stepHex;
            default -> c.particleHex;
        };
        return c.rgb(mode(), OWN[selected], custom);
    }

    private void setCustom(int rgb) {
        Config c = Glow.config;
        String value = hex(rgb);
        switch (selected) {
            case 0 -> c.haloHex = value;
            case 1 -> c.auraHex = value;
            case 2 -> c.skyHex = value;
            case 3 -> c.orbHex = value;
            case 6 -> c.wingHex = value;
            case 7 -> c.trailHex = value;
            case 8 -> c.stepHex = value;
            case 4 -> c.particleHex = value;
            default -> c.accentHex = value;
        }
        if (selected == ACCENT) c.accent = 6;
        else setMode(8);
    }

    private static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private class Channel extends AbstractSliderButton {
        private final String name;
        private final int shift;

        Channel(int x, int y, String name, int shift) {
            super(x, y, 300, 20, Component.empty(), ((current() >> shift) & 255) / 255.0);
            this.name = name;
            this.shift = shift;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(name + ": " + (int) Math.round(value * 255)));
        }

        @Override
        protected void applyValue() {
            int rgb = (current() & ~(255 << shift)) | ((int) Math.round(value * 255) << shift);
            setCustom(rgb);
            hexBox.setValue(hex(rgb));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        Glow.config.save();
    }
}
