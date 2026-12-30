package betterdiscord.fabric;

import static betterdiscord.fabric.Reach.*;

import betterdiscord.BetterDiscord;
import betterdiscord.Game;
import com.mojang.blaze3d.platform.NativeImage;
import io.netty.channel.Channel;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Minecraft 26.1 to 26.3. The game keeps its real names since 26.1, and since 26.2 it may draw without OpenGL: everything is drawn with the
 * game's own means. Compiled against 26.1; what moved in later versions is asked for by name.
 */
public final class Named implements Game {
    private static final Named game = new Named();
    private static final BetterDiscord mod = new BetterDiscord(game);
    /** Turned by the player since it was last asked for. */
    public static volatile double wheel;
    private static int packet = -1, errors;
    private static long ticked;

    static void start() {
        String version = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString();
        packet = Wire.packet(version);
        if (packet < 0) System.err.println("[BetterDiscord] Minecraft " + version + " is not known to this version of the mod");
    }

    /** After the bars and the chat (`screen` false) or after a screen: over whatever comes last. */
    public static void frame(GuiGraphicsExtractor graphics, boolean screen) {
        if (packet < 0 || errors > 20) return;
        try {
            if ((game.screen() != null) != screen) return;
            game.graphics = graphics;
            game.frames++;
            while (!game.freed.isEmpty() && game.freed.peek()[1] < game.frames) game.minecraft.getTextureManager().release(name((int) game.freed.poll()[0]));
            long now = System.nanoTime();
            if (now - ticked > 50_000_000L) { ticked = now; mod.tick(); }
            mod.frame();
        } catch (Throwable e) { if (errors++ < 5) e.printStackTrace(); }
        finally { game.graphics = null; }
    }
    static void closeView() { try { game.view(false); } catch (Exception e) { if (errors++ < 5) e.printStackTrace(); } }

    private final Minecraft minecraft = Minecraft.getInstance();
    private GuiGraphicsExtractor graphics;
    private long frames;
    private Object connection;
    private Channel channel;

    private static int integer(Object n) { return ((Number) n).intValue(); }
    /** The bars and the chat: a part of the interface of its own since 26.2. */
    private Object hud() throws Exception { return find(minecraft.gui.getClass(), false, 0, "hud") != null ? get(minecraft.gui, "hud") : minecraft.gui; }
    private Screen screen() throws Exception { return (Screen) (has(minecraft.gui, "screen", 0) ? call(minecraft.gui, "screen") : get(minecraft, "screen")); }
    private ChatComponent box() throws Exception { return (ChatComponent) call(hud(), "getChat"); }

    @Override public Object connection() throws Exception {
        Object handler = minecraft.player == null ? null : minecraft.getConnection();
        if (handler == null) { connection = null; return null; }
        if (handler != connection) {
            channel = (Channel) get(get(handler, "connection"), "channel");
            if (channel == null || channel.pipeline().get("decoder") == null) return null;
            connection = handler;
            Wire.attach(channel);
        }
        return connection;
    }
    @Override public void send(byte[] data) { Wire.send(channel, packet, data); }

    @Override public int width(String text) { return minecraft.font.width(text); }
    @Override public String color(int rgb) { return Colors.near(rgb); }

    /** Which entry of the chat is which line. */
    private final Map<Object, Integer> numbers = new IdentityHashMap<>();
    @Override public void line(int number, String text) throws Exception {
        ChatComponent box = box();
        box.addClientSystemMessage(Component.literal(text));
        List<?> entries = (List<?>) get(box, "allMessages");
        if (entries.isEmpty()) return;
        numbers.put(entries.get(0), number);
        if (numbers.size() > 1000) { Map<Object, Boolean> there = new IdentityHashMap<>(); for (Object e : entries) there.put(e, true); numbers.keySet().removeIf(e -> !there.containsKey(e)); }
    }

    @Override public Chat chat() throws Exception {
        Screen screen = screen();
        ChatComponent box = box();
        Chat c = new Chat();
        c.open = screen instanceof ChatScreen;
        if (screen != null && !c.open) return null;
        Object hud = hud();
        boolean hidden = has(hud, "isHidden", 0) ? (Boolean) call(hud, "isHidden") : (Boolean) get(minecraft.options, "hideGui");
        if (minecraft.options.chatVisibility().get().name().equals("HIDDEN") || hidden && !c.open) return null;
        c.scale = ((Number) call(box, "getScale")).doubleValue();
        if (c.scale <= 0) return null;
        c.width = (int) Math.ceil(integer(call(box, "getWidth")) / c.scale);
        // Behind the bar that marks who wrote a line.
        c.x = 4;
        c.bottom = Math.floor((screenHeight() - 40) / c.scale) * c.scale;
        c.rowHeight = integer(call(box, "getLineHeight"));
        List<?> all = (List<?>) get(box, "trimmedMessages");
        int from = integer(get(box, "chatScrollbarPos")), rows = box.getLinesPerPage(), now = integer(call(hud, "getGuiTicks"));
        double opacity = minecraft.options.chatOpacity().get() * .9 + .1;
        c.numbers = new int[Math.max(0, Math.min(rows, all.size() - from))];
        c.alpha = new double[c.numbers.length];
        for (int i = from; i < from + c.numbers.length; i++) {
            Object line = all.get(i);
            Integer n = numbers.get(call(line, "parent"));
            c.numbers[i - from] = n == null ? 0 : n;
            double age = Math.max(0, Math.min(1, (1 - (now - integer(call(line, "addedTime"))) / 200.) * 10));
            c.alpha[i - from] = (c.open ? 1 : age * age) * opacity;
        }
        return c;
    }

    @Override public int screenWidth() { return minecraft.getWindow().getGuiScaledWidth(); }
    @Override public int screenHeight() { return minecraft.getWindow().getGuiScaledHeight(); }
    @Override public double mouseX() { return minecraft.mouseHandler.xpos() * screenWidth() / minecraft.getWindow().getScreenWidth(); }
    @Override public double mouseY() { return minecraft.mouseHandler.ypos() * screenHeight() / minecraft.getWindow().getScreenHeight(); }
    /** What the game calls "left pressed" counts only while no screen is open. */
    @Override public boolean mouseDown() {
        try {
            Object button = get(minecraft.mouseHandler, "activeButton");
            return button != null && integer(call(button, "button")) == 0;
        } catch (Exception e) { return false; }
    }
    @Override public double wheel() { double w = wheel; wheel = 0; return w; }

    @Override public boolean viewing() throws Exception { return screen() instanceof Viewer; }
    @Override public void view(boolean open) throws Exception {
        final Screen to = open ? new Viewer(Component.empty()) : new ChatScreen("", false);
        final Object owner = has(minecraft.gui, "setScreen", 1) ? minecraft.gui : minecraft;
        // Not while the present screen is being drawn.
        minecraft.schedule(() -> { try { call(owner, "setScreen", to); } catch (Exception e) { if (errors++ < 5) e.printStackTrace(); } });
        wheel = 0;
    }

    private int textures;
    /** A texture may still belong to a picture that is on its way to the screen: it goes a few frames later. */
    private final ArrayDeque<long[]> freed = new ArrayDeque<>();
    private static Identifier name(int texture) { return Identifier.fromNamespaceAndPath(BetterDiscord.ID, "picture/" + texture); }
    @Override public int upload(int[] argb, int width, int height, boolean smooth) throws Exception {
        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0, i = 0; y < height; y++) for (int x = 0; x < width; x++) image.setPixel(x, y, argb[i++]);
        final int texture = ++textures;
        DynamicTexture t = new DynamicTexture(() -> "BetterDiscord " + texture, image);
        if (smooth) {
            Object cache = Class.forName("com.mojang.blaze3d.systems.RenderSystem").getMethod("getSamplerCache").invoke(null);
            for (Method m : cache.getClass().getMethods()) if (m.getName().equals("getClampToEdge") && m.getParameterCount() == 1)
                for (Object filter : m.getParameterTypes()[0].getEnumConstants()) if (((Enum<?>) filter).name().equals("LINEAR")) ((java.lang.reflect.Field) find(t.getClass(), false, 0, "sampler")).set(t, m.invoke(cache, filter));
        }
        minecraft.getTextureManager().register(name(texture), t);
        return texture;
    }
    @Override public void free(int texture) { freed.add(new long[] {texture, frames + 5}); }

    @Override public void begin() { graphics.nextStratum(); }
    @Override public void end() {}
    /** The game draws at whole numbers only: a square of this size is moved and stretched. */
    private static final int SIDE = 256;
    private void place(double x, double y, double w, double h) { graphics.pose().pushMatrix(); graphics.pose().translate((float) x, (float) y); graphics.pose().scale((float) (w / SIDE), (float) (h / SIDE)); }
    @Override public void fill(double x, double y, double w, double h, int argb) {
        place(x, y, w, h);
        graphics.fill(0, 0, SIDE, SIDE, argb);
        graphics.pose().popMatrix();
    }
    private Method blit;
    private Object pipeline;
    @Override public void picture(int texture, double x, double y, double w, double h, double u0, double v0, double u1, double v1, double alpha) {
        place(x, y, w, h);
        try {
            if (blit == null) {
                for (Method m : GuiGraphicsExtractor.class.getDeclaredMethods()) if (m.getName().equals("innerBlit") && m.getParameterCount() == 11 && m.getParameterTypes()[1] == Identifier.class) { m.setAccessible(true); blit = m; }
                pipeline = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
            }
            blit.invoke(graphics, pipeline, name(texture), 0, SIDE, 0, SIDE, (float) u0, (float) u1, (float) v0, (float) v1, (int) (Math.max(0, Math.min(1, alpha)) * 255) << 24 | 0xFFFFFF);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        finally { graphics.pose().popMatrix(); }
    }
    @Override public void text(String text, double x, double y) { graphics.text(minecraft.font, text, (int) Math.round(x), (int) Math.round(y), -1, true); }
}
