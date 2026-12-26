package com.statify.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import static android.opengl.EGL14.*;
import static android.opengl.GLES20.*;

/** Worker-thread GLES context. Cache the resulting layers, animate the foreground on Canvas. */
final class SpaceRenderer implements AutoCloseable {
    private EGLDisplay display = EGL_NO_DISPLAY;
    private EGLContext context = EGL_NO_CONTEXT;
    private EGLSurface surface = EGL_NO_SURFACE;
    private final int width, height;
    private int program;
    private final ByteBuffer pixels;
    private final FloatBuffer vertices = ByteBuffer.allocateDirect(24)
            .order(ByteOrder.nativeOrder()).asFloatBuffer();

    SpaceRenderer(Context app, int width, int height) throws IOException {
        this.width = width;
        this.height = height;
        pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder());
        vertices.put(new float[]{-1,-1, 3,-1, -1,3}).position(0);
        try (InputStream source = app.getAssets().open("universe.frag")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] temp = new byte[4096];
            for (int n; (n = source.read(temp)) != -1;) bytes.write(temp, 0, n);
            start(bytes.toString("UTF-8"));
        } catch (IOException | RuntimeException | OutOfMemoryError failure) {
            close();
            throw failure;
        }
    }

    private static void require(boolean ok) {
        if (!ok) throw new IllegalStateException("Sky renderer unavailable");
    }

    private void attach(int type, String code) {
        int shader = glCreateShader(type);
        glShaderSource(shader, code);
        glCompileShader(shader);
        int[] ok = new int[1];
        glGetShaderiv(shader, GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new IllegalStateException(glGetShaderInfoLog(shader));
        glAttachShader(program, shader);
        glDeleteShader(shader);
    }

    private void start(String fragment) {
        display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
        require(display != EGL_NO_DISPLAY && eglInitialize(display, null, 0, null, 0));
        EGLConfig[] configs = new EGLConfig[1];
        int[] count = new int[1];
        require(eglChooseConfig(display, new int[]{EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,
                EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT, EGL_RED_SIZE,8, EGL_GREEN_SIZE,8,
                EGL_BLUE_SIZE,8, EGL_ALPHA_SIZE,8, EGL_NONE}, 0, configs, 0, 1, count, 0) && count[0] > 0);
        context = eglCreateContext(display, configs[0], EGL_NO_CONTEXT,
                new int[]{EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE}, 0);
        require(context != EGL_NO_CONTEXT);
        surface = eglCreatePbufferSurface(display, configs[0],
                new int[]{EGL_WIDTH,width,EGL_HEIGHT,height,EGL_NONE}, 0);
        require(surface != EGL_NO_SURFACE && eglMakeCurrent(display, surface, surface, context));
        program = glCreateProgram();
        attach(GL_VERTEX_SHADER, "attribute vec2 pos;void main(){gl_Position=vec4(pos,0.,1.);}");
        // Readback starts at the bottom, whereas Android bitmap rows start at the top.
        attach(GL_FRAGMENT_SHADER, fragment.replace("uR.y-gl_FragCoord.y", "gl_FragCoord.y"));
        glBindAttribLocation(program, 0, "pos");
        glLinkProgram(program);
        int[] ok = new int[1];
        glGetProgramiv(program, GL_LINK_STATUS, ok, 0);
        require(ok[0] == GL_TRUE);
        glUseProgram(program);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, vertices);
        glEnableVertexAttribArray(0);
        glViewport(0, 0, width, height);
        glUniform2f(loc("uR"), width, height);
    }

    private int loc(String name) { return glGetUniformLocation(program, name); }
    private void set(String key, float value) { glUniform1f(loc(key), value); }

    Bitmap draw(String id, SpaceScene scene, boolean morning, float progress, float near, float spin) {
        set("uT", 20f);
        set("uSpin",spin);
        // Mean synodic phase relative to the new moon on 6 January 2000 at 18:14 UTC.
        double cycle = (System.currentTimeMillis() - 947182440000L) / (29.530588853 * 86400000d);
        set("uPhase",(float)((cycle-Math.floor(cycle))*Math.PI*2));
        set("uMoon",scene.name.equals("moon") ? 1 : 0);
        set("uMorn", morning ? 1 : 0);
        set("uLimb", 1 - near);
        set("uNeb", (.95f - .63f * near) * (1 + near * (scene.kind == 5 ? .5f : scene.kind == 10 ? -.55f : -.88f)));
        set("uKind", scene.kind);
        glUniform3fv(loc("uA"), 1, scene.values, 0);
        glUniform3fv(loc("uB"), 1, scene.values, 3);
        glUniform3fv(loc("uN1"), 1, scene.values, 6);
        glUniform3fv(loc("uN2"), 1, scene.values, 9);
        glUniform4fv(loc("uP"), 1, scene.values, 12);
        set("uSeed", SpaceScene.seedOf(id));
        glUniform3f(loc("uFrom"), 306f, 556f / 844 * height * 390 / width, 11f);
        set("uMini", 1 - near);
        set("uClose", near);
        set("uSun", progress);
        glDrawArrays(GL_TRIANGLES, 0, 3);
        pixels.rewind();
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        require(glGetError() == GL_NO_ERROR);
        Bitmap image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        pixels.rewind();
        image.copyPixelsFromBuffer(pixels);
        return image;
    }

    @Override public void close() {
        if (display == EGL_NO_DISPLAY) return;
        eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface);
        if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context);
        eglTerminate(display);
        eglReleaseThread();
        display = EGL_NO_DISPLAY;
    }
}
