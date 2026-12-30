package betterdiscord.fabric;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import org.lwjgl.opengl.GL33;

/** Plain OpenGL onto the finished picture; every state it touches is put back, since the game keeps its own notes of them. */
final class Draw {
    private int program, vao, buffer, fbo, where, tint, textured;
    private final FloatBuffer corners = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private double width, height;

    private final int[] viewport = new int[4], mask = new int[4];
    private int oldProgram, oldVao, oldBuffer, oldUnit, oldTexture, oldSampler, oldDraw, oldRead, srcRgb, dstRgb, srcAlpha, dstAlpha, eqRgb, eqAlpha;
    private static final int[] SWITCHES = {GL33.GL_BLEND, GL33.GL_DEPTH_TEST, GL33.GL_CULL_FACE, GL33.GL_SCISSOR_TEST, GL33.GL_STENCIL_TEST, GL33.GL_FRAMEBUFFER_SRGB, GL33.GL_COLOR_LOGIC_OP};
    private final boolean[] switches = new boolean[SWITCHES.length];
    private final boolean samplers = org.lwjgl.opengl.GL.getCapabilities().glBindSampler != 0;

    private static int shader(int kind, String source) {
        int s = GL33.glCreateShader(kind);
        GL33.glShaderSource(s, source);
        GL33.glCompileShader(s);
        if (GL33.glGetShaderi(s, GL33.GL_COMPILE_STATUS) == 0) throw new IllegalStateException(GL33.glGetShaderInfoLog(s));
        return s;
    }

    private void make() {
        int v = shader(GL33.GL_VERTEX_SHADER, "#version 150\nin vec4 corner; uniform vec4 place; out vec2 uv;\nvoid main() { uv = corner.zw; gl_Position = vec4(corner.x * place.x - 1.0, 1.0 - corner.y * place.y, 0.0, 1.0); }");
        int f = shader(GL33.GL_FRAGMENT_SHADER, "#version 150\nin vec2 uv; uniform sampler2D picture; uniform vec4 tint; uniform float textured; out vec4 color;\nvoid main() { color = tint * mix(vec4(1.0), texture(picture, uv), textured); }");
        program = GL33.glCreateProgram();
        GL33.glAttachShader(program, v); GL33.glAttachShader(program, f);
        GL33.glBindAttribLocation(program, 0, "corner");
        GL33.glBindFragDataLocation(program, 0, "color");
        GL33.glLinkProgram(program);
        GL33.glDeleteShader(v); GL33.glDeleteShader(f);
        if (GL33.glGetProgrami(program, GL33.GL_LINK_STATUS) == 0) throw new IllegalStateException(GL33.glGetProgramInfoLog(program));
        where = GL33.glGetUniformLocation(program, "place"); tint = GL33.glGetUniformLocation(program, "tint"); textured = GL33.glGetUniformLocation(program, "textured");
        vao = GL33.glGenVertexArrays(); buffer = GL33.glGenBuffers(); fbo = GL33.glGenFramebuffers();
        GL33.glBindVertexArray(vao);
        GL33.glBindBuffer(GL33.GL_ARRAY_BUFFER, buffer);
        GL33.glBufferData(GL33.GL_ARRAY_BUFFER, 64L, GL33.GL_STREAM_DRAW);
        GL33.glEnableVertexAttribArray(0);
        GL33.glVertexAttribPointer(0, 4, GL33.GL_FLOAT, false, 16, 0L);
    }

    /** Onto this texture, `w` by `h` pixels, in units of which it is `width` by `height` large. */
    void begin(int texture, int w, int h, double width, double height) {
        this.width = width; this.height = height;
        oldProgram = GL33.glGetInteger(GL33.GL_CURRENT_PROGRAM); oldVao = GL33.glGetInteger(GL33.GL_VERTEX_ARRAY_BINDING); oldBuffer = GL33.glGetInteger(GL33.GL_ARRAY_BUFFER_BINDING);
        oldUnit = GL33.glGetInteger(GL33.GL_ACTIVE_TEXTURE);
        GL33.glActiveTexture(GL33.GL_TEXTURE0);
        oldTexture = GL33.glGetInteger(GL33.GL_TEXTURE_BINDING_2D);
        if (samplers) { oldSampler = GL33.glGetInteger(GL33.GL_SAMPLER_BINDING); GL33.glBindSampler(0, 0); }
        oldDraw = GL33.glGetInteger(GL33.GL_DRAW_FRAMEBUFFER_BINDING); oldRead = GL33.glGetInteger(GL33.GL_READ_FRAMEBUFFER_BINDING);
        GL33.glGetIntegerv(GL33.GL_VIEWPORT, viewport); GL33.glGetIntegerv(GL33.GL_COLOR_WRITEMASK, mask);
        srcRgb = GL33.glGetInteger(GL33.GL_BLEND_SRC_RGB); dstRgb = GL33.glGetInteger(GL33.GL_BLEND_DST_RGB); srcAlpha = GL33.glGetInteger(GL33.GL_BLEND_SRC_ALPHA); dstAlpha = GL33.glGetInteger(GL33.GL_BLEND_DST_ALPHA);
        eqRgb = GL33.glGetInteger(GL33.GL_BLEND_EQUATION_RGB); eqAlpha = GL33.glGetInteger(GL33.GL_BLEND_EQUATION_ALPHA);
        for (int i = 0; i < SWITCHES.length; i++) { switches[i] = GL33.glIsEnabled(SWITCHES[i]); if (switches[i]) GL33.glDisable(SWITCHES[i]); }
        if (program == 0) make();
        GL33.glBindFramebuffer(GL33.GL_FRAMEBUFFER, fbo);
        GL33.glFramebufferTexture2D(GL33.GL_FRAMEBUFFER, GL33.GL_COLOR_ATTACHMENT0, GL33.GL_TEXTURE_2D, texture, 0);
        GL33.glViewport(0, 0, w, h);
        GL33.glColorMask(true, true, true, false);
        GL33.glEnable(GL33.GL_BLEND);
        GL33.glBlendEquation(GL33.GL_FUNC_ADD);
        GL33.glBlendFunc(GL33.GL_SRC_ALPHA, GL33.GL_ONE_MINUS_SRC_ALPHA);
        GL33.glUseProgram(program);
        GL33.glBindVertexArray(vao);
        GL33.glBindBuffer(GL33.GL_ARRAY_BUFFER, buffer);
        GL33.glEnableVertexAttribArray(0);
        GL33.glUniform4f(where, (float) (2 / width), (float) (2 / height), 0, 0);
    }

    void end() {
        GL33.glFramebufferTexture2D(GL33.GL_FRAMEBUFFER, GL33.GL_COLOR_ATTACHMENT0, GL33.GL_TEXTURE_2D, 0, 0);
        GL33.glBindFramebuffer(GL33.GL_DRAW_FRAMEBUFFER, oldDraw); GL33.glBindFramebuffer(GL33.GL_READ_FRAMEBUFFER, oldRead);
        GL33.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        GL33.glColorMask(mask[0] != 0, mask[1] != 0, mask[2] != 0, mask[3] != 0);
        GL33.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha); GL33.glBlendEquationSeparate(eqRgb, eqAlpha);
        for (int i = 0; i < SWITCHES.length; i++) if (switches[i]) GL33.glEnable(SWITCHES[i]); else GL33.glDisable(SWITCHES[i]);
        GL33.glUseProgram(oldProgram); GL33.glBindVertexArray(oldVao); GL33.glBindBuffer(GL33.GL_ARRAY_BUFFER, oldBuffer);
        GL33.glBindTexture(GL33.GL_TEXTURE_2D, oldTexture);
        if (samplers) GL33.glBindSampler(0, oldSampler);
        GL33.glActiveTexture(oldUnit);
    }

    void quad(int texture, double x, double y, double w, double h, double u0, double v0, double u1, double v1, float r, float g, float b, float a) {
        float x0 = (float) x, y0 = (float) y, x1 = (float) (x + w), y1 = (float) (y + h);
        corners.clear();
        corners.put(x0).put(y0).put((float) u0).put((float) v0).put(x0).put(y1).put((float) u0).put((float) v1)
            .put(x1).put(y0).put((float) u1).put((float) v0).put(x1).put(y1).put((float) u1).put((float) v1).flip();
        GL33.glBufferSubData(GL33.GL_ARRAY_BUFFER, 0L, corners);
        GL33.glUniform4f(tint, r, g, b, a);
        GL33.glUniform1f(textured, texture == 0 ? 0 : 1);
        if (texture != 0) GL33.glBindTexture(GL33.GL_TEXTURE_2D, texture);
        GL33.glDrawArrays(GL33.GL_TRIANGLE_STRIP, 0, 4);
    }

    static int upload(int[] argb, int w, int h, boolean smooth) {
        ByteBuffer b = ByteBuffer.allocateDirect(argb.length * 4);
        for (int p : argb) b.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
        b.flip();
        int[] names = {GL33.GL_UNPACK_ROW_LENGTH, GL33.GL_UNPACK_SKIP_ROWS, GL33.GL_UNPACK_SKIP_PIXELS, GL33.GL_UNPACK_ALIGNMENT}, old = new int[4];
        for (int i = 0; i < 4; i++) { old[i] = GL33.glGetInteger(names[i]); GL33.glPixelStorei(names[i], i == 3 ? 4 : 0); }
        int unpack = GL33.glGetInteger(GL33.GL_PIXEL_UNPACK_BUFFER_BINDING), before = GL33.glGetInteger(GL33.GL_TEXTURE_BINDING_2D), t = GL33.glGenTextures(), filter = smooth ? GL33.GL_LINEAR : GL33.GL_NEAREST;
        GL33.glBindBuffer(GL33.GL_PIXEL_UNPACK_BUFFER, 0);
        GL33.glBindTexture(GL33.GL_TEXTURE_2D, t);
        GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_MIN_FILTER, filter); GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_MAG_FILTER, filter);
        GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_WRAP_S, GL33.GL_CLAMP_TO_EDGE); GL33.glTexParameteri(GL33.GL_TEXTURE_2D, GL33.GL_TEXTURE_WRAP_T, GL33.GL_CLAMP_TO_EDGE);
        GL33.glTexImage2D(GL33.GL_TEXTURE_2D, 0, GL33.GL_RGBA8, w, h, 0, GL33.GL_RGBA, GL33.GL_UNSIGNED_BYTE, b);
        GL33.glBindTexture(GL33.GL_TEXTURE_2D, before);
        GL33.glBindBuffer(GL33.GL_PIXEL_UNPACK_BUFFER, unpack);
        for (int i = 0; i < 4; i++) GL33.glPixelStorei(names[i], old[i]);
        return t;
    }
}
