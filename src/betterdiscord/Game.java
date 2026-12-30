package betterdiscord;

/** What the mod needs of the game; coordinates are those of the interface. All of it is called by the game's own thread. */
public interface Game {
    /** The connection to the server, null outside of one; another object for another connection. */
    Object connection() throws Exception;
    void send(byte[] data) throws Exception;

    /** Width of a text with formatting codes. */
    int width(String text) throws Exception;
    /** The code that stands for this colour in this version. */
    String color(int rgb);

    /** One line of chat that needs no wrapping; what `drawn` tells later names it by this number. */
    void line(int number, String text) throws Exception;
    /** The chat as it is drawn now, null while it is hidden. */
    Chat chat() throws Exception;

    int screenWidth();
    int screenHeight();
    double mouseX();
    double mouseY();
    boolean mouseDown();
    /** Turns of the wheel since the last call, up is positive. */
    double wheel();

    /** Opens the picture view, or closes it back to the chat. */
    void view(boolean open) throws Exception;
    boolean viewing() throws Exception;

    int upload(int[] argb, int width, int height, boolean smooth) throws Exception;
    void free(int texture);
    void begin() throws Exception;
    void fill(double x, double y, double w, double h, int argb);
    void picture(int texture, double x, double y, double w, double h, double u0, double v0, double u1, double v1, double alpha);
    void text(String text, double x, double y) throws Exception;
    void end();

    final class Chat {
        /** The chat is open for writing: it can be clicked. */
        public boolean open;
        /** The number of the line on each row, the lowest row first; 0 for lines of others. */
        public int[] numbers;
        public double[] alpha;
        /** Left end and the lower end of the lowest row. */
        public double x, bottom;
        public double scale;
        /** Width in units of the text. */
        public int width;
        public int rowHeight = 9;
    }
}
