package betterdiscord.fabric;

final class Colors {
    /** The code of the chat colour that is nearest to this one. */
    static String near(int rgb) {
        String best = "§f";
        double least = Double.MAX_VALUE;
        for (int i = 2; i < 16; i++) {
            int high = i > 7 ? 85 : 0, r = i == 6 ? 255 : high + (i >> 2 & 1) * 170, g = high + (i >> 1 & 1) * 170, b = high + (i & 1) * 170;
            double dr = r - (rgb >> 16 & 255), dg = g - (rgb >> 8 & 255), db = b - (rgb & 255), d = dr * dr * .3 + dg * dg * .59 + db * db * .11;
            if (d < least) { least = d; best = "§" + Integer.toHexString(i); }
        }
        return best;
    }
}
