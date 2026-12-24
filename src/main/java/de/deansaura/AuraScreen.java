package de.deansaura;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Das Aura-Menü mit Seitenleiste. */
public class AuraScreen extends Screen {
    private static final int PANEL = 0xF212161F, SIDE = 0xFF0D1018, CARD = 0xFF1A1F2C,
        LINE = 0xFF283042, MUTED = 0xFF8D96AB, TXT = 0xFFF3F5FA;
    private static final String[] PAGES = {"Start", "PvP", "Cosmetics", "Color Saturation",
        "Tageszeit", "Wetter", "Himmel", "Shader", "Einstellungen", "Info"};
    private static String page = "Start";

    /** Alles Klickbare wird beim Zeichnen gemerkt. */
    private record Button(int x, int y, int w, int h, Runnable action) { }
    private final List<Button> buttons = new ArrayList<>();
    private boolean waitingForKey;
    private boolean colors;

    public AuraScreen() { super(Text.literal("Aura Mod Premium")); }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        buttons.clear();
        int accent = AuraMod.ACCENTS[AuraMod.accent];
        int w = Math.min(420, width - 8), h = Math.min(236, height - 8);
        int x = (width - w) / 2, y = (height - h) / 2;
        int side = 108;

        c.fill(x, y, x + w, y + h, PANEL);
        c.fill(x, y, x + side, y + h, SIDE);
        c.drawTextWithShadow(textRenderer, "AURA", x + 10, y + 8, TXT);
        c.drawTextWithShadow(textRenderer, "PREMIUM", x + 10, y + 18, accent);

        int sy = y + 32;
        for (String name : PAGES) {
            String head = switch (name) {
                case "PvP" -> "KAMPF";
                case "Cosmetics" -> "VISUAL";
                case "Tageszeit" -> "WELT";
                case "Einstellungen" -> "MEHR";
                default -> null;
            };
            if (head != null) {
                c.drawTextWithShadow(textRenderer, head, x + 8, sy + 1, 0xFF5D667C);
                sy += 10;
            }
            boolean on = name.equals(page) && !colors;
            if (on) {
                c.fill(x + 5, sy, x + side - 5, sy + 15, CARD);
                c.fill(x + 5, sy, x + 7, sy + 15, accent);
            }
            c.drawTextWithShadow(textRenderer, name, x + 12, sy + 4, on ? TXT : MUTED);
            button(x + 5, sy, side - 10, 15, () -> { page = name; colors = false; waitingForKey = false; });
            sy += 16;
        }

        int cx = x + side + 10, cw = w - side - 20;
        c.drawTextWithShadow(textRenderer, colors ? "Color" : page, cx, y + 12, TXT);
        chip(c, x + w - 72, y + 6, 40, "Color", accent, mouseX, mouseY, () -> colors = true);
        chip(c, x + w - 26, y + 6, 18, "X", TXT, mouseX, mouseY, () -> {
            waitingForKey = false;
            if (colors) colors = false;
            else if (page.equals("Start")) close();
            else page = "Start";
        });
        c.fill(cx, y + 28, x + w - 8, y + 29, LINE);

        int top = y + 36;
        if (colors) {
            for (int i = 0; i < AuraMod.ACCENTS.length; i++) {
                int index = i;
                int bx = cx + (i % 4) * (cw / 4), by = top + (i / 4) * 40;
                c.fill(bx, by, bx + cw / 4 - 6, by + 32, AuraMod.ACCENTS[i]);
                if (i == AuraMod.accent) c.drawCenteredTextWithShadow(textRenderer, "✔", bx + (cw / 4 - 6) / 2, by + 12, TXT);
                button(bx, by, cw / 4 - 6, 32, () -> { AuraMod.accent = index; AuraMod.save(); });
            }
        } else if (page.equals("PvP")) {
            String[] mods = {"CPS", "Tasten", "Auto-Sprint"};
            for (int i = 0; i < mods.length; i++) {
                String mod = mods[i];
                boolean on = AuraMod.on(mod);
                row(c, cx, top + i * 30, cw, mod, on ? "AN" : "AUS", on, accent, mouseX, mouseY, () -> AuraMod.toggle(mod));
            }
        } else if (page.equals("Wetter")) {
            for (int i = 0; i < AuraMod.WEATHER.length; i++) {
                int index = i;
                boolean on = AuraMod.weather == i;
                row(c, cx, top + i * 30, cw, AuraMod.WEATHER[i], on ? "✔" : "", on, accent, mouseX, mouseY,
                    () -> { AuraMod.weather = index; AuraMod.save(); });
            }
        } else if (page.equals("Einstellungen")) {
            String key = waitingForKey ? "> _ <" : AuraMod.openKey().getBoundKeyLocalizedText().getString();
            row(c, cx, top, cw, "Menü öffnen", key, waitingForKey, accent, mouseX, mouseY, () -> waitingForKey = true);
            c.drawTextWithShadow(textRenderer, waitingForKey ? "Drück eine Taste (Esc = abbrechen)" : "Klicken, dann neue Taste drücken",
                cx, top + 32, MUTED);
            row(c, cx, top + 50, cw, "Auf R-Shift zurücksetzen", "", false, accent, mouseX, mouseY,
                () -> bind(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_RIGHT_SHIFT)));
        } else if (page.equals("Start")) {
            c.drawTextWithShadow(textRenderer, "Willkommen bei Aura Mod Premium!", cx, top + 4, accent);
            c.drawTextWithShadow(textRenderer, "Wähle links eine Seite aus.", cx, top + 20, MUTED);
        } else if (page.equals("Info")) {
            c.drawTextWithShadow(textRenderer, "Aura Mod Premium 1.0", cx, top + 4, TXT);
            c.drawTextWithShadow(textRenderer, "Minecraft Java 1.21.11", cx, top + 20, MUTED);
        } else {
            c.drawTextWithShadow(textRenderer, "Kommt in einem späteren Update.", cx, top + 4, MUTED);
        }
    }

    private void button(int x, int y, int w, int h, Runnable action) {
        buttons.add(new Button(x, y, w, h, action));
    }

    private void chip(DrawContext c, int x, int y, int w, String text, int color, int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 18;
        c.fill(x, y, x + w, y + 18, hover ? LINE : CARD);
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 5, color);
        button(x, y, w, 18, action);
    }

    private void row(DrawContext c, int x, int y, int w, String name, String value, boolean on, int accent,
                     int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 24;
        c.fill(x, y, x + w, y + 24, hover ? LINE : CARD);
        if (on) c.fill(x, y, x + 2, y + 24, accent);
        c.drawTextWithShadow(textRenderer, name, x + 10, y + 8, TXT);
        c.drawTextWithShadow(textRenderer, value, x + w - 8 - textRenderer.getWidth(value), y + 8, on ? accent : MUTED);
        button(x, y, w, 24, action);
    }

    private void bind(InputUtil.Key key) {
        AuraMod.openKey().setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
        waitingForKey = false;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (Button b : buttons) {
                if (click.x() >= b.x() && click.x() < b.x() + b.w() && click.y() >= b.y() && click.y() < b.y() + b.h()) {
                    b.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForKey) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) waitingForKey = false;
            else bind(InputUtil.fromKeyCode(input));
            return true;
        }
        if (AuraMod.openKey().matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
