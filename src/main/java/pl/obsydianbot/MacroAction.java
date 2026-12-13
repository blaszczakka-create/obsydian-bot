package pl.obsydianbot;

public final class MacroAction {
    public enum Type { WALK, MINE, CHAT, INTERACT, CLICK_SLOT, DEPOSIT, WAIT }

    public final Type type;
    public int ticks;
    public float yaw, pitch;
    public String text;
    public int slot;

    private MacroAction(Type type) {
        this.type = type;
    }

    public static MacroAction walk(int ticks, float yaw) {
        MacroAction a = new MacroAction(Type.WALK);
        a.ticks = ticks;
        a.yaw = yaw;
        return a;
    }

    public static MacroAction mine(float yaw, float pitch) {
        MacroAction a = new MacroAction(Type.MINE);
        a.yaw = yaw;
        a.pitch = pitch;
        return a;
    }

    public static MacroAction chat(String text) {
        MacroAction a = new MacroAction(Type.CHAT);
        a.text = text;
        return a;
    }

    public static MacroAction interact(float yaw, float pitch) {
        MacroAction a = new MacroAction(Type.INTERACT);
        a.yaw = yaw;
        a.pitch = pitch;
        return a;
    }

    public static MacroAction clickSlot(int slot) {
        MacroAction a = new MacroAction(Type.CLICK_SLOT);
        a.slot = slot;
        return a;
    }

    public static MacroAction deposit() {
        return new MacroAction(Type.DEPOSIT);
    }

    public String label() {
        return switch (type) {
            case WALK -> "Idź (" + ticks + " tickow, kier. " + (int) yaw + ")";
            case MINE -> "Kop (yaw " + (int) yaw + ", pitch " + (int) pitch + ")";
            case CHAT -> "Czat: " + text.substring(4);
            case INTERACT -> "Interakcja (yaw " + (int) yaw + ", pitch " + (int) pitch + ")";
            case CLICK_SLOT -> "Klik slot #" + slot;
            case DEPOSIT -> "Wrzuć obsydian";
            case WAIT -> "Czekaj (" + ticks + ")";
        };
    }

    public String toLine() {
        return switch (type) {
            case WALK -> "WALK;" + ticks + ";" + yaw;
            case MINE -> "MINE;" + yaw + ";" + pitch;
            case CHAT -> "CHAT;" + text.replace(";", "\u0001");
            case INTERACT -> "INTERACT;" + yaw + ";" + pitch;
            case CLICK_SLOT -> "CLICK_SLOT;" + slot;
            case DEPOSIT -> "DEPOSIT";
            case WAIT -> "WAIT;" + ticks;
        };
    }

    public static MacroAction fromLine(String line) {
        String[] p = line.split(";", -1);
        return switch (Type.valueOf(p[0])) {
            case WALK -> walk(Integer.parseInt(p[1]), p.length > 2 ? Float.parseFloat(p[2]) : 0f);
            case MINE -> mine(Float.parseFloat(p[1]), Float.parseFloat(p[2]));
            case CHAT -> chat(p[1].replace("\u0001", ";"));
            case INTERACT -> interact(Float.parseFloat(p[1]), Float.parseFloat(p[2]));
            case CLICK_SLOT -> clickSlot(Integer.parseInt(p[1]));
            case DEPOSIT -> deposit();
            case WAIT -> walk(Integer.parseInt(p[1]), 0f);
        };
    }
}
