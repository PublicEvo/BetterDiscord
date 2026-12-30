package betterdiscord;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** The game's own letters, drawn by the mod: for versions whose drawing changes too often to go along with. */
public final class Font {
    private static final class Letter { int width; int[] rows = new int[12]; int ascent; }
    /** A text as a picture, one pixel for one unit; the letters begin at its upper left corner. */
    public static final class Drawn { public int width, height, texture; }

    private final Map<Character, Letter> letters = new HashMap<Character, Letter>();
    private final LinkedHashMap<String, Drawn> drawn = new LinkedHashMap<String, Drawn>(16, .75f, true);

    public void add(InputStream picture, int ascent, int cell, String[] rows) throws Exception {
        BufferedImage image;
        try { image = ImageIO.read(picture); } finally { picture.close(); }
        int size = image.getWidth() / 16, scale = Math.max(1, size / 8), tall = image.getHeight() / rows.length;
        for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length() && x < 16; x++) {
            char c = rows[y].charAt(x);
            if (c == 0 || c == ' ' || letters.containsKey(c)) continue;
            Letter l = new Letter();
            l.ascent = ascent;
            for (int py = 0; py < tall / scale && py < 12; py++) for (int px = 0; px < 8; px++)
                if (image.getRGB(x * size + px * scale, y * tall + py * scale) >>> 24 > 127) { l.rows[py] |= 1 << px; l.width = Math.max(l.width, px + 2); }
            if (l.width > 0) letters.put(c, l);
        }
    }
    public void addAscii(InputStream picture) throws Exception {
        String[] rows = new String[16];
        for (int i = 0; i < 16; i++) { char[] row = new char[16]; for (int j = 0; j < 16; j++) { int c = i * 16 + j; row[j] = c > 32 && c < 127 ? (char) c : 0; } rows[i] = new String(row); }
        add(picture, 7, 8, rows);
    }
    public boolean ready() { return letters.size() > 90; }

    private static int color(char code, int before) {
        int i = "0123456789abcdef".indexOf(code);
        if (i < 0) return code == 'r' ? 0xFFFFFF : before;
        int high = i > 7 ? 85 : 0;
        return (i == 6 ? 255 : high + (i >> 2 & 1) * 170) << 16 | high + (i >> 1 & 1) * 170 << 8 | high + (i & 1) * 170;
    }

    public Drawn draw(Game game, String text) throws Exception {
        Drawn d = drawn.get(text);
        if (d != null) return d;
        int width = 0;
        boolean bold = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) { bold = text.charAt(++i) == 'l'; continue; }
            Letter l = letters.get(c);
            width += (l == null ? 4 : l.width) + (bold ? 1 : 0);
        }
        d = new Drawn();
        d.width = Math.max(1, width + 1); d.height = 13;
        int[] pixels = new int[d.width * d.height];
        for (int pass = 0; pass < 2; pass++) {
            int x = 0, rgb = 0xFFFFFF;
            boolean under = false;
            bold = false;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '§' && i + 1 < text.length()) {
                    char k = text.charAt(++i);
                    if (k == 'l') bold = true; else if (k == 'n') under = true; else { rgb = color(k, rgb); bold = under = false; }
                    continue;
                }
                Letter l = letters.get(c);
                // First the shadow, one unit down and right.
                int off = 1 - pass, ink = 0xFF000000 | (pass == 0 ? (rgb & 0xFCFCFC) >> 2 : rgb), w = (l == null ? 4 : l.width) + (bold ? 1 : 0);
                if (l != null) for (int y = 0; y < 12; y++) for (int px = 0; px < 8; px++) if ((l.rows[y] >> px & 1) != 0)
                    for (int b = 0; b <= (bold ? 1 : 0); b++) put(pixels, d, x + px + off + b, y + 9 - l.ascent + off, ink);
                if (under) for (int px = 0; px < w; px++) put(pixels, d, x + px + off, 10 + off, ink);
                x += w;
            }
        }
        d.texture = game.upload(pixels, d.width, d.height, false);
        drawn.put(text, d);
        if (drawn.size() > 64) { Map.Entry<String, Drawn> old = drawn.entrySet().iterator().next(); game.free(old.getValue().texture); drawn.remove(old.getKey()); }
        return d;
    }
    private static void put(int[] pixels, Drawn d, int x, int y, int ink) { if (x >= 0 && x < d.width && y >= 0 && y < d.height) pixels[y * d.width + x] = ink; }
}
