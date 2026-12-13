package pl.obsydianbot;

import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Config {
    public static final List<MacroAction> macro = new ArrayList<>();
    public static int maxLoops = 0;
    public static int mineTimeoutTicks = 200;
    public static int screenTimeoutTicks = 100;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("obsydianbot_macro.txt");
    }

    public static void load() {
        macro.clear();
        Path f = file();
        if (!Files.exists(f)) return;
        try (BufferedReader r = Files.newBufferedReader(f)) {
            String line;
            boolean first = true;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                if (first) {
                    first = false;
                    String[] s = line.split(";");
                    maxLoops = Integer.parseInt(s[0]);
                    mineTimeoutTicks = Integer.parseInt(s[1]);
                    screenTimeoutTicks = Integer.parseInt(s[2]);
                    continue;
                }
                macro.add(MacroAction.fromLine(line));
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try (BufferedWriter w = Files.newBufferedWriter(file())) {
            w.write(maxLoops + ";" + mineTimeoutTicks + ";" + screenTimeoutTicks);
            w.newLine();
            for (MacroAction a : macro) {
                w.write(a.toLine());
                w.newLine();
            }
        } catch (Exception ignored) {
        }
    }
}
