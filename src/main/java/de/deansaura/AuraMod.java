package de.deansaura;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class AuraMod implements ClientModInitializer {
    public static final String[] WEATHER = {"Wie auf dem Server", "Klar", "Regen", "Gewitter"};
    public static final int[] ACCENTS = {0xFFB79CFF, 0xFFFF7D8F, 0xFFFF9ED2, 0xFFFFC46B, 0xFF6FC3FF, 0xFF5FE0B8, 0xFF9BE36B, 0xFFFFE27A};
    public static int weather;
    public static int accent;
    private static final Set<String> ENABLED = new LinkedHashSet<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aura-premium.txt");

    private static KeyBinding openKey;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown;

    public static boolean on(String name) { return ENABLED.contains(name); }

    public static void toggle(String name) {
        if (!ENABLED.remove(name)) ENABLED.add(name);
        else if (name.equals("Auto-Sprint")) MinecraftClient.getInstance().options.sprintKey.setPressed(false);
        save();
    }

    public static void save() {
        List<String> lines = new ArrayList<>(ENABLED);
        lines.add("weather=" + weather);
        lines.add("accent=" + accent);
        try { Files.write(FILE, lines); } catch (IOException ignored) { }
    }

    private static void load() {
        try {
            if (!Files.exists(FILE)) return;
            for (String line : Files.readAllLines(FILE)) {
                if (line.startsWith("weather=")) weather = Math.floorMod(Integer.parseInt(line.substring(8)), WEATHER.length);
                else if (line.startsWith("accent=")) accent = Math.floorMod(Integer.parseInt(line.substring(7)), ACCENTS.length);
                else ENABLED.add(line);
            }
        } catch (IOException | NumberFormatException ignored) { }
    }

    public static KeyBinding openKey() { return openKey; }

    @Override
    public void onInitializeClient() {
        load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.deansaura.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyBinding.Category.create(Identifier.of("deansaura", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new AuraScreen());
            }
            if (client.player != null && on("Auto-Sprint")) client.options.sprintKey.setPressed(true);
            // Wetter nur auf deinem Bildschirm
            if (client.world != null && weather > 0) {
                client.world.setRainGradient(weather >= 2 ? 1f : 0f);
                client.world.setThunderGradient(weather == 3 ? 1f : 0f);
            }
        });

        HudElementRegistry.addLast(Identifier.of("deansaura", "hud"), (context, tick) -> hud(context));
    }

    private void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        long now = System.currentTimeMillis();
        boolean down = mc.currentScreen == null
            && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown) clicks.add(now);
        wasDown = down;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

        int y = 6;
        if (on("CPS")) y = line(c, "CPS: " + clicks.size(), y, ACCENTS[accent]);

        if (on("Tasten")) {
            key(c, "W", 26, y + 4, mc.options.forwardKey.isPressed());
            key(c, "A", 6, y + 24, mc.options.leftKey.isPressed());
            key(c, "S", 26, y + 24, mc.options.backKey.isPressed());
            key(c, "D", 46, y + 24, mc.options.rightKey.isPressed());
        }
    }

    private int line(DrawContext c, String text, int y, int color) {
        var font = MinecraftClient.getInstance().textRenderer;
        c.fill(4, y - 2, 10 + font.getWidth(text), y + 10, 0x90000000);
        c.drawTextWithShadow(font, text, 7, y, color);
        return y + 13;
    }

    private void key(DrawContext c, String text, int x, int y, boolean pressed) {
        c.fill(x, y, x + 18, y + 18, pressed ? ACCENTS[accent] : 0x90000000);
        c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, text, x + 9, y + 5, 0xFFFFFFFF);
    }
}
