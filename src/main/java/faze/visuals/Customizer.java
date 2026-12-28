package faze.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class Customizer extends Screen {
    private static final String[] TABS = {"Меч", "Булава", "Тотем", "Яблоко"};
    private static final String[][] FILES = {{"diamond_sword", "netherite_sword"}, {"mace"},
            {"totem_of_undying"}, {"golden_apple"}};
    private static final String[] COLOR_NAMES = {"Оранжевый", "Фиолетовый", "Красный", "Голубой", "Зелёный", "Розовый"};
    private static final int[] COLORS = {0xFF5722, 0x9B5CFF, 0xE53935, 0x29D3E0, 0x66BB33, 0xFF7EB6};
    private int tab;
    private String status = "";

    public Customizer() {
        super(Text.literal("FazeVisuals Customizer"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < TABS.length; i++) {
            final int n = i;
            addDrawableChild(ButtonWidget.builder(Text.literal(TABS[i]), b -> tab = n)
                    .dimensions(10, 40 + i * 24, 70, 20).build());
        }
        for (int i = 0; i < COLORS.length; i++) {
            final int color = COLORS[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(COLOR_NAMES[i]), b -> apply(color))
                    .dimensions(90, 40 + i * 24, 90, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Свой PNG"), b -> apply(-1))
                .dimensions(90, 40 + COLORS.length * 24, 90, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить"), b -> reset())
                .dimensions(10, 40 + COLORS.length * 24, 70, 20).build());
    }

    private Path root() {
        return client.getResourcePackDir().resolve("FazeCustom");
    }

    private Path texture(String name) {
        return root().resolve("assets/minecraft/textures/item/" + name + ".png");
    }

    private void apply(int color) {
        try {
            Path own = client.runDirectory.toPath().resolve("fazevisuals/" + FILES[tab][0] + ".png");
            if (color < 0 && !Files.exists(own)) {
                status = "Положи файл: fazevisuals/" + own.getFileName();
                return;
            }
            Files.createDirectories(texture(FILES[tab][0]).getParent());
            Files.writeString(root().resolve("pack.mcmeta"),
                    "{\"pack\":{\"pack_format\":46,\"description\":\"FazeVisuals\"}}");
            for (String name : FILES[tab]) {
                if (color < 0) {
                    Files.copy(own, texture(name), StandardCopyOption.REPLACE_EXISTING);
                } else {
                    try (NativeImage img = draw(color)) {
                        img.writeTo(texture(name));
                    }
                }
            }
            reload(true);
            status = "Готово";
        } catch (IOException e) {
            status = "Ошибка: " + e.getMessage();
        }
    }

    private void reset() {
        try {
            for (String name : FILES[tab]) Files.deleteIfExists(texture(name));
            reload(Files.exists(root().resolve("pack.mcmeta")));
            status = "Сброшено";
        } catch (IOException e) {
            status = "Ошибка: " + e.getMessage();
        }
    }

    private void reload(boolean enable) {
        var packs = client.getResourcePackManager();
        packs.scanPacks();
        if (enable) packs.enable("file/FazeCustom");
        client.options.refreshResourcePacks(packs);
        client.reloadResources();
    }

    // простые 16x16 текстуры, нарисованные кодом
    private NativeImage draw(int rgb) {
        NativeImage img = new NativeImage(16, 16, true);
        int main = 0xFF000000 | rgb;
        int dark = 0xFF000000 | ((rgb >> 1) & 0x7F7F7F);
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                int dx = x - 8, dy = y - 8;
                int c = 0;
                if (tab == 0) { // меч
                    if (x >= 5 && x + y == 15) c = main;
                    else if (x >= 4 && (x + y == 14 || x + y == 16) && x < 15) c = dark;
                    else if (x - y == -7 && x >= 2 && x <= 6) c = 0xFFF0C846;
                    else if (x + y == 15 && x >= 1) c = 0xFF5A3C28;
                } else if (tab == 1) { // булава
                    if (x >= 8 && x <= 13 && y >= 2 && y <= 7) c = (x + y) % 2 == 0 ? main : dark;
                    else if (x + y == 15 && x >= 2 && x < 8) c = 0xFF5A3C28;
                } else if (tab == 2) { // тотем
                    if ((Math.abs(dx) <= 2 && y >= 2 && y <= 13) || (y >= 8 && y <= 9 && Math.abs(dx) <= 5)) c = main;
                    if (y == 4 && Math.abs(dx) == 1) c = dark;
                } else { // яблоко
                    if (dx * dx + (dy - 1) * (dy - 1) <= 25) c = dx + dy > 2 ? dark : main;
                    if (x == 8 && y >= 2 && y <= 4) c = 0xFF5A3C28;
                }
                img.setColorArgb(x, y, c);
            }
        }
        return img;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, title, 10, 12, 0xFFFF8A50);
        ctx.drawTextWithShadow(textRenderer, TABS[tab] + "  " + status, 10, 25, 0xFFFFFFFF);
        var item = tab == 0 ? Items.NETHERITE_SWORD : tab == 1 ? Items.MACE
                : tab == 2 ? Items.TOTEM_OF_UNDYING : Items.GOLDEN_APPLE;
        ctx.drawItem(new ItemStack(item), width - 40, 14);
        if (client.player != null) {
            InventoryScreen.drawEntity(ctx, 190, 40, width - 10, height - 10, 60, 0.0625f,
                    mouseX, mouseY, client.player);
        }
    }
}
