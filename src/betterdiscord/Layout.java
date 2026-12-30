package betterdiscord;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Breaks a message into lines of chat and notes what is drawn over them. */
final class Layout {
    /** Something on a line: from `x` on, `width` wide. A picture covers several lines: this one shows the part from `top` rows down. */
    static final class Mark {
        static final int EMOJI = 0, LINK = 1, MENTION = 2, SPOILER = 3, PICTURE = 4;
        int kind;
        double x, width, height;
        int top;
        long media;
        String url, name;
        Message.Attachment file;
        /** Shared by the marks of one spoiler; `[0]` once it was opened. */
        boolean[] open;
    }
    static final class Line { String text; final List<Mark> marks = new ArrayList<Mark>(); }

    static final int ROW = 9, GAP = 3, PICTURE_ROWS = 8, BIG_EMOJI = 24;
    // The characters the server puts around parts of a text.
    private static final char EMOJI = '\uE000', LINK = '\uE100', SPOILER = '\uE1FD', MENTION = '\uE1FE', END = '\uE1FF';

    private final Game game;
    private final int max;
    private final List<Line> lines = new ArrayList<Line>();
    private static final Map<String, Integer> widths = new HashMap<String, Integer>();

    private Layout(Game game, int max) { this.game = game; this.max = max; }

    /** One piece of a text: a character, an emoji or the start or end of a part. */
    private static final class Piece { char c; int width; String style; long media; String name; }

    static List<Line> of(Game game, Message m, int max) throws Exception {
        if (widths.size() > 5000) widths.clear();
        Layout l = new Layout(game, max);
        if (m.replyAuthor != null) l.reply(m);
        String head = "§9[Discord] §7" + clean(m.author) + ": §f";
        boolean big = !m.body.isEmpty() && onlyEmoji(m.body);
        l.text(m, head + (big ? "" : m.body), 0);
        if (big) l.bigEmoji(m);
        l.files(m);
        return l.lines;
    }

    private static boolean onlyEmoji(String body) {
        int n = 0;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c == '§') { i++; continue; }
            if (c >= EMOJI && c < LINK) n++; else if (c != ' ' && c != '\n') return false;
        }
        return n > 0 && n <= 10;
    }

    private static String clean(String s) { return s.replace('\n', ' '); }

    private void reply(Message m) throws Exception {
        int from = lines.size();
        text(m, "§8┌ §7" + clean(m.replyAuthor) + "§8: §7" + m.replyText.replace("§f", "§7"), 1);
        // Discord shows one line of it.
        while (lines.size() > from + 1) lines.remove(lines.size() - 1);
    }

    private int width(String style, char c) throws Exception {
        String key = (style.contains("§l") ? "§l" : "") + c;
        Integer w = widths.get(key);
        if (w == null) widths.put(key, w = game.width(key));
        return w;
    }

    private void text(Message m, String text, int most) throws Exception {
        List<Piece> pieces = new ArrayList<Piece>();
        String color = "§f", format = "";
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                char k = text.charAt(++i);
                if (k == '#' && i + 6 < text.length()) { color = game.color(Integer.parseInt(text.substring(i + 1, i + 7), 16)); format = ""; i += 6; }
                else if ("klmno".indexOf(k) >= 0) format += "§" + k;
                else { color = "§" + k; format = ""; }
                continue;
            }
            Piece p = new Piece();
            p.c = c;
            p.style = color + format;
            if (c >= EMOJI && c < LINK) {
                int n = c - EMOJI;
                if (n >= m.emoji.length) continue;
                p.media = m.emoji[n]; p.name = m.emojiNames[n];
                p.width = 3 * width("", ' ');
            } else if (c < EMOJI || c > END) p.width = c == '\n' ? 0 : width(p.style, c);
            pieces.add(p);
        }
        int from = 0;
        Open open = null;
        while (from < pieces.size() || from == 0) {
            int to = from, x = 0, space = -1;
            while (to < pieces.size() && pieces.get(to).c != '\n' && x + pieces.get(to).width <= max) {
                if (pieces.get(to).c == ' ' && x > 0) space = to;
                x += pieces.get(to++).width;
            }
            boolean end = to == pieces.size() || pieces.get(to).c == '\n';
            if (!end && space > from && most == 0) to = space;
            open = put(m, pieces, from, Math.max(to, end ? to : from + 1), open);
            if (to == pieces.size() || most > 0) break;
            from = Math.max(to, from + (end ? 0 : 1));
            if (from < pieces.size() && (pieces.get(from).c == '\n' || pieces.get(from).c == ' ')) from++;
            if (from == pieces.size()) break;
        }
    }

    /** A part that is not at its end yet. */
    private static final class Open { int kind; String url; double x; boolean[] open; Open outer; }

    private Open put(Message m, List<Piece> pieces, int from, int to, Open open) throws Exception {
        Line line = new Line();
        StringBuilder s = new StringBuilder();
        String style = "";
        double x = 0;
        for (Open o = open; o != null; o = o.outer) o.x = 0;
        for (int i = from; i < to; i++) {
            Piece p = pieces.get(i);
            if (p.media != 0 || p.name != null) {
                Mark k = mark(line, Mark.EMOJI, x + 1, p.width - 2);
                k.media = p.media; k.name = p.name;
                s.append("§r   ");
                style = "§r";
            } else if (p.c >= LINK && p.c <= END) {
                if (p.c == END) { if (open != null) { close(line, open, x); open = open.outer; } }
                else {
                    Open o = new Open();
                    o.kind = p.c == SPOILER ? Mark.SPOILER : p.c == MENTION ? Mark.MENTION : Mark.LINK;
                    if (o.kind == Mark.LINK && p.c - LINK < m.links.length) o.url = m.links[p.c - LINK];
                    o.x = x; o.outer = open; o.open = new boolean[1];
                    open = o;
                }
            } else {
                if (!p.style.equals(style)) { s.append(p.style); style = p.style; }
                s.append(p.c);
            }
            x += p.width;
        }
        for (Open o = open; o != null; o = o.outer) close(line, o, x);
        line.text = s.length() == 0 ? " " : s.toString();
        lines.add(line);
        return open;
    }

    private static void close(Line line, Open o, double x) {
        if (x <= o.x) return;
        Mark k = mark(line, o.kind, o.x, x - o.x);
        k.url = o.url; k.open = o.open;
    }

    private static Mark mark(Line line, int kind, double x, double width) {
        Mark k = new Mark();
        k.kind = kind; k.x = x; k.width = width; k.height = ROW;
        line.marks.add(k);
        return k;
    }

    private void bigEmoji(Message m) {
        int first = rows((BIG_EMOJI + ROW) / ROW);
        double x = 2;
        for (int i = 0; i < m.body.length(); i++) {
            char c = m.body.charAt(i);
            if (c == '§') { i++; continue; }
            int n = c - EMOJI;
            if (c < EMOJI || n >= m.emoji.length || x + BIG_EMOJI > max) continue;
            Mark k = picture(first, x, BIG_EMOJI, BIG_EMOJI);
            for (Mark each : shared(first, k)) { each.media = m.emoji[n]; each.name = m.emojiNames[n]; }
            x += BIG_EMOJI + GAP;
        }
    }

    private int rows(int n) {
        int first = lines.size();
        for (int i = 0; i < n; i++) { Line line = new Line(); line.text = " "; lines.add(line); }
        return first;
    }

    private Mark picture(int first, double x, double width, double height) {
        Mark top = null;
        for (int row = 0; row * ROW < height; row++) {
            Mark k = mark(lines.get(first + row), Mark.PICTURE, x, width);
            k.top = row; k.height = height;
            if (top == null) top = k;
        }
        return top;
    }

    /** The marks of the picture added last. */
    private List<Mark> shared(int first, Mark top) {
        List<Mark> out = new ArrayList<Mark>();
        for (int i = first; i < lines.size(); i++) for (Mark k : lines.get(i).marks) if (k.kind == Mark.PICTURE && k.x == top.x) out.add(k);
        return out;
    }

    private void files(Message m) throws Exception {
        List<Message.Attachment> pictures = new ArrayList<Message.Attachment>();
        for (Message.Attachment a : m.files) if (a.media != 0 && a.width > 0 && a.height > 0) pictures.add(a);
        // Several pictures stand side by side, as many as fit.
        int most = PICTURE_ROWS * ROW - 3;
        double height = pictures.size() > 1 ? most * 2 / 3 : most;
        for (int i = 0; i < pictures.size();) {
            double x = 2;
            int n = i;
            List<double[]> sizes = new ArrayList<double[]>();
            double tallest = 0;
            while (n < pictures.size()) {
                Message.Attachment a = pictures.get(n);
                double h = a.kind == Message.STICKER ? Math.min(height, 48) : height, scale = Math.min(1, Math.min(h / a.height, (double) (max - 4) / a.width));
                double w = Math.max(8, a.width * scale), t = Math.max(8, a.height * scale);
                if (n > i && x + w > max - 2) break;
                sizes.add(new double[] {x, w, t});
                x += w + GAP; tallest = Math.max(tallest, t); n++;
            }
            int first = rows((int) Math.ceil((tallest + 2) / ROW));
            for (int j = i; j < n; j++) {
                double[] s = sizes.get(j - i);
                Message.Attachment a = pictures.get(j);
                for (Mark k : shared(first, picture(first, s[0], s[1], s[2]))) { k.media = a.media; k.name = a.name; k.url = a.url; k.file = a; }
            }
            i = n;
        }
        for (Message.Attachment a : m.files) {
            if (pictures.contains(a)) continue;
            if (a.kind == Message.STICKER) { text(m, "§7[Стикер: " + clean(a.name) + "]", 1); continue; }
            String what = a.kind == Message.AUDIO ? "§8♪ " : a.kind == Message.VIDEO ? "§8► " : "§8■ ";
            int before = lines.size();
            text(m, what + "§9§n" + clean(a.name) + "§8 (" + size(a.size) + ")", 1);
            if (!a.url.isEmpty()) mark(lines.get(before), Mark.LINK, 0, max).url = a.url;
        }
    }

    static String size(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1 << 20) return (bytes >> 10) + " КБ";
        return (bytes * 10 >> 20) / 10.0 + " МБ";
    }
}
