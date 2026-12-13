package pl.obsydianbot;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

public class MenuScreen extends Screen {
    private static final int W = 300, H = 260;
    private static final String[] TABS = {"Nagrywanie", "Odtwarzanie", "Ustawienia"};
    private static final int GRAY = 0xFF8E8E93, WHITE = 0xFFFFFFFF, CARD = 0xFF2C2C2E;

    private int tab = 0, scroll = 0;

    public MenuScreen() {
        super(Component.literal("ObsydianBot"));
        Macro.stopAll();
    }

    private int px() {
        return (width - W) / 2;
    }

    private int py() {
        return (height - H) / 2;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private void ctext(GuiGraphics g, String s, int cx, int y, int color) {
        g.drawString(font, s, cx - font.width(s) / 2, y, color, false);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, int color) {
        Ui.round(g, x, y, w, h, 8, color);
        ctext(g, label, x + w / 2, y + h / 2 - 4, WHITE);
    }

    private void stepper(GuiGraphics g, int x, int y, String value) {
        Ui.round(g, x, y, 18, 18, 9, 0xFF48484A);
        ctext(g, "-", x + 9, y + 5, WHITE);
        Ui.round(g, x + 24, y, 60, 18, 8, CARD);
        ctext(g, value, x + 54, y + 5, WHITE);
        Ui.round(g, x + 90, y, 18, 18, 9, 0xFF48484A);
        ctext(g, "+", x + 99, y + 5, WHITE);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        int x = px(), y = py();

        Ui.round(g, x, y, W, H, 16, 0xF01C1C1E);
        ctext(g, "ObsydianBot", x + W / 2, y + 12, WHITE);
        Ui.round(g, x + W - 32, y + 10, 22, 22, 11, 0xFF3A3A3C);
        ctext(g, "×", x + W - 21, y + 17, WHITE);

        int tw = (W - 28) / 3;
        Ui.round(g, x + 14, y + 36, W - 28, 20, 10, CARD);
        for (int i = 0; i < 3; i++) {
            if (tab == i) Ui.round(g, x + 14 + i * tw + 2, y + 38, tw - 4, 16, 8, 0xFF0A84FF);
            ctext(g, TABS[i], x + 14 + i * tw + tw / 2, y + 42, WHITE);
        }

        if (tab == 0) renderRecord(g, x, y);
        else if (tab == 1) renderPlay(g, x, y);
        else renderSettings(g, x, y);
    }

    private void renderRecord(GuiGraphics g, int x, int y) {
        boolean rec = Macro.recording;
        button(g, x + 14, y + 64, W - 28, 24, rec ? "ZATRZYMAJ NAGRYWANIE" : "ROZPOCZNIJ NAGRYWANIE", rec ? 0xFFFF453A : 0xFF34C759);

        text(g, "Zapisane kroki: " + Config.macro.size(), x + 14, y + 96, GRAY);
        Ui.round(g, x + 14, y + 110, W - 28, 100, 10, CARD);
        List<MacroAction> list = Config.macro;
        int max = Math.max(0, list.size() - 6);
        scroll = Mth.clamp(scroll, 0, max);
        for (int i = 0; i < 6 && scroll + i < list.size(); i++) {
            text(g, (scroll + i + 1) + ". " + list.get(scroll + i).label(), x + 20, y + 116 + i * 15, WHITE);
        }
        if (list.isEmpty()) ctext(g, "Brak nagranych krokow.", x + W / 2, y + 150, GRAY);

        button(g, x + 14, y + 220, (W - 36) / 2, 20, "Wyczyść", 0xFFFF453A);
        button(g, x + 20 + (W - 36) / 2, y + 220, (W - 36) / 2, 20, "Zapisz", 0xFF0A84FF);
    }

    private void renderPlay(GuiGraphics g, int x, int y) {
        boolean play = Macro.playing;
        button(g, x + 14, y + 64, W - 28, 24, play ? "ZATRZYMAJ BOTA" : "URUCHOM BOTA", play ? 0xFFFF453A : 0xFF34C759);

        if (play) {
            text(g, "Krok: " + (Macro.currentStep + 1) + " / " + Config.macro.size(), x + 14, y + 100, WHITE);
            text(g, "Powtórzenie: " + (Macro.loopsDone + 1) + (Config.maxLoops > 0 ? " / " + Config.maxLoops : ""), x + 14, y + 114, GRAY);
        } else {
            text(g, "Zapisane kroki: " + Config.macro.size(), x + 14, y + 100, GRAY);
            if (Config.macro.isEmpty()) text(g, "Najpierw nagraj makro.", x + 14, y + 114, 0xFFFF9F0A);
        }

        text(g, "Maks. powtórzeń (0 = bez limitu)", x + 14, y + 150, WHITE);
        stepper(g, x + 14, y + 164, "" + Config.maxLoops);
    }

    private void renderSettings(GuiGraphics g, int x, int y) {
        text(g, "Limit czasu na kopanie (ticki)", x + 14, y + 64, WHITE);
        stepper(g, x + 14, y + 78, "" + Config.mineTimeoutTicks);
        text(g, "Limit czasu na GUI (ticki)", x + 14, y + 110, WHITE);
        stepper(g, x + 14, y + 124, "" + Config.screenTimeoutTicks);
        text(g, "1 tick = 1/20 sekundy.", x + 14, y + 160, GRAY);
        text(g, "Otwarcie tego menu zawsze zatrzymuje bota.", x + 14, y + 174, GRAY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = px(), y = py();

        if (in(mx, my, x + W - 32, y + 10, 22, 22)) {
            onClose();
            return true;
        }
        int tw = (W - 28) / 3;
        if (in(mx, my, x + 14, y + 36, W - 28, 20)) {
            tab = Mth.clamp((int) ((mx - x - 14) / tw), 0, 2);
            return true;
        }

        if (tab == 0) {
            if (in(mx, my, x + 14, y + 64, W - 28, 24)) {
                if (Macro.recording) Macro.stopRecording();
                else Macro.startRecording();
                return true;
            }
            if (in(mx, my, x + 14, y + 220, (W - 36) / 2, 20)) {
                Config.macro.clear();
                Config.save();
                return true;
            }
            if (in(mx, my, x + 20 + (W - 36) / 2, y + 220, (W - 36) / 2, 20)) {
                Config.save();
                return true;
            }
        } else if (tab == 1) {
            if (in(mx, my, x + 14, y + 64, W - 28, 24)) {
                if (Macro.playing) Macro.stopAll();
                else {
                    onClose();
                    Macro.startPlaying();
                }
                return true;
            }
            if (in(mx, my, x + 14, y + 164, 18, 18)) {
                Config.maxLoops = Math.max(0, Config.maxLoops - 1);
                Config.save();
                return true;
            }
            if (in(mx, my, x + 104, y + 164, 18, 18)) {
                Config.maxLoops = Math.min(999, Config.maxLoops + 1);
                Config.save();
                return true;
            }
        } else {
            if (in(mx, my, x + 14, y + 78, 18, 18)) {
                Config.mineTimeoutTicks = Math.max(20, Config.mineTimeoutTicks - 20);
                Config.save();
                return true;
            }
            if (in(mx, my, x + 104, y + 78, 18, 18)) {
                Config.mineTimeoutTicks = Math.min(1200, Config.mineTimeoutTicks + 20);
                Config.save();
                return true;
            }
            if (in(mx, my, x + 14, y + 124, 18, 18)) {
                Config.screenTimeoutTicks = Math.max(20, Config.screenTimeoutTicks - 20);
                Config.save();
                return true;
            }
            if (in(mx, my, x + 104, y + 124, 18, 18)) {
                Config.screenTimeoutTicks = Math.min(600, Config.screenTimeoutTicks + 20);
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == 0) {
            scroll -= (int) Math.signum(sy);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
