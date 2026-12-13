package pl.obsydianbot;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;

import java.lang.reflect.Field;

public final class Macro {
    public static boolean recording = false;
    public static boolean playing = false;
    public static int currentStep = 0;
    public static int loopsDone = 0;

    private static Field leftPosField, topPosField;
    private static int walkTicks = 0;
    private static float walkYaw = 0f;
    private static BlockPos pendingMinePos = null;

    private static int stepTimer = 0;
    private static BlockPos liveMinePos = null;

    private Macro() {
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Macro::tick);

        AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) -> {
            if (recording) {
                flushWalk();
                pendingMinePos = pos;
            }
            return InteractionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            if (recording) {
                flushWalk();
                Config.macro.add(MacroAction.interact(player.getYRot(), player.getXRot()));
            }
            return InteractionResult.PASS;
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (recording) {
                flushWalk();
                Config.macro.add(MacroAction.chat("MSG:" + message));
            }
            return true;
        });

        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (recording) {
                flushWalk();
                Config.macro.add(MacroAction.chat("CMD:/" + command));
            }
            return true;
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!recording) return;
            if (!(screen instanceof AbstractContainerScreen<?> acs)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((scr, mx, my, button) -> {
                handleContainerClick(acs, mx, my);
                return true;
            });
        });
    }

    private static void handleContainerClick(AbstractContainerScreen<?> acs, double mx, double my) {
        Integer leftPos = readIntField(acs, "leftPos");
        Integer topPos = readIntField(acs, "topPos");
        if (leftPos == null || topPos == null) return;

        boolean hasObsidian = false;
        for (Slot s : acs.getMenu().slots) {
            if (!s.getItem().isEmpty() && s.getItem().is(Items.OBSIDIAN)) {
                hasObsidian = true;
                break;
            }
        }

        if (hasObsidian) {
            if (Screen.hasShiftDown()) {
                flushWalk();
                if (Config.macro.isEmpty() || Config.macro.get(Config.macro.size() - 1).type != MacroAction.Type.DEPOSIT) {
                    Config.macro.add(MacroAction.deposit());
                }
            }
            return;
        }

        for (Slot s : acs.getMenu().slots) {
            int sx = leftPos + s.x, sy = topPos + s.y;
            if (mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16) {
                flushWalk();
                Config.macro.add(MacroAction.clickSlot(acs.getMenu().slots.indexOf(s)));
                return;
            }
        }
    }

    private static Integer readIntField(Object obj, String name) {
        try {
            Field f;
            if (name.equals("leftPos")) {
                if (leftPosField == null) {
                    leftPosField = findField(obj.getClass(), "leftPos");
                }
                f = leftPosField;
            } else {
                if (topPosField == null) {
                    topPosField = findField(obj.getClass(), "topPos");
                }
                f = topPosField;
            }
            if (f == null) return null;
            f.setAccessible(true);
            return f.getInt(obj);
        } catch (Exception e) {
            return null;
        }
    }

    private static Field findField(Class<?> cls, String name) {
        Class<?> c = cls;
        while (c != null) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    private static float angleDiff(float a, float b) {
        float d = ((a - b + 540f) % 360f) - 180f;
        return Math.abs(d);
    }

    private static void flushWalk() {
        if (walkTicks > 0) {
            Config.macro.add(MacroAction.walk(walkTicks, walkYaw));
            walkTicks = 0;
        }
    }

    public static void startRecording() {
        stopAll();
        Config.macro.clear();
        recording = true;
        walkTicks = 0;
        pendingMinePos = null;
    }

    public static void stopRecording() {
        if (recording) {
            flushWalk();
            recording = false;
            Config.save();
        }
    }

    public static void startPlaying() {
        if (Config.macro.isEmpty()) return;
        stopAll();
        playing = true;
        currentStep = 0;
        loopsDone = 0;
        stepTimer = 0;
        liveMinePos = null;
    }

    public static void stopAll() {
        recording = false;
        playing = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null) {
            mc.options.keyUp.setDown(false);
            mc.options.keyAttack.setDown(false);
        }
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) return;

        if (recording) {
            if (mc.options.keyUp.isDown()) {
                float currentYaw = mc.player.getYRot();
                if (walkTicks == 0) {
                    walkYaw = currentYaw;
                    walkTicks = 1;
                } else if (angleDiff(currentYaw, walkYaw) > 8f) {
                    flushWalk();
                    walkYaw = currentYaw;
                    walkTicks = 1;
                } else {
                    walkTicks++;
                }
            } else {
                flushWalk();
            }

            if (pendingMinePos != null) {
                if (mc.level.getBlockState(pendingMinePos).isAir()) {
                    Config.macro.add(MacroAction.mine(mc.player.getYRot(), mc.player.getXRot()));
                    pendingMinePos = null;
                }
            }
        }

        if (playing) playTick(mc);
    }

    private static void playTick(Minecraft mc) {
        if (currentStep >= Config.macro.size()) {
            loopsDone++;
            if (Config.maxLoops > 0 && loopsDone >= Config.maxLoops) {
                stopAll();
                return;
            }
            currentStep = 0;
            stepTimer = 0;
            return;
        }

        MacroAction a = Config.macro.get(currentStep);
        switch (a.type) {
            case WALK -> {
                mc.player.setYRot(a.yaw);
                mc.player.yRotO = a.yaw;
                if (stepTimer == 0) mc.options.keyUp.setDown(true);
                stepTimer++;
                if (stepTimer >= a.ticks) {
                    mc.options.keyUp.setDown(false);
                    advance();
                }
            }
            case MINE -> {
                mc.player.setYRot(a.yaw);
                mc.player.setXRot(a.pitch);
                mc.player.yRotO = a.yaw;
                mc.player.xRotO = a.pitch;
                if (stepTimer == 0) {
                    mc.options.keyAttack.setDown(true);
                    liveMinePos = null;
                } else if (liveMinePos == null && mc.hitResult instanceof BlockHitResult bhr) {
                    liveMinePos = bhr.getBlockPos();
                }
                stepTimer++;
                boolean done = liveMinePos != null && mc.level.getBlockState(liveMinePos).isAir();
                if (done || stepTimer > Config.mineTimeoutTicks) {
                    mc.options.keyAttack.setDown(false);
                    advance();
                }
            }
            case CHAT -> {
                if (a.text.startsWith("MSG:")) mc.player.connection.sendChat(a.text.substring(4));
                else if (a.text.startsWith("CMD:")) mc.player.connection.sendCommand(a.text.substring(5));
                advance();
            }
            case INTERACT -> {
                mc.player.setYRot(a.yaw);
                mc.player.setXRot(a.pitch);
                mc.player.yRotO = a.yaw;
                mc.player.xRotO = a.pitch;
                stepTimer++;
                if (stepTimer >= 2) {
                    if (mc.hitResult instanceof BlockHitResult bhr) {
                        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, bhr);
                    }
                    advance();
                }
            }
            case CLICK_SLOT -> {
                stepTimer++;
                if (mc.screen instanceof AbstractContainerScreen<?> acs) {
                    mc.gameMode.handleInventoryMouseClick(acs.getMenu().containerId, a.slot, 0, ClickType.PICKUP, mc.player);
                    advance();
                } else if (stepTimer > Config.screenTimeoutTicks) {
                    advance();
                }
            }
            case DEPOSIT -> {
                stepTimer++;
                if (mc.screen instanceof AbstractContainerScreen<?> acs) {
                    boolean moved = false;
                    for (Slot s : acs.getMenu().slots) {
                        if (!s.getItem().isEmpty() && s.getItem().is(Items.OBSIDIAN)) {
                            mc.gameMode.handleInventoryMouseClick(acs.getMenu().containerId, acs.getMenu().slots.indexOf(s), 0, ClickType.QUICK_MOVE, mc.player);
                            moved = true;
                        }
                    }
                    if (moved || stepTimer > Config.screenTimeoutTicks) {
                        mc.player.closeContainer();
                        advance();
                    }
                } else if (stepTimer > Config.screenTimeoutTicks) {
                    advance();
                }
            }
            case WAIT -> {
                stepTimer++;
                if (stepTimer >= a.ticks) advance();
            }
        }
    }

    private static void advance() {
        currentStep++;
        stepTimer = 0;
        liveMinePos = null;
    }
}
