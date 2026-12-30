package betterdiscord;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.net.URI;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Shows the Discord side of a PublicEvo server's chat with its pictures, stickers, emoji, replies and formatting. Everything comes through
 * the connection to the game server, so Discord itself is never asked. This class and its neighbours know no version of the game.
 */
public final class BetterDiscord {
    public static final String ID = "betterdiscord", VERSION = "1.1", CHANNEL = "pdiscord:main";
    /** Filled by the network threads. */
    public static final Queue<byte[]> received = new ConcurrentLinkedQueue<byte[]>();

    private static final int FIRST = 1 << 28, MOST_LINES = 600;

    private final Game game;
    private final Pictures pictures;
    private final LinkedHashMap<Integer, Layout.Line> lines = new LinkedHashMap<Integer, Layout.Line>();
    private int next = FIRST;
    private Object connection;
    private boolean down;
    private int errors;

    // The picture that is looked at.
    private Layout.Mark shown;
    private String asked;
    private double zoom, panX, panY, dragX, dragY;
    private boolean dragged;

    public BetterDiscord(Game game) { this.game = game; pictures = new Pictures(game); }

    private void error(Throwable e) { if (errors++ < 10) { System.err.println("[BetterDiscord] " + e); e.printStackTrace(); } }

    /** Twenty times a second. */
    public void tick() {
        try {
            Object now = game.connection();
            if (now != connection) {
                connection = now;
                received.clear();
                pictures.connected();
                if (now != null) game.send(new byte[] {0, 1});
            }
            if (now == null) return;
            for (byte[] data; (data = received.poll()) != null;) read(data);
        } catch (Throwable e) { error(e); }
    }

    private void read(byte[] data) throws Exception {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        switch (in.readByte()) {
            case 1:
                Game.Chat chat = game.chat();
                for (Layout.Line line : Layout.of(game, Message.read(in), chat == null ? 300 : chat.width - 2)) {
                    int number = next++;
                    if (next == Integer.MAX_VALUE) next = FIRST;
                    lines.put(number, line);
                    game.line(number, line.text);
                }
                for (Iterator<Integer> old = lines.keySet().iterator(); lines.size() > MOST_LINES;) { old.next(); old.remove(); }
                break;
            case 2: pictures.part(in.readByte(), in.readLong(), in.readInt(), in.readInt(), in); break;
            case 3: pictures.absent(in.readByte(), in.readLong()); break;
            default:
        }
    }

    /** After the game drew its interface. */
    public void frame() {
        if (connection == null) return;
        try {
            pictures.tick();
            boolean click = game.mouseDown() && !down;
            down = game.mouseDown();
            if (game.viewing()) { if (shown != null || asked != null) view(click); return; }
            shown = null;
            asked = null;
            Game.Chat chat = game.chat();
            if (chat == null) return;
            boolean any = false;
            for (int n : chat.numbers) any |= lines.containsKey(n);
            if (!any) return;
            game.begin();
            try { chat(chat, click); } finally { game.end(); }
            // Only now: the game sets the graphics card up anew for another screen.
            if (shown != null || asked != null) game.view(true);
        } catch (Throwable e) { error(e); }
    }

    private void chat(Game.Chat chat, boolean click) throws Exception {
        double s = chat.scale, mx = game.mouseX(), my = game.mouseY(), row = chat.rowHeight * s;
        Layout.Mark hit = null;
        // First what lies under the mouse: a picture lights up on all its rows.
        for (int i = 0; chat.open && i < chat.numbers.length; i++) {
            Layout.Line line = lines.get(chat.numbers[i]);
            double bottom = chat.bottom - i * row;
            if (line == null || my >= bottom || my < bottom - row) continue;
            for (Layout.Mark k : line.marks) if (mx >= chat.x + k.x * s && mx < chat.x + (k.x + k.width) * s && (k.kind != Layout.Mark.PICTURE || (k.top + (my - bottom + row) / row) * 9 < k.height)) hit = k;
        }
        for (int i = 0; i < chat.numbers.length; i++) {
            Layout.Line line = lines.get(chat.numbers[i]);
            // A line the game broke once more has its marks elsewhere.
            if (line == null || chat.alpha[i] <= .02 || i > 0 && chat.numbers[i - 1] == chat.numbers[i] || i + 1 < chat.numbers.length && chat.numbers[i + 1] == chat.numbers[i]) continue;
            double top = chat.bottom - (i + 1) * row, alpha = chat.alpha[i];
            for (Layout.Mark k : line.marks) {
                double x = chat.x + k.x * s, w = k.width * s;
                switch (k.kind) {
                    case Layout.Mark.MENTION: game.fill(x - s, top, w + s, row, argb(alpha * .25, 0x5865F2)); break;
                    case Layout.Mark.SPOILER: if (!k.open[0]) game.fill(x, top, w, row, argb(alpha, k == hit ? 0x3a3d44 : 0x1e1f22)); break;
                    case Layout.Mark.LINK: if (k == hit) game.fill(x, top + row - s, w, s, argb(alpha, 0x5865F2)); break;
                    case Layout.Mark.EMOJI: emoji(k, x, top, w, row, s, alpha); break;
                    default: part(k, x, top, w, row, s, alpha, hit != null && hit.kind == Layout.Mark.PICTURE && hit.file != null && hit.file == k.file);
                }
            }
        }
        if (hit == null) return;
        if (hit.kind == Layout.Mark.EMOJI && hit.name != null) hint(hit.name, mx, my);
        if (hit.kind == Layout.Mark.PICTURE && hit.file == null && hit.name != null) hint(hit.name, mx, my);
        if (hit.kind == Layout.Mark.PICTURE && hit.file != null) hint(hit.file.kind == Message.STICKER ? "Стикер: " + hit.name : hit.name, mx, my);
        if (hit.kind == Layout.Mark.LINK && hit.url != null) hint(hit.url.length() > 60 ? hit.url.substring(0, 60) + "…" : hit.url, mx, my);
        if (!click) return;
        if (hit.kind == Layout.Mark.SPOILER) hit.open[0] = true;
        else if (hit.kind == Layout.Mark.LINK && hit.url != null) asked = hit.url;
        else if (hit.kind == Layout.Mark.PICTURE && hit.file != null && hit.file.kind != Message.STICKER) { shown = hit; zoom = 1; panX = panY = 0; }
    }

    private static int argb(double alpha, int rgb) { return (int) (Math.max(0, Math.min(1, alpha)) * 255) << 24 | rgb; }

    private void hint(String text, double mx, double my) throws Exception {
        if (text.isEmpty()) return;
        int w = game.width(text);
        double x = Math.max(4, Math.min(mx + 8, game.screenWidth() - w - 5)), y = Math.max(5, my - 14);
        game.fill(x - 3, y - 3, w + 6, 14, 0xF0100010);
        game.fill(x - 3, y - 3, w + 6, 1, 0xFF5865F2);
        game.text("§f" + text, x, y);
    }

    private void emoji(Layout.Mark k, double x, double top, double w, double h, double s, double alpha) throws Exception {
        Pictures.Picture p = pictures.get(false, k.media);
        if (p != null) game.picture(p.texture(), x, top, h, h, 0, 0, 1, 1, alpha);
        else game.fill(x + s, top + s, h - 2 * s, h - 2 * s, argb(alpha * .3, 0x888888));
    }

    /** The part of a picture that lies on one row. */
    private void part(Layout.Mark k, double x, double top, double w, double row, double s, double alpha, boolean hovered) throws Exception {
        double from = k.top * 9 / k.height, to = Math.min(1, (k.top + 1) * 9 / k.height), h = (to - from) * k.height * row / 9;
        Pictures.Picture p = pictures.get(false, k.media);
        if (p == null) {
            game.fill(x, top, w, h, argb(alpha * .8, 0x2b2d31));
            if (k.top == 0 && pictures.missing(false, k.media)) game.fill(x, top, w, s, argb(alpha, 0xDA373C));
        } else game.picture(p.texture(), x, top, w, h, 0, from, 1, to, alpha);
        if (hovered) {
            int c = argb(alpha, 0xFFFFFF);
            game.fill(x - s, top, s, h, c); game.fill(x + w, top, s, h, c);
            if (k.top == 0) game.fill(x - s, top - s, w + 2 * s, s, c);
            if (to == 1) game.fill(x - s, top + h, w + 2 * s, s, c);
        }
        if (k.file != null && k.file.kind == Message.VIDEO) play(x + w / 2, top - k.top * row + k.height * row / 18, top, top + h, 9 * s, alpha);
    }

    /** A triangle to the right, only its rows between `top` and `bottom`. */
    private void play(double x, double y, double top, double bottom, double size, double alpha) {
        double step = Math.max(.5, size / 18);
        for (double dy = -size; dy < size; dy += step) {
            if (y + dy < top || y + dy >= bottom) continue;
            game.fill(x - size, y + dy, 2 * size, step, argb(alpha * .6, 0));
            double half = size * .55;
            if (Math.abs(dy) < half) game.fill(x - half * .7, y + dy, (half - Math.abs(dy)) * 1.6, step, argb(alpha, 0xFFFFFF));
        }
    }

    private boolean button(String text, double x, double y, boolean click) throws Exception {
        int w = game.width(text) + 16;
        double mx = game.mouseX(), my = game.mouseY();
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 18;
        game.fill(x, y, w, 18, 0xFF000000);
        game.fill(x + 1, y + 1, w - 2, 16, over ? 0xFF5865F2 : 0xFF3c3f45);
        game.fill(x + 1, y + 1, w - 2, 1, over ? 0xFF8b95f7 : 0xFF565a62);
        game.text("§f" + text, x + 8, y + 5);
        return over && click;
    }

    private void view(boolean click) throws Exception {
        int w = game.screenWidth(), h = game.screenHeight();
        boolean close = false;
        String open = null;
        game.begin();
        try {
            game.fill(0, 0, w, h, 0xD8000000);
            if (asked != null) {
                String title = "§fОткрыть ссылку в браузере?", url = asked;
                game.text(title, (w - game.width(title)) / 2., h / 2. - 30);
                while (url.length() > 10 && game.width(url) > w - 30) url = url.substring(0, url.length() - 6) + "…";
                game.text("§9" + url, (w - game.width(url)) / 2., h / 2. - 12);
                if (button("Открыть", w / 2. - 70, h / 2. + 8, click)) open = asked;
                close = button("Отмена", w / 2. + 10, h / 2. + 8, click) || open != null;
            } else {
                Pictures.Picture p = pictures.get(true, shown.media);
                if (p == null) p = pictures.get(false, shown.media);
                double areaH = h - 44, fit = Math.min((w - 20.) / shown.file.width, areaH / shown.file.height);
                // Not blown up past two screen units a pixel on its own.
                fit = Math.min(fit, 2);
                double mx = game.mouseX(), my = game.mouseY(), wheel = game.wheel(), cx = w / 2., cy = 6 + areaH / 2;
                if (wheel != 0) {
                    double before = zoom;
                    zoom = Math.max(1, Math.min(16, zoom * Math.pow(1.25, Math.max(-3, Math.min(3, wheel)))));
                    // The point under the mouse stays there.
                    panX = (panX - (mx - cx)) * zoom / before + (mx - cx);
                    panY = (panY - (my - cy)) * zoom / before + (my - cy);
                }
                boolean onBar = my >= h - 30;
                if (click) dragged = !onBar;
                else if (down && dragged) { panX += mx - dragX; panY += my - dragY; }
                dragX = mx; dragY = my;
                double pw = shown.file.width * fit * zoom, ph = shown.file.height * fit * zoom;
                double sideX = Math.max(0, (pw - w) / 2 + 20), sideY = Math.max(0, (ph - areaH) / 2 + 20);
                if (zoom == 1) sideX = sideY = 0;
                panX = Math.max(-sideX, Math.min(sideX, panX));
                panY = Math.max(-sideY, Math.min(sideY, panY));
                double x = cx - pw / 2 + panX, y = cy - ph / 2 + panY;
                if (p == null) game.fill(x, y, pw, ph, 0xFF2b2d31); else game.picture(p.texture(), x, y, pw, ph, 0, 0, 1, 1, 1);
                if (shown.file.kind == Message.VIDEO) play(cx + panX, cy + panY, 0, h, 24, 1);
                game.fill(0, h - 30, w, 30, 0xE01e1f22);
                String name = shown.name, about = shown.file.width + "×" + shown.file.height + (shown.file.size > 0 ? ", " + Layout.size(shown.file.size) : "") + (zoom > 1.01 ? ", " + Math.round(zoom * 100) + "%" : "");
                String browser = shown.file.kind == Message.VIDEO ? "Смотреть в браузере" : "Открыть в браузере";
                int bw = game.width(browser) + 16, cw = game.width("Закрыть") + 16;
                while (name.length() > 4 && game.width(name) > w - bw - cw - 30) name = name.substring(0, name.length() - 4) + "…";
                game.text("§f" + name, 8, h - 25);
                game.text("§7" + about, 8, h - 13);
                if (!shown.url.isEmpty() && button(browser, w - bw - cw - 12, h - 24, click)) open = shown.url;
                close = button("Закрыть", w - cw - 6, h - 24, click);
                // A click beside the picture closes it, as in Discord.
                if (click && !onBar && (mx < x || mx > x + pw || my < y || my > y + ph)) close = true;
            }
        } finally { game.end(); }
        if (open != null) browse(open);
        if (close) game.view(false);
    }

    private static void browse(final String url) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return;
        Thread t = new Thread("BetterDiscord browser") {
            @Override public void run() {
                try {
                    String system = System.getProperty("os.name").toLowerCase();
                    String address = new URI(url).toASCIIString();
                    String[] command = system.contains("win") ? new String[] {"rundll32", "url.dll,FileProtocolHandler", address} : new String[] {system.contains("mac") ? "open" : "xdg-open", address};
                    Runtime.getRuntime().exec(command);
                } catch (Exception e) { System.err.println("[BetterDiscord] " + e); }
            }
        };
        t.setDaemon(true);
        t.start();
    }
}
