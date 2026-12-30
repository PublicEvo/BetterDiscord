package betterdiscord.fabric;

import betterdiscord.BetterDiscord;
import betterdiscord.Font;
import betterdiscord.Game;
import com.google.gson.Gson;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_2561;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL33;

/** Minecraft 1.14.4 to 1.21.11 through Fabric's names, which keep their numbers over the versions; what came or went is asked for. */
public final class Modern implements Game {
    private static final Map<String, Object> members = new HashMap<>();
    private static final Object NONE = new Object();
    private static final Modern game = new Modern();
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

    /** Before the finished picture goes to the screen. */
    public static void frame(Object framebuffer) {
        if (packet < 0 || errors > 20) return;
        try {
            if (framebuffer != call(game.minecraft(), "method_1522")) return;
            game.target = framebuffer;
            long now = System.nanoTime();
            if (now - ticked > 50_000_000L) { ticked = now; mod.tick(); }
            mod.frame();
        } catch (Throwable e) { if (errors++ < 5) e.printStackTrace(); }
    }
    static void closeView() { try { game.view(false); } catch (Exception e) { if (errors++ < 5) e.printStackTrace(); } }

    private static Object find(Class<?> owner, boolean method, int arguments, String name) {
        String key = owner.getName() + method + arguments + name;
        Object found = members.get(key);
        if (found == null) {
            found = NONE;
            search:
            for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
                if (method) { for (Method m : c.getDeclaredMethods()) if (m.getParameterCount() == arguments && m.getName().equals(name) && !m.isBridge()) { m.setAccessible(true); found = m; break search; } }
                else for (Field f : c.getDeclaredFields()) if (f.getName().equals(name)) { f.setAccessible(true); found = f; break search; }
            }
            members.put(key, found);
        }
        return found == NONE ? null : found;
    }
    private static boolean has(Object on, String method, int arguments) { return find(on.getClass(), true, arguments, method) != null; }
    private static Object get(Object from, String name) throws Exception {
        Field f = (Field) find(from.getClass(), false, 0, name);
        if (f == null) throw new NoSuchFieldException(from.getClass().getName() + "." + name);
        return f.get(from);
    }
    private static Object call(Object on, String name, Object... arguments) throws Exception {
        Method m = (Method) find(on.getClass(), true, arguments.length, name);
        if (m == null) throw new NoSuchMethodException(on.getClass().getName() + "." + name);
        try { return m.invoke(on, arguments); }
        catch (InvocationTargetException e) { if (e.getCause() instanceof Exception) throw (Exception) e.getCause(); throw e; }
    }
    private static int integer(Object n) { return ((Number) n).intValue(); }
    private static Class<?> type(String name) throws ClassNotFoundException { return Class.forName("net.minecraft." + name); }

    private Object minecraft, target, font;
    private Draw draw;
    private Object connection;
    private Channel channel;

    private Object minecraft() throws Exception { if (minecraft == null) minecraft = type("class_310").getMethod("method_1551").invoke(null); return minecraft; }
    private Object window() throws Exception { Object mc = minecraft(); return has(mc, "method_22683", 0) ? call(mc, "method_22683") : get(mc, "field_1704"); }
    private Object box() throws Exception { return call(get(minecraft(), "field_1705"), "method_1743"); }

    @Override public Object connection() throws Exception {
        if (get(minecraft(), "field_1724") == null) { connection = null; return null; }
        Object handler = call(minecraft(), "method_1562");
        if (handler == null) { connection = null; return null; }
        if (handler != connection) {
            Object wire = has(handler, "method_48296", 0) ? call(handler, "method_48296") : get(handler, "field_3689");
            channel = (Channel) get(wire, "field_11651");
            final Channel c = channel;
            if (c == null || c.pipeline().get("decoder") == null) return null;
            connection = handler;
            Wire.attach(c);
        }
        return connection;
    }
    @Override public void send(byte[] data) { Wire.send(channel, packet, data); }

    @Override public int width(String text) throws Exception {
        if (font == null) font = get(minecraft(), "field_1772");
        Method m = null;
        String key = "width of a string";
        Object known = members.get(key);
        if (known == null) { for (Method each : font.getClass().getMethods()) if (each.getName().equals("method_1727") && each.getParameterCount() == 1 && each.getParameterTypes()[0] == String.class) m = each; members.put(key, m); }
        else m = (Method) known;
        return integer(m.invoke(font, text));
    }

    @Override public String color(int rgb) {
        String best = "§f";
        double least = Double.MAX_VALUE;
        for (int i = 2; i < 16; i++) {
            int high = i > 7 ? 85 : 0, r = i == 6 ? 255 : high + (i >> 2 & 1) * 170, g = high + (i >> 1 & 1) * 170, b = high + (i & 1) * 170;
            double dr = r - (rgb >> 16 & 255), dg = g - (rgb >> 8 & 255), db = b - (rgb & 255), d = dr * dr * .3 + dg * dg * .59 + db * db * .11;
            if (d < least) { least = d; best = "§" + Integer.toHexString(i); }
        }
        return best;
    }

    private Object text(String text) throws Exception {
        // From 1.19 on; class_2585 is still there in the first of those versions, but only as what a text holds.
        try { return class_2561.class.getMethod("method_43470", String.class).invoke(null, text); }
        catch (NoSuchMethodException e) { return type("class_2585").getConstructor(String.class).newInstance(text); }
    }

    /** Which entry of the chat is which line; from 1.19 on its lines carry no number any more. */
    private final Map<Object, Integer> numbers = new IdentityHashMap<>();
    private boolean numbered() throws Exception { return find(type("class_303"), true, 0, "method_1413") != null; }

    @Override public void line(int number, String text) throws Exception {
        Object box = box(), line = text(text);
        if (numbered()) { call(box, "method_1804", line, number); return; }
        if (has(box, "method_44811", 3)) call(box, "method_44811", line, null, null); else call(box, "method_1812", line);
        List<?> entries = (List<?>) get(box, "field_2061");
        if (entries.isEmpty()) return;
        numbers.put(entries.get(0), number);
        if (numbers.size() > 1000) { Map<Object, Boolean> there = new IdentityHashMap<>(); for (Object e : entries) there.put(e, true); numbers.keySet().removeIf(e -> !there.containsKey(e)); }
    }

    private static Object option(Object options, String field) throws Exception { Object v = get(options, field); return v != null && has(v, "method_41753", 0) ? call(v, "method_41753") : v; }

    @Override public Chat chat() throws Exception {
        Object mc = minecraft(), screen = get(mc, "field_1755"), options = get(mc, "field_1690"), box = box();
        Chat c = new Chat();
        c.open = screen != null && type("class_408").isInstance(screen);
        if (screen != null && !c.open) return null;
        if (String.valueOf(((Enum<?>) option(options, "field_1877")).name()).equals("HIDDEN") || (Boolean) get(options, "field_1842") && !c.open) return null;
        c.scale = ((Number) call(box, "method_1814")).doubleValue();
        if (c.scale <= 0) return null;
        c.width = (int) Math.ceil(integer(call(box, "method_1811")) / c.scale);
        boolean numbered = numbered();
        // Behind the bar that marks who wrote a line, since 1.19.
        c.x = numbered ? 2 : 4;
        c.bottom = Math.floor((screenHeight() - 40) / c.scale) * c.scale;
        c.rowHeight = has(box, "method_44752", 0) ? integer(call(box, "method_44752")) : find(options.getClass(), false, 0, "field_23932") != null ? (int) (9 * (((Number) option(options, "field_23932")).doubleValue() + 1)) : 9;
        List<?> all = (List<?>) get(box, "field_2064");
        int from = integer(get(box, "field_2066")), rows = integer(call(box, "method_1813")), now = integer(call(get(mc, "field_1705"), "method_1738"));
        double opacity = ((Number) option(options, "field_1820")).doubleValue() * .9 + .1;
        c.numbers = new int[Math.max(0, Math.min(rows, all.size() - from))];
        c.alpha = new double[c.numbers.length];
        List<?> entries = numbered ? null : (List<?>) get(box, "field_2061");
        int entry = -1;
        for (int i = numbered ? from : 0; i < from + c.numbers.length; i++) {
            Object line = all.get(i);
            int number = 0, added;
            if (numbered) { number = integer(call(line, "method_1413")); added = integer(call(line, "method_1414")); }
            else {
                // The newest entry comes first, of each its last line.
                if ((Boolean) call(line, "comp_898")) entry++;
                if (i < from) continue;
                Integer n = entry >= 0 && entry < entries.size() ? numbers.get(entries.get(entry)) : null;
                if (n != null) number = n;
                added = integer(call(line, "comp_895"));
            }
            c.numbers[i - from] = number;
            double age = Math.max(0, Math.min(1, (1 - (now - added) / 200.) * 10));
            c.alpha[i - from] = (c.open ? 1 : age * age) * opacity;
        }
        return c;
    }

    private int window(String method) { try { return integer(call(window(), method)); } catch (Exception e) { return 1; } }
    @Override public int screenWidth() { return window("method_4486"); }
    @Override public int screenHeight() { return window("method_4502"); }
    private double mouse(String method, String all, String size) { try { return ((Number) call(get(minecraft(), "field_1729"), method)).doubleValue() * window(all) / window(size); } catch (Exception e) { return 0; } }
    @Override public double mouseX() { return mouse("method_1603", "method_4486", "method_4480"); }
    @Override public double mouseY() { return mouse("method_1604", "method_4502", "method_4507"); }
    @Override public boolean mouseDown() { try { return GLFW.glfwGetMouseButton((Long) call(window(), "method_4490"), 0) == 1; } catch (Exception e) { return false; } }
    @Override public double wheel() { double w = wheel; wheel = 0; return w; }

    @Override public boolean viewing() throws Exception { return get(minecraft(), "field_1755") instanceof Viewer; }
    @Override public void view(boolean open) throws Exception {
        Object to;
        if (open) to = new Viewer((class_2561) text(""));
        else {
            Constructor<?> c = type("class_408").getConstructors()[0];
            to = c.getParameterCount() == 1 ? c.newInstance("") : c.newInstance("", false);
        }
        call(minecraft(), "method_1507", to);
        wheel = 0;
    }

    @Override public int upload(int[] argb, int width, int height, boolean smooth) { return Draw.upload(argb, width, height, smooth); }
    @Override public void free(int texture) { GL33.glDeleteTextures(texture); }
    @Override public void begin() throws Exception {
        if (draw == null) draw = new Draw();
        Object color = get(target, "field_1475");
        int texture = color instanceof Integer ? (Integer) color : integer(call(color, "method_68427"));
        draw.begin(texture, integer(get(target, "field_1482")), integer(get(target, "field_1481")), screenWidth(), screenHeight());
    }
    @Override public void end() { draw.end(); }
    @Override public void fill(double x, double y, double w, double h, int argb) { draw.quad(0, x, y, w, h, 0, 0, 0, 0, (argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f); }
    @Override public void picture(int texture, double x, double y, double w, double h, double u0, double v0, double u1, double v1, double alpha) { draw.quad(texture, x, y, w, h, u0, v0, u1, v1, 1, 1, 1, (float) alpha); }

    private Font letters;
    @Override public void text(String text, double x, double y) throws Exception {
        if (letters == null) letters = letters();
        Font.Drawn d = letters.draw(this, text);
        picture(d.texture, Math.round(x), Math.round(y) - 2, d.width, d.height, 0, 0, 1, 1, 1);
    }

    /** The letters of the game itself, whatever resource pack is chosen. */
    private Font letters() throws Exception {
        ClassLoader loader = minecraft().getClass().getClassLoader();
        Font font = new Font();
        for (String file : new String[] {"assets/minecraft/font/include/default.json", "assets/minecraft/font/default.json"}) {
            InputStream in = loader.getResourceAsStream(file);
            if (in == null) continue;
            Map<?, ?> all;
            try { all = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Map.class); } finally { in.close(); }
            for (Object o : (List<?>) all.get("providers")) {
                Map<?, ?> p = (Map<?, ?>) o;
                if (!"bitmap".equals(p.get("type"))) continue;
                List<?> chars = (List<?>) p.get("chars");
                InputStream picture = loader.getResourceAsStream("assets/minecraft/textures/" + String.valueOf(p.get("file")).replace("minecraft:", ""));
                if (picture != null) font.add(picture, integer(p.get("ascent")), 8, chars.toArray(new String[0]));
            }
        }
        InputStream ascii = font.ready() ? null : loader.getResourceAsStream("assets/minecraft/textures/font/ascii.png");
        if (ascii != null) font.addAscii(ascii);
        return font;
    }
}
