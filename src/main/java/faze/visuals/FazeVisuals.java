package faze.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.text.Text;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class FazeVisuals implements ClientModInitializer {
    static final String[] NAMES = {"HUD", "Jump Circle", "Hit Effect", "Kill Effect", "Target ESP", "Halo", "Atmosphere", "Sunset Sky", "Armor HUD", "Target HUD", "Trails", "Hit Sound", "Keystrokes", "Zoom (C)", "Crosshair"};
    static final boolean[] ON = {true, true, true, true, true, true, false, false, true, true, false, false, true, true, false};
    private LivingEntity target;
    private int targetTicks;
    private int age;
    private boolean wasOnGround = true;
    private Integer savedFov;
    private final java.util.ArrayDeque<Long> clicks = new java.util.ArrayDeque<>();
    private boolean wasClicking;

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "FazeVisuals zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "FazeVisuals"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean zooming = ON[13] && zoom.isPressed() && client.currentScreen == null;
            if (zooming && savedFov == null) {
                savedFov = client.options.getFov().getValue();
                client.options.getFov().setValue(30);
            } else if (!zooming && savedFov != null) {
                client.options.getFov().setValue(savedFov);
                savedFov = null;
            }
        });
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "FazeVisuals menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "FazeVisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) client.setScreen(new Menu());
            if (client.player == null || client.world == null) return;
            age++;
            var p = client.player;
            // Target ESP и Kill Effect
            if (target != null) {
                if (!target.isAlive()) {
                    if (ON[3] && target.isDead()) {
                        for (int i = 0; i < 60; i++) {
                            spawn(client, ParticleTypes.TOTEM_OF_UNDYING, target.getX(), target.getBodyY(0.5), target.getZ(),
                                    client.world.random.nextGaussian() * 0.25, client.world.random.nextDouble() * 0.6, client.world.random.nextGaussian() * 0.25);
                        }
                    }
                    target = null;
                } else if (--targetTicks <= 0 || target.getWorld() != client.world) {
                    target = null;
                } else if (ON[4] && p.canSee(target)) {
                    double a = age * 0.3;
                    double r = target.getWidth();
                    spawn(client, ParticleTypes.END_ROD, target.getX() + Math.cos(a) * r,
                            target.getY() + target.getHeight() * (0.5 + 0.4 * Math.sin(age * 0.1)),
                            target.getZ() + Math.sin(a) * r, 0, 0, 0);
                }
            }
            // косметика: нимб (виден от третьего лица)
            if (ON[5] && !client.options.getPerspective().isFirstPerson()) {
                double a = age * 0.4;
                spawn(client, ParticleTypes.WAX_ON, p.getX() + Math.cos(a) * 0.4, p.getY() + p.getHeight() + 0.3,
                        p.getZ() + Math.sin(a) * 0.4, 0, 0, 0);
            }
            if (ON[6]) {
                var r = client.world.random;
                spawn(client, ParticleTypes.CHERRY_LEAVES, p.getX() + r.nextGaussian() * 6,
                        p.getY() + 3 + r.nextDouble() * 3, p.getZ() + r.nextGaussian() * 6, 0, 0, 0);
            }
            if (ON[7]) client.world.getLevelProperties().setTimeOfDay(12500L);
            if (ON[10] && p.getVelocity().horizontalLengthSquared() > 0.01) {
                spawn(client, ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
            }
            boolean onGround = client.player.isOnGround();
            // круг при прыжке
            if (ON[1] && wasOnGround && !onGround && client.player.getVelocity().y > 0) {
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    client.world.addParticle(ParticleTypes.END_ROD,
                            client.player.getX(), client.player.getY() + 0.05, client.player.getZ(),
                            Math.cos(a) * 0.15, 0, Math.sin(a) * 0.15);
                }
            }
            wasOnGround = onGround;
        });

        // эффект при ударе
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                target = living;
                targetTicks = 100;
            }
            if (ON[11] && world.isClient) {
                player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.4f, 1.6f);
            }
            if (ON[2] && world.isClient) {
                for (int i = 0; i < 15; i++) {
                    world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                            entity.getX(), entity.getBodyY(0.5), entity.getZ(),
                            (world.random.nextDouble() - 0.5) * 0.3,
                            (world.random.nextDouble() - 0.5) * 0.3,
                            (world.random.nextDouble() - 0.5) * 0.3);
                }
            }
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            int cx = ctx.getScaledWindowWidth() / 2;
            int cy = ctx.getScaledWindowHeight() / 2;
            if (ON[8]) {
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < slots.length; i++) {
                    ItemStack stack = mc.player.getEquippedStack(slots[i]);
                    int x = 6, y = cy - 36 + i * 18;
                    ctx.drawItem(stack, x, y);
                    ctx.drawStackOverlay(mc.textRenderer, stack, x, y);
                }
            }
            if (ON[9] && target != null) {
                int x = cx + 20, y = cy + 20;
                float hp = Math.min(1f, target.getHealth() / target.getMaxHealth());
                ctx.fill(x, y, x + 120, y + 30, 0xB0101018);
                ctx.drawTextWithShadow(mc.textRenderer, target.getName(), x + 6, y + 5, 0xFFFFFFFF);
                ctx.fill(x + 6, y + 19, x + 114, y + 24, 0xFF303040);
                ctx.fill(x + 6, y + 19, x + 6 + (int) (108 * hp), y + 24, 0xFF9B5CFF);
            }
            boolean clicking = mc.options.attackKey.isPressed();
            long now = System.currentTimeMillis();
            if (clicking && !wasClicking) clicks.add(now);
            wasClicking = clicking;
            while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
            if (ON[12]) {
                int bottom = ctx.getScaledWindowHeight() - 80;
                key(ctx, mc, "W", 28, bottom, 20, mc.options.forwardKey.isPressed());
                key(ctx, mc, "A", 6, bottom + 22, 20, mc.options.leftKey.isPressed());
                key(ctx, mc, "S", 28, bottom + 22, 20, mc.options.backKey.isPressed());
                key(ctx, mc, "D", 50, bottom + 22, 20, mc.options.rightKey.isPressed());
                key(ctx, mc, clicks.size() + " CPS", 6, bottom + 44, 64, clicking);
            }
            if (ON[14]) {
                ctx.fill(cx - 6, cy, cx - 2, cy + 1, 0xFF9B5CFF);
                ctx.fill(cx + 3, cy, cx + 7, cy + 1, 0xFF9B5CFF);
                ctx.fill(cx, cy - 6, cx + 1, cy - 2, 0xFF9B5CFF);
                ctx.fill(cx, cy + 3, cx + 1, cy + 7, 0xFF9B5CFF);
            }
            if (!ON[0]) return;
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            int ping = entry == null ? 0 : entry.getLatency();
            panel(ctx, mc, "FazeVisuals  •  " + mc.getCurrentFps() + " fps  •  " + ping + " ms", 6, 6);
            panel(ctx, mc, mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ(), 6, 24);
            int y = 6;
            for (var effect : mc.player.getStatusEffects()) {
                int sec = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60);
                String line = effect.getEffectType().value().getName().getString()
                        + " " + (effect.getAmplifier() + 1) + "  " + time;
                int x = ctx.getScaledWindowWidth() - mc.textRenderer.getWidth(line) - 18;
                panel(ctx, mc, line, x, y + 52);
                y += 18;
            }
        });
    }

    private static void key(DrawContext ctx, MinecraftClient mc, String text, int x, int y, int w, boolean down) {
        ctx.fill(x, y, x + w, y + 20, down ? 0xD09B5CFF : 0xB0101018);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, text, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    private static java.nio.file.Path config() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("fazevisuals.txt");
    }

    private static void load() {
        try {
            String data = java.nio.file.Files.readString(config()).trim();
            for (int i = 0; i < Math.min(data.length(), ON.length); i++) ON[i] = data.charAt(i) == '1';
        } catch (java.io.IOException ignored) {
            // первый запуск: файла ещё нет
        }
    }

    private static void save() {
        StringBuilder data = new StringBuilder();
        for (boolean b : ON) data.append(b ? '1' : '0');
        try {
            java.nio.file.Files.writeString(config(), data);
        } catch (java.io.IOException e) {
            System.err.println("FazeVisuals: настройки не сохранены: " + e.getMessage());
        }
    }

    private static void panel(DrawContext ctx, MinecraftClient mc, String text, int x, int y) {
        ctx.fill(x, y, x + mc.textRenderer.getWidth(text) + 12, y + 15, 0xB0101018);
        ctx.fill(x, y + 14, x + mc.textRenderer.getWidth(text) + 12, y + 15, 0xFF9B5CFF);
        ctx.drawTextWithShadow(mc.textRenderer, text, x + 6, y + 3, 0xFFFFFFFF);
    }

    private static void spawn(MinecraftClient c, ParticleEffect type, double x, double y, double z,
                              double vx, double vy, double vz) {
        c.world.addParticle(type, x, y, z, vx, vy, vz);
    }

    static class Menu extends Screen {
        Menu() {
            super(Text.literal("FazeVisuals"));
        }

        @Override
        protected void init() {
            for (int i = 0; i < NAMES.length; i++) {
                final int n = i;
                addDrawableChild(ButtonWidget.builder(label(n), b -> {
                    ON[n] = !ON[n];
                    save();
                    b.setMessage(label(n));
                }).dimensions(width / 2 - 160 + (i % 3) * 108, 50 + (i / 3) * 24, 104, 20).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Customizer"),
                    b -> client.setScreen(new Customizer()))
                    .dimensions(width / 2 - 75, 50 + ((NAMES.length + 2) / 3) * 24, 150, 20).build());
        }

        private static Text label(int n) {
            return Text.literal(NAMES[n] + (ON[n] ? ": ON" : ": OFF"));
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            super.render(ctx, mouseX, mouseY, delta);
            ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 25, 0xFFC9A8FF);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
