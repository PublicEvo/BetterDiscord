package betterdiscord.forge;

import betterdiscord.BetterDiscord;
import betterdiscord.Game;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/** Minecraft 1.6.4 to 1.12.2 through its runtime (SRG) names; where a version has another name, both stand here. */
final class Classic implements Game {
    private static final Map<String, Object> members = new HashMap<String, Object>();
    private static final Object NONE = new Object();
    private static final Classic game = new Classic();
    private static final BetterDiscord mod = new BetterDiscord(game);
    static Sender sender;
    private static int errors;

    static void tick() { mod.tick(); }
    static void drawn() { mod.frame(); }
    static void closeView() { try { game.view(false); } catch (Exception e) { if (errors++ < 5) e.printStackTrace(); } }

    static Class<?> type(String... names) throws ClassNotFoundException {
        for (String n : names) try { return Class.forName(n); } catch (ClassNotFoundException e) { /* another version */ }
        throw new ClassNotFoundException(names[0]);
    }

    private static Object find(Class<?> owner, boolean method, int arguments, String... names) {
        String key = owner.getName() + method + arguments + java.util.Arrays.toString(names);
        Object found = members.get(key);
        if (found == null) {
            found = NONE;
            search:
            for (Class<?> c = owner; c != null; c = c.getSuperclass()) for (String n : names) {
                if (method) { for (Method m : c.getDeclaredMethods()) if (m.getParameterTypes().length == arguments && m.getName().equals(n)) { m.setAccessible(true); found = m; break search; } }
                else for (Field f : c.getDeclaredFields()) if (f.getName().equals(n)) { f.setAccessible(true); found = f; break search; }
            }
            members.put(key, found);
        }
        return found == NONE ? null : found;
    }
    private static Object get(Object from, String... names) throws Exception {
        Field f = (Field) find(from.getClass(), false, 0, names);
        if (f == null) throw new NoSuchFieldException(from.getClass().getName() + "." + names[0]);
        return f.get(from);
    }
    private static Object call(Object on, String[] names, Object... arguments) throws Exception {
        Method m = (Method) find(on.getClass(), true, arguments.length, names);
        if (m == null) throw new NoSuchMethodException(on.getClass().getName() + "." + names[0]);
        try { return m.invoke(on, arguments); }
        catch (InvocationTargetException e) { if (e.getCause() instanceof Exception) throw (Exception) e.getCause(); throw e; }
    }
    private static String[] n(String... names) { return names; }
    private static int integer(Object n) { return ((Number) n).intValue(); }

    private Object minecraft, font, scaled;
    private int width = 1, height = 1, shownW, shownH;

    private Object minecraft() throws Exception {
        if (minecraft == null) minecraft = ((Method) find(type("net.minecraft.client.Minecraft"), true, 0, "func_71410_x")).invoke(null);
        return minecraft;
    }
    private Object font() throws Exception { if (font == null) font = get(minecraft(), "field_71466_p"); return font; }
    private Object screen() throws Exception { return get(minecraft(), "field_71462_r"); }
    private Object overlay() throws Exception { return get(minecraft(), "field_71456_v"); }
    private Object chatBox() throws Exception { return get(overlay(), "field_73840_e"); }

    @Override public Object connection() throws Exception {
        if (get(minecraft(), "field_71439_g") == null) return null;
        return call(minecraft(), n("func_147114_u", "func_71391_r"));
    }
    @Override public void send(byte[] data) throws Exception { sender.send(data); }
    @Override public int width(String text) throws Exception { return integer(call(font(), n("func_78256_a"), text)); }

    @Override public String color(int rgb) {
        String best = "§f";
        double least = Double.MAX_VALUE;
        for (int i = 1; i < 16; i++) {
            int high = i > 7 ? 85 : 0, r = high + (i >> 2 & 1) * 170, g = high + (i >> 1 & 1) * 170, b = high + (i & 1) * 170;
            if (i == 6) r = 255;
            // Dark blue cannot be read on the dark chat.
            if (i == 1) continue;
            double dr = r - (rgb >> 16 & 255), dg = g - (rgb >> 8 & 255), db = b - (rgb & 255), d = dr * dr * .3 + dg * dg * .59 + db * db * .11;
            if (d < least) { least = d; best = "§" + Integer.toHexString(i); }
        }
        return best;
    }

    private Constructor<?> component;
    @Override public void line(int number, String text) throws Exception {
        Object box = chatBox(), line = text;
        int now = integer(call(overlay(), n("func_73834_c")));
        if (find(box.getClass(), true, 4, "func_146237_a") != null) {
            if (component == null) component = type("net.minecraft.util.text.TextComponentString", "net.minecraft.util.ChatComponentText").getConstructor(String.class);
            line = component.newInstance(text);
        }
        call(box, n("func_146237_a", "func_96129_a"), line, number, now, false);
    }

    @Override public Chat chat() throws Exception {
        measure();
        Object screen = screen(), settings = get(minecraft(), "field_71474_y"), box = chatBox();
        Chat c = new Chat();
        c.open = screen != null && type("net.minecraft.client.gui.GuiChat").isInstance(screen);
        if (screen != null && !c.open) return null;
        String visible = String.valueOf(get(settings, "field_74343_n"));
        if (visible.equals("2") || visible.equals("HIDDEN") || ((Boolean) get(settings, "field_74319_N")).booleanValue() && !c.open) return null;
        c.scale = ((Number) call(box, n("func_146244_h", "func_96131_h"))).doubleValue();
        c.width = (int) Math.floor(integer(call(box, n("func_146228_f", "func_96126_f"))) / c.scale);
        c.x = 2;
        // 1.9 moved the chat up, over the attack indicator.
        c.bottom = height - (raised() ? 40 : 28);
        List<?> all = (List<?>) get(box, "field_146253_i", "field_96134_d");
        int from = integer(get(box, "field_146250_j", "field_73768_d")), rows = integer(call(box, n("func_146232_i", "func_96127_i"))), now = integer(call(overlay(), n("func_73834_c")));
        double opacity = ((Number) get(settings, "field_74357_r")).doubleValue() * .9 + .1;
        c.numbers = new int[Math.max(0, Math.min(rows, all.size() - from))];
        c.alpha = new double[c.numbers.length];
        for (int i = 0; i < c.numbers.length; i++) {
            Object line = all.get(from + i);
            if (line == null) continue;
            c.numbers[i] = integer(call(line, n("func_74539_c")));
            double age = Math.max(0, Math.min(1, (1 - (now - integer(call(line, n("func_74540_b")))) / 200.) * 10));
            c.alpha[i] = (c.open ? 1 : age * age) * opacity;
        }
        return c;
    }
    private Boolean raised;
    private boolean raised() {
        if (raised == null) try { type("net.minecraft.util.text.ITextComponent"); raised = true; } catch (ClassNotFoundException e) { raised = false; }
        return raised;
    }

    private void measure() throws Exception {
        Object mc = minecraft();
        shownW = integer(get(mc, "field_71443_c")); shownH = integer(get(mc, "field_71440_d"));
        Constructor<?> c = type("net.minecraft.client.gui.ScaledResolution").getConstructors()[0];
        Object scaled = c.getParameterTypes().length == 1 ? c.newInstance(mc) : c.newInstance(c.getParameterTypes()[0].isInstance(mc) ? mc : get(mc, "field_71474_y"), shownW, shownH);
        width = integer(call(scaled, n("func_78326_a"))); height = integer(call(scaled, n("func_78328_b")));
    }
    @Override public int screenWidth() { return width; }
    @Override public int screenHeight() { return height; }
    @Override public double mouseX() { return Mouse.getX() * (double) width / shownW; }
    @Override public double mouseY() { return height - Mouse.getY() * (double) height / shownH; }
    @Override public boolean mouseDown() { return Mouse.isButtonDown(0); }
    @Override public double wheel() { return Mouse.getDWheel() / 120.; }

    @Override public boolean viewing() throws Exception { boolean v = screen() instanceof Viewer; if (v) measure(); return v; }
    @Override public void view(boolean open) throws Exception {
        Object to = open ? new Viewer() : type("net.minecraft.client.gui.GuiChat").getConstructor().newInstance();
        call(minecraft(), n("func_147108_a", "func_71373_a"), to);
        Mouse.getDWheel();
    }

    @Override public int upload(int[] argb, int w, int h, boolean smooth) {
        ByteBuffer b = ByteBuffer.allocateDirect(argb.length * 4).order(ByteOrder.nativeOrder());
        for (int p : argb) b.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
        b.flip();
        int before = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D), t = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, t);
        GL11.glPushClientAttrib(GL11.GL_CLIENT_PIXEL_STORE_BIT);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0); GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0); GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        int filter = smooth ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        GL11.glPopClientAttrib();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, before);
        return t;
    }
    @Override public void free(int texture) { GL11.glDeleteTextures(texture); }

    // Plain OpenGL, put back as it was: the game keeps its own notes of the state.
    @Override public void begin() {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPushMatrix(); GL11.glLoadIdentity();
        GL11.glOrtho(0, width, height, 0, 1000, 3000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPushMatrix(); GL11.glLoadIdentity();
        GL11.glTranslatef(0, 0, -2000);
        state();
    }
    private static void state() {
        GL11.glDisable(GL11.GL_LIGHTING); GL11.glDisable(GL11.GL_DEPTH_TEST); GL11.glDisable(GL11.GL_ALPHA_TEST); GL11.glDisable(GL11.GL_FOG); GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND); GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }
    @Override public void end() {
        GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
    private static void quad(double x, double y, double w, double h, double u0, double v0, double u1, double v1) {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2d(u0, v1); GL11.glVertex2d(x, y + h);
        GL11.glTexCoord2d(u1, v1); GL11.glVertex2d(x + w, y + h);
        GL11.glTexCoord2d(u1, v0); GL11.glVertex2d(x + w, y);
        GL11.glTexCoord2d(u0, v0); GL11.glVertex2d(x, y);
        GL11.glEnd();
    }
    @Override public void fill(double x, double y, double w, double h, int argb) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        quad(x, y, w, h, 0, 0, 0, 0);
    }
    @Override public void picture(int texture, double x, double y, double w, double h, double u0, double v0, double u1, double v1, double alpha) {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glColor4f(1, 1, 1, (float) alpha);
        quad(x, y, w, h, u0, v0, u1, v1);
    }
    @Override public void text(String text, double x, double y) throws Exception {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        // The font remembers which texture it bound last through the game's notes; those are of before `begin`.
        Object font = font();
        Method m = (Method) find(font.getClass(), true, 4, "func_78276_b");
        Object textures = get(minecraft(), "field_71446_o");
        Method bind = (Method) find(textures.getClass(), true, 1, "func_110577_a");
        bind.invoke(textures, other());
        m.invoke(font, text, (int) x, (int) y, -1);
        state();
    }
    private Object other;
    /** Any texture of the game but the font's: the font then binds its own anew. */
    private Object other() throws Exception {
        if (other == null) other = type("net.minecraft.util.ResourceLocation").getConstructor(String.class).newInstance("textures/gui/icons.png");
        return other;
    }
}
