package org.lwjgl.opengl;
/** Signatures only; the game brings the real one. */
public class GL11 {
    public static final int GL_ALL_ATTRIB_BITS = 0xFFFFF, GL_LIGHTING = 0xB50, GL_DEPTH_TEST = 0xB71, GL_TEXTURE_2D = 0xDE1, GL_BLEND = 0xBE2, GL_ALPHA_TEST = 0xBC0, GL_QUADS = 7,
        GL_FOG = 0xB60, GL_CULL_FACE = 0xB44, GL_SCISSOR_TEST = 0xC11, GL_PROJECTION = 0x1701, GL_MODELVIEW = 0x1700, GL_SRC_ALPHA = 0x302, GL_ONE_MINUS_SRC_ALPHA = 0x303,
        GL_RGBA = 0x1908, GL_UNSIGNED_BYTE = 0x1401, GL_TEXTURE_MIN_FILTER = 0x2801, GL_TEXTURE_MAG_FILTER = 0x2800, GL_TEXTURE_WRAP_S = 0x2802, GL_TEXTURE_WRAP_T = 0x2803,
        GL_LINEAR = 0x2601, GL_NEAREST = 0x2600, GL_CLAMP = 0x2900, GL_TEXTURE_BINDING_2D = 0x8069, GL_UNPACK_ROW_LENGTH = 0xCF2, GL_UNPACK_SKIP_ROWS = 0xCF3, GL_UNPACK_SKIP_PIXELS = 0xCF4,
        GL_UNPACK_ALIGNMENT = 0xCF5, GL_SMOOTH = 0x1D01, GL_CLIENT_PIXEL_STORE_BIT = 1;
    public static void glPushAttrib(int a) {} public static void glPopAttrib() {} public static void glPushMatrix() {} public static void glPopMatrix() {}
    public static void glPushClientAttrib(int a) {} public static void glPopClientAttrib() {} public static void glPixelStorei(int a, int b) {}
    public static void glEnable(int a) {} public static void glDisable(int a) {} public static void glTranslatef(float x, float y, float z) {}
    public static void glMatrixMode(int a) {} public static void glLoadIdentity() {} public static void glOrtho(double l, double r, double b, double t, double n, double f) {}
    public static void glBlendFunc(int a, int b) {} public static int glGenTextures() { return 0; } public static void glDeleteTextures(int t) {}
    public static void glTexImage2D(int a, int b, int c, int d, int e, int f, int g, int h, java.nio.ByteBuffer i) {} public static void glTexParameteri(int a, int b, int c) {}
    public static int glGetInteger(int a) { return 0; }
    public static void glBindTexture(int a, int b) {} public static void glColor4f(float r, float g, float b, float a) {}
    public static void glBegin(int a) {} public static void glEnd() {} public static void glTexCoord2f(float u, float v) {} public static void glVertex3f(float x, float y, float z) {}
    public static void glTexCoord2d(double u, double v) {} public static void glVertex2d(double x, double y) {}
}
