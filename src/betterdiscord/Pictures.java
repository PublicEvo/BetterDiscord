package betterdiscord;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

/** The pictures from the server: asked for when they are first seen, read on a thread of their own, forgotten when many newer ones came. */
final class Pictures {
    /** Pictures of pixels all together; four bytes each. */
    private static final long MOST_PIXELS = 32L << 20;
    /** What was on the screen this lately stays, up to twice as many: the chat comes back once a picture is no longer looked at. */
    private static final long RECENT = 60000000000L;
    private static final int MOST_FRAMES = 120;

    static final class Picture {
        int width, height;
        int[] textures;
        int[] millis;
        int length;
        long pixels, used = System.nanoTime();
        int texture() {
            used = System.nanoTime();
            if (textures.length == 1) return textures[0];
            long t = System.nanoTime() / 1000000 % length;
            int i = 0;
            while (i < millis.length - 1 && t >= millis[i]) t -= millis[i++];
            return textures[i];
        }
    }
    private static final class Read { String key; int width, height; List<int[]> frames = new ArrayList<int[]>(); List<Integer> millis = new ArrayList<Integer>(); }
    private static final class Raw { String key; int generation; byte[] bytes; boolean large; }

    private final Game game;
    /** The one used last is the last. */
    private final LinkedHashMap<String, Picture> pictures = new LinkedHashMap<String, Picture>(16, .75f, true);
    private final Map<String, Boolean> asked = new HashMap<String, Boolean>();
    private final Queue<Read> ready = new ConcurrentLinkedQueue<Read>();
    private final LinkedBlockingQueue<Raw> raw = new LinkedBlockingQueue<Raw>();
    private Thread reader;
    private byte[] part;
    private long pixels;

    Pictures(Game game) { this.game = game; }

    private static String key(int kind, long id) { return kind + ":" + id; }

    /** Another connection: what was asked for on the last one does not come any more. */
    void connected() { asked.clear(); part = null; }

    /** Null while it is on its way; `missing` tells whether it never comes. */
    Picture get(boolean large, long id) throws Exception {
        if (id == 0) return null;
        String key = key(large ? 2 : 1, id);
        Picture p = pictures.get(key);
        if (p == null && !asked.containsKey(key)) {
            asked.put(key, false);
            byte[] ask = new byte[9];
            ask[0] = (byte) (large ? 2 : 1);
            for (int i = 0; i < 8; i++) ask[1 + i] = (byte) (id >>> 56 - 8 * i);
            game.send(ask);
        }
        return p;
    }
    boolean missing(boolean large, long id) { return id == 0 || Boolean.TRUE.equals(asked.get(key(large ? 2 : 1, id))); }

    void absent(int kind, long id) { asked.put(key(kind, id), true); }

    void part(int kind, long id, int size, int at, java.io.DataInputStream in) throws Exception {
        if (size <= 0 || size > 8 << 20 || at < 0 || at > size) return;
        if (at == 0) part = new byte[size];
        if (part == null || part.length != size) return;
        int n = Math.min(in.available(), size - at);
        in.readFully(part, at, n);
        if (at + n < size) return;
        Raw r = new Raw();
        r.key = key(kind, id); r.bytes = part; r.large = kind == 2;
        part = null;
        raw.add(r);
        if (reader == null) {
            reader = new Thread("BetterDiscord pictures") { @Override public void run() { work(); } };
            reader.setDaemon(true);
            reader.start();
        }
    }

    private void work() {
        while (true) {
            Raw r;
            try { r = raw.take(); } catch (InterruptedException e) { return; }
            Read out = new Read();
            try { read(r, out); } catch (Throwable e) { out.frames.clear(); }
            out.key = r.key;
            ready.add(out);
        }
    }

    private static void read(Raw r, Read out) throws Exception {
        int w = r.large ? 1600 : 480, h = r.large ? 900 : 270;
        byte[] b = r.bytes;
        if (b.length > 3 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F') { gif(b, w, h, r.large ? 6 << 20 : 3 << 20, out); return; }
        // A size the picture only claims to have would fill the memory.
        ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(b));
        Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
        if (!readers.hasNext()) return;
        ImageReader reader = readers.next();
        reader.setInput(in);
        if ((long) reader.getWidth(0) * reader.getHeight(0) > 20000000) return;
        frame(reader.read(0), w, h, out);
        reader.dispose();
    }

    private static void frame(BufferedImage image, int w, int h, Read out) {
        double scale = Math.min(1, Math.min((double) w / image.getWidth(), (double) h / image.getHeight()));
        out.width = Math.max(1, (int) (image.getWidth() * scale));
        out.height = Math.max(1, (int) (image.getHeight() * scale));
        BufferedImage to = new BufferedImage(out.width, out.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = to.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, out.width, out.height, null);
        g.dispose();
        out.frames.add(to.getRGB(0, 0, out.width, out.height, null, 0, out.width));
    }

    private static void gif(byte[] b, int w, int h, int pixels, Read out) throws Exception {
        ImageReader reader = ImageIO.getImageReadersByFormatName("gif").next();
        reader.setInput(ImageIO.createImageInputStream(new ByteArrayInputStream(b)));
        int width = (b[6] & 255) | (b[7] & 255) << 8, height = (b[8] & 255) | (b[9] & 255) << 8;
        if (width == 0 || height == 0 || (long) width * height > 4000000) return;
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        int frames = Math.min(MOST_FRAMES, reader.getNumImages(true));
        // A long one is shown smaller rather than shorter.
        double most = pixels / (double) frames, area = Math.min(1, Math.min((double) w / width, (double) h / height));
        area = area * area * width * height;
        if (area > most) { double less = Math.sqrt(most / area); w = Math.max(16, (int) (w * less)); h = Math.max(16, (int) (h * less)); }
        for (int i = 0; i < frames; i++) {
            BufferedImage image = reader.read(i);
            int x = 0, y = 0, delay = 10;
            String after = "";
            Node tree = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
            for (Node n = tree.getFirstChild(); n != null; n = n.getNextSibling()) {
                NamedNodeMap a = n.getAttributes();
                if (n.getNodeName().equals("ImageDescriptor")) { x = number(a, "imageLeftPosition"); y = number(a, "imageTopPosition"); }
                else if (n.getNodeName().equals("GraphicControlExtension")) { delay = number(a, "delayTime"); after = a.getNamedItem("disposalMethod").getNodeValue(); }
            }
            BufferedImage before = null;
            if (after.equals("restoreToPrevious")) { before = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB); before.setData(canvas.getData()); }
            Graphics2D g = canvas.createGraphics();
            g.drawImage(image, x, y, null);
            frame(canvas, w, h, out);
            out.millis.add(delay <= 1 ? 100 : delay * 10);
            if (after.equals("restoreToBackgroundColor")) { g.setComposite(java.awt.AlphaComposite.Clear); g.fillRect(x, y, image.getWidth(), image.getHeight()); }
            g.dispose();
            if (before != null) canvas = before;
        }
        reader.dispose();
    }

    private static int number(NamedNodeMap a, String name) { return Integer.parseInt(a.getNamedItem(name).getNodeValue()); }

    /** Hands what was read to the graphics card. */
    void tick() throws Exception {
        for (Read r; (r = ready.poll()) != null;) {
            if (r.frames.isEmpty()) { asked.put(r.key, true); continue; }
            Picture p = new Picture();
            p.width = r.width; p.height = r.height;
            p.textures = new int[r.frames.size()];
            p.millis = new int[p.textures.length];
            for (int i = 0; i < p.textures.length; i++) {
                p.textures[i] = game.upload(r.frames.get(i), r.width, r.height, true);
                if (p.textures.length > 1) p.length += p.millis[i] = r.millis.get(i);
            }
            p.pixels = (long) r.width * r.height * p.textures.length;
            pixels += p.pixels;
            pictures.put(r.key, p);
            for (Iterator<Map.Entry<String, Picture>> all = pictures.entrySet().iterator(); pixels > MOST_PIXELS && pictures.size() > 1;) {
                Map.Entry<String, Picture> old = all.next();
                if (old.getValue() == p || pixels < 2 * MOST_PIXELS && System.nanoTime() - old.getValue().used < RECENT) break;
                for (int t : old.getValue().textures) game.free(t);
                pixels -= old.getValue().pixels;
                asked.remove(old.getKey());
                all.remove();
            }
            return;  // one per frame
        }
    }
}
