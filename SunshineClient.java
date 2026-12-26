package sunshine;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class SunshineClient implements ClientModInitializer {
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sunshine.properties");
    static final int[] COLORS = {0xFFFFFFFF, 0xFFFFC933, 0xFF55FF55, 0xFF55FFFF, 0xFFFF77CC};
    static final Properties CONFIG = new Properties();
    static boolean bright;
    static Screen vanilla;   // a normal menu the player asked for
    // name, background, button, hover, text, accent
    static final String[] THEMES = {"White", "Dark", "Gold", "Pink"};
    static final int[][] LOOK = {
        {0xFFF4F6FA, 0xFFFFFFFF, 0xFFE3E9F5, 0xFF202430, 0xFFFFB300},
        {0xFF15171C, 0xFF252932, 0xFF353B48, 0xFFF2F2F2, 0xFFFFC933},
        {0xFFFFF4D6, 0xFFFFFBEE, 0xFFFFE9A8, 0xFF3A2E00, 0xFFE09A00},
        {0xFFFFEAF4, 0xFFFFFFFF, 0xFFFFD3E8, 0xFF3D1630, 0xFFFF4FA3}};

    static final String[] CAPES = {"Orange", "Red", "Blue", "Green", "Purple", "Black", "White", "Yellow", "Pink"};
    static final String DISCORD = "https://discord.gg/dPq8d4HVyR";

    public static Identifier capeTexture() {
        return Identifier.of("sunshine", "textures/cape" + Math.floorMod(get("capecolor", 0), CAPES.length) + ".png");
    }

    // Menu background: the picture, then Steve from behind wearing your cape
    public static void background(DrawContext c, int w, int h) {
        double scale = Math.max(w / 1280.0, h / 720.0);
        int rw = (int) (w / scale), rh = (int) (h / scale);
        Draw.tex(c, Identifier.of("sunshine", "textures/bg.png"), 0, 0, w, h,
                (1280 - rw) / 2f, (720 - rh) / 2f, rw, rh, 1280, 720);
        int u = Math.max(2, h / 60);
        int x = Math.max(4, w / 2 - 92 - 20 * u) + 2 * u, y = h - 36 * u;
        Identifier skin = Identifier.ofVanilla("textures/entity/player/wide/steve.png");
        part(c, skin, x + 4 * u, y, u, 24, 8, 8, 8);          // head
        part(c, skin, x + 4 * u, y + 8 * u, u, 32, 20, 8, 12); // body
        part(c, skin, x, y + 8 * u, u, 44, 52, 4, 12);         // arms
        part(c, skin, x + 12 * u, y + 8 * u, u, 52, 20, 4, 12);
        part(c, skin, x + 4 * u, y + 20 * u, u, 28, 52, 4, 12); // legs
        part(c, skin, x + 8 * u, y + 20 * u, u, 12, 20, 4, 12);
        if (on("cape")) {
            Draw.tex(c, capeTexture(), x + 3 * u, y + 8 * u, 10 * u, 16 * u, 8, 8, 80, 128, 512, 256);
        }
        var font = MinecraftClient.getInstance().textRenderer;
        Text name = logo("\ue001").copy().append(Text.literal(" " + MinecraftClient.getInstance().getSession().getUsername())
                .styled(style -> style.withFont(Identifier.ofVanilla("default"))));
        int nx = x + 8 * u - font.getWidth(name) / 2;
        c.fill(nx - 3, y - 16, nx + font.getWidth(name) + 3, y - 3, 0x88000000);
        c.drawTextWithShadow(font, name, nx, y - 13, 0xFFFFFFFF);
    }

    private static void part(DrawContext c, Identifier skin, int x, int y, int unit, int u, int v, int w, int h) {
        Draw.tex(c, skin, x, y, w * unit, h * unit, u, v, w, h, 64, 64);
    }

    static int[] theme() { return LOOK[Math.floorMod(get("theme", 0), LOOK.length)]; }

    // The logo is a font glyph, so it keeps its full detail
    static Text logo(String glyph) {
        return Text.literal(glyph).styled(style -> style.withFont(Identifier.of("sunshine", "logo")));
    }

    static void box(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }
    private KeyBinding brightKey, capeKey, menuKey;

    static int get(String key, int fallback) {
        try { return Integer.parseInt(CONFIG.getProperty(key, "" + fallback)); }
        catch (NumberFormatException e) { return fallback; }
    }

    public static boolean on(String key) { return get(key, 1) == 1; }

    static void set(String key, int value) {
        CONFIG.setProperty(key, "" + value);
        try (OutputStream out = Files.newOutputStream(FILE)) { CONFIG.store(out, "Sunshine"); }
        catch (IOException e) { System.err.println("Sunshine: could not save settings"); }
    }

    @Override
    public void onInitializeClient() {
        try (InputStream in = Files.newInputStream(FILE)) { CONFIG.load(in); }
        catch (IOException e) { /* first run */ }

        HudRenderCallback.EVENT.register((context, delta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
            drawHud(context, mc);
        });
        brightKey = bind("fullbright", GLFW.GLFW_KEY_G);
        capeKey = bind("cape", GLFW.GLFW_KEY_H);
        menuKey = bind("menu", GLFW.GLFW_KEY_K);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyBinding bind(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.sunshine." + name, key, "category.sunshine"));
    }

    static void toggle(String key) { set(key, on(key) ? 0 : 1); }

    static void toggleBright(MinecraftClient mc) {
        if (mc.player == null) return;   // not in a world yet
        bright = !bright;
        if (!bright) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
    }

    private void tick(MinecraftClient mc) {
        Screen open = mc.currentScreen;
        if (on("custom") && open != null && open != vanilla) {
            if (open.getClass() == TitleScreen.class) mc.setScreen(new MainScreen());
            else if (open.getClass() == GameMenuScreen.class && mc.world != null) mc.setScreen(new PauseScreen());
        }
        if (mc.player == null || mc.world == null) return;
        while (brightKey.wasPressed()) toggleBright(mc);
        while (capeKey.wasPressed()) toggle("cape");
        while (menuKey.wasPressed()) mc.setScreen(new HudScreen());
        if (bright && !mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
        }
    }

    static void drawHud(DrawContext context, MinecraftClient mc) {
        int x = get("x", 4), y = get("y", 4);
        context.drawTextWithShadow(mc.textRenderer, logo("\ue001"), x, y - 2, 0xFFFFFFFF);
        context.drawTextWithShadow(mc.textRenderer, "Sunshine Client", x + 16, y, theme()[4]);
        y += 12;
        if (on("fps")) {
            context.drawTextWithShadow(mc.textRenderer, "FPS: " + mc.getCurrentFps(), x, y, 0xFFFFFFFF);
            y += 12;
        }
        if (on("xyz")) {
            String xyz = "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            context.drawTextWithShadow(mc.textRenderer, xyz, x, y, 0xFFFFFFFF);
            y += 12;
        }
        if (on("keys")) {
            String[] labels = {"W", "A", "S", "D"};
            boolean[] down = {mc.options.forwardKey.isPressed(), mc.options.leftKey.isPressed(),
                    mc.options.backKey.isPressed(), mc.options.rightKey.isPressed()};
            int[][] spot = {{22, 0}, {0, 22}, {22, 22}, {44, 22}};
            for (int i = 0; i < 4; i++) {
                int kx = x + spot[i][0], ky = y + spot[i][1];
                context.fill(kx, ky, kx + 20, ky + 20, down[i] ? 0xAAFFC933 : 0x88000000);
                context.drawCenteredTextWithShadow(mc.textRenderer, labels[i], kx + 10, ky + 6, 0xFFFFFFFF);
            }
        }
    }

    static class HudScreen extends Screen {
        HudScreen() { super(Text.literal("Sunshine Client")); }

        @Override
        protected void init() {
            toggleButton("FPS", "fps", 0, 0);
            toggleButton("Coordinates", "xyz", 1, 0);
            toggleButton("Keystrokes", "keys", 0, 1);
            toggleButton("Cape", "cape", 1, 1);
            button("Cape: " + CAPES[Math.floorMod(get("capecolor", 0), CAPES.length)], 1, 2, () -> {
                set("capecolor", (get("capecolor", 0) + 1) % CAPES.length);
                clearAndInit();
            });
            addDrawableChild(new Flat(column(0), row(2), 110, state("Fullbright", bright), b -> {
                toggleBright(client);
                b.setMessage(state("Fullbright", bright));
            }));
            button("Theme: " + THEMES[Math.floorMod(get("theme", 0), 4)], 0, 3, () -> {
                set("theme", (get("theme", 0) + 1) % 4);
                clearAndInit();
            });
            button("Reset position", 1, 3, () -> { set("x", 4); set("y", 4); });
            button("Move left", 0, 4, () -> set("x", Math.max(0, get("x", 4) - 10)));
            button("Move right", 1, 4, () -> set("x", Math.min(width - 90, get("x", 4) + 10)));
            button("Move up", 0, 5, () -> set("y", Math.max(0, get("y", 4) - 10)));
            button("Move down", 1, 5, () -> set("y", Math.min(height - 90, get("y", 4) + 10)));
            button("Done", 0, 6, () -> close());
            button(on("custom") ? "Menus: Sunshine" : "Menus: Vanilla", 1, 6, () -> {
                toggle("custom");
                clearAndInit();
            });
        }

        private int column(int c) { return width / 2 - 113 + c * 116; }
        private int row(int r) { return height / 2 - 70 + r * 23; }

        private static Text state(String label, boolean enabled) {
            return Text.literal(label + (enabled ? ": \u00a7aON" : ": \u00a7cOFF"));
        }

        private void toggleButton(String label, String key, int c, int r) {
            addDrawableChild(new Flat(column(c), row(r), 110, state(label, on(key)), b -> {
                toggle(key);
                b.setMessage(state(label, on(key)));
            }));
        }

        private void button(String label, int c, int r, Runnable action) {
            addDrawableChild(new Flat(column(c), row(r), 110, Text.literal(label), b -> action.run()));
        }

        @Override
        public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
            super.renderBackground(context, mouseX, mouseY, delta);
            int left = width / 2 - 122, right = width / 2 + 122;
            int top = height / 2 - 100, bottom = height / 2 + 96;
            context.fill(left, top, right, bottom, theme()[0]);
            context.fill(left, top, right, top + 22, theme()[4]);
            context.drawText(textRenderer, title, width / 2 - textRenderer.getWidth(title) / 2, top + 7, 0xFFFFFFFF, false);
        }

        @Override
        public boolean shouldPause() { return false; }
    }

    static class Flat extends ButtonWidget {
        Flat(int x, int y, int width, Text text, PressAction action) {
            super(x, y, width, 20, text, action, DEFAULT_NARRATION_SUPPLIER);
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            box(context, getX(), getY(), width, height,
                    isHovered() ? theme()[2] : theme()[1] & 0xE0FFFFFF);
            if (isHovered()) context.fill(getX() + 4, getY() + height - 2, getX() + width - 4, getY() + height - 1, theme()[4]);
            var font = MinecraftClient.getInstance().textRenderer;
            context.drawText(font, getMessage(), getX() + (width - font.getWidth(getMessage())) / 2,
                    getY() + 6, theme()[3], false);
        }
    }

    abstract static class Menu extends Screen {
        Menu() { super(Text.literal("SUNSHINE CLIENT")); }

        void item(String label, int x, int y, int w, Runnable action) {
            addDrawableChild(new Flat(x, y, w, Text.literal(label), b -> action.run()));
        }

        // logo and buttons are placed from this line
        int top() { return Math.max(46, height / 2 - 40); }

        void backdrop(DrawContext context, float delta) { context.fill(0, 0, width, height, 0x99000000); }

        @Override
        public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
            backdrop(context, delta);
            context.drawTextWithShadow(textRenderer, logo("\ue000"), width / 2 - 16, top() - 46, 0xFFFFFFFF);
            context.drawTextWithShadow(textRenderer, title, width / 2 - textRenderer.getWidth(title) / 2,
                    top() - 11, 0xFFFFFFFF);
        }
    }

    static class MainScreen extends Menu {
        @Override
        void backdrop(DrawContext context, float delta) { renderPanoramaBackground(context, delta); }

        @Override
        protected void init() {
            int left = width / 2 - 80, y = top();
            item("Singleplayer", left, y, 160, () -> client.setScreen(new SelectWorldScreen(this)));
            item("Multiplayer", left, y + 23, 160, () -> client.setScreen(new MultiplayerScreen(this)));
            item("Sunshine", left, y + 46, 78, () -> client.setScreen(new HudScreen()));
            item("Options", left + 82, y + 46, 78, () -> client.setScreen(new OptionsScreen(this, client.options)));
            item("Join our Discord", left, y + 69, 160, () -> Util.getOperatingSystem().open(DISCORD));
            item("Quit Game", width / 2 - 55, Math.min(height - 24, y + 90), 110, () -> client.scheduleStop());
            item("Vanilla", width - 66, 6, 60, () -> { vanilla = new TitleScreen(); client.setScreen(vanilla); });
        }

        @Override
        public boolean shouldCloseOnEsc() { return false; }
    }

    static class PauseScreen extends Menu {
        @Override
        protected void init() {
            int left = width / 2 - 80, y = top();
            item("Back to Game", left, y, 160, () -> close());
            item("Statistics", left, y + 23, 78, () -> client.setScreen(new StatsScreen(this, client.player.getStatHandler())));
            item("Options", left + 82, y + 23, 78, () -> client.setScreen(new OptionsScreen(this, client.options)));
            item("Sunshine", left, y + 46, 160, () -> client.setScreen(new HudScreen()));
            item("Leave World...", left, y + 69, 160, () -> { vanilla = new GameMenuScreen(true); client.setScreen(vanilla); });
            item("Join our Discord", 6, height - 26, 110, () -> Util.getOperatingSystem().open(DISCORD));
            item("Quit Game", left, y + 92, 160, () -> client.scheduleStop());
        }
    }
}
