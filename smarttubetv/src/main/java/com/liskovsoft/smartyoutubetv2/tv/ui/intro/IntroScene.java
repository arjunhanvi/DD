package com.liskovsoft.smartyoutubetv2.tv.ui.intro;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.Matrix;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * DDTube: the opening scene. A solid gold star turns in out of the dark, steps aside, and
 * the six extruded letters of the name swing round into place next to it; a light passes
 * over the finished lockup and the picture gives way to Home. Everything is real geometry
 * lit per pixel. Runs on {@link IntroView}'s own thread; one unit is the lockup's height.
 */
final class IntroScene {
    /** When the picture starts to give way to Home, and how long that takes (seconds). */
    static final float FADE_AT = 2.6f;
    static final float FADE_TIME = 0.4f;

    private static final int FLOATS_PER_VERTEX = 6;
    private static final int STRIDE = FLOATS_PER_VERTEX * 4;
    private static final float STAR_X = -0.6954f; // from tools/make_intro_assets.py
    private static final float STAR_Y = -0.015f;
    private static final float STAR_RADIUS = 0.30f;
    private static final float EYE = 4.2f;

    private static final String VERTEX =
            "uniform mat4 uProj; uniform mat4 uModel;"
            + "attribute vec3 aPos; attribute vec3 aNormal;"
            + "varying vec3 vPos; varying vec3 vNormal;"
            + "void main() {"
            + "  vec4 p = uModel * vec4(aPos, 1.0);"
            + "  vPos = p.xyz;"
            + "  vNormal = (uModel * vec4(aNormal, 0.0)).xyz;"
            + "  gl_Position = uProj * p;"
            + "}";
    private static final String FRAGMENT =
            "precision mediump float;"
            + "uniform vec3 uColor; uniform float uAmbient; uniform float uShow; uniform float uAlpha; uniform float uSweep;"
            + "varying vec3 vPos; varying vec3 vNormal;"
            + "void main() {"
            + "  vec3 n = normalize(vNormal);"
            + "  vec3 v = normalize(-vPos);"
            + "  vec3 l = normalize(vec3(-0.45, 0.65, 0.85));"
            + "  float diffuse = max(dot(n, l), 0.0);"
            + "  float shine = pow(max(dot(n, normalize(l + v)), 0.0), 40.0);"
            + "  float d = (vPos.x + vPos.y * 0.45 - uSweep) * 5.0;"
            + "  float glint = exp(-d * d) * max(n.z, 0.0);"
            + "  vec3 c = uColor * (uAmbient + (1.0 - uAmbient) * diffuse) + vec3(0.30 * shine + 0.55 * glint);"
            + "  gl_FragColor = vec4(min(c, vec3(1.0)) * uShow * uAlpha, uAlpha);"
            + "}";

    private final FloatBuffer mStar;
    private final FloatBuffer[] mLetters;
    private final float[] mLetterCenters;
    private final float[] mProj = new float[16];
    private final float[] mStage = new float[16];
    private final float[] mModel = new float[16];
    private int mProgram;
    private int mPosition;
    private int mNormal;

    IntroScene(Context context) throws IOException {
        mStar = createStar();
        ByteBuffer data = ByteBuffer.wrap(readAll(context)).order(ByteOrder.LITTLE_ENDIAN);
        int count = data.getShort();
        mLetters = new FloatBuffer[count];
        mLetterCenters = new float[count];
        for (int i = 0; i < count; i++) {
            mLetterCenters[i] = data.getShort() / 10000f;
            float[] vertices = new float[data.getShort() * FLOATS_PER_VERTEX];
            for (int k = 0; k < vertices.length; k++) {
                vertices[k] = data.getShort() / 10000f;
            }
            mLetters[i] = toBuffer(vertices);
        }
    }

    /** Called on the drawing thread once the GL context is current. */
    void prepare(int width, int height) {
        mProgram = GLES20.glCreateProgram();
        GLES20.glAttachShader(mProgram, compile(GLES20.GL_VERTEX_SHADER, VERTEX));
        GLES20.glAttachShader(mProgram, compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT));
        GLES20.glLinkProgram(mProgram);
        int[] status = new int[1];
        GLES20.glGetProgramiv(mProgram, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            throw new IllegalStateException("Intro program: " + GLES20.glGetProgramInfoLog(mProgram));
        }
        GLES20.glUseProgram(mProgram);
        mPosition = GLES20.glGetAttribLocation(mProgram, "aPos");
        mNormal = GLES20.glGetAttribLocation(mProgram, "aNormal");
        GLES20.glEnableVertexAttribArray(mPosition);
        GLES20.glEnableVertexAttribArray(mNormal);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glViewport(0, 0, width, height);
        Matrix.perspectiveM(mProj, 0, 30f, (float) width / Math.max(1, height), 0.5f, 30f);
    }

    /** @param t seconds since the first frame */
    void draw(float t) {
        float leave = ease((t - FADE_AT) / FADE_TIME);
        float alpha = 1f - leave;
        float present = 1f - clamp(leave * 1.8f); // the name is gone before Home is fully there
        GLES20.glClearColor(0f, 0f, 0f, alpha);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        uniform("uAlpha", alpha);
        uniform("uSweep", mix(-1.9f, 2.2f, clamp((t - 1.85f) / 0.7f)));
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(mProgram, "uProj"), 1, false, mProj, 0);

        // The whole lockup: seen a little from the side, it settles square to the viewer.
        float settle = ease((t - 0.9f) / 1.2f);
        Matrix.setIdentityM(mStage, 0);
        Matrix.translateM(mStage, 0, 0f, 0f, -EYE + 0.18f * clamp(t / FADE_AT) + 0.5f * leave);
        Matrix.rotateM(mStage, 0, mix(-24f, 0f, settle), 0f, 1f, 0f);
        Matrix.rotateM(mStage, 0, mix(9f, 0f, settle), 1f, 0f, 0f);

        float arrive = easeOut(t / 1.15f);
        float aside = ease((t - 0.95f) / 0.6f);
        System.arraycopy(mStage, 0, mModel, 0, 16);
        Matrix.translateM(mModel, 0, mix(0f, STAR_X, aside), STAR_Y, mix(-16f, 0f, arrive));
        Matrix.rotateM(mModel, 0, mix(-540f, 0f, arrive) - 180f * aside, 0f, 1f, 0f);
        float size = STAR_RADIUS * mix(1.7f, 1f, aside);
        Matrix.scaleM(mModel, 0, size, size, size);
        drawMesh(mStar, 1f, 0.80f, 0f, 0.42f, clamp(t / 0.35f) * present);

        for (int i = 0; i < mLetters.length; i++) {
            float in = easeOut((t - 1.15f - 0.075f * i) / 0.65f);
            if (in <= 0f) {
                continue;
            }
            float x = mLetterCenters[i];
            System.arraycopy(mStage, 0, mModel, 0, 16);
            Matrix.translateM(mModel, 0, x - 0.25f * (1f - in), 0f, -0.9f * (1f - in));
            Matrix.rotateM(mModel, 0, -110f * (1f - in), 0f, 1f, 0f);
            Matrix.translateM(mModel, 0, -x, 0f, 0f);
            drawMesh(mLetters[i], 1f, 1f, 1f, 0.45f, clamp(in * 1.4f) * present);
        }
    }

    private void drawMesh(FloatBuffer mesh, float r, float g, float b, float ambient, float show) {
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(mProgram, "uModel"), 1, false, mModel, 0);
        GLES20.glUniform3f(GLES20.glGetUniformLocation(mProgram, "uColor"), r, g, b);
        uniform("uAmbient", ambient);
        uniform("uShow", show);
        mesh.position(0);
        GLES20.glVertexAttribPointer(mPosition, 3, GLES20.GL_FLOAT, false, STRIDE, mesh);
        mesh.position(3);
        GLES20.glVertexAttribPointer(mNormal, 3, GLES20.GL_FLOAT, false, STRIDE, mesh);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.capacity() / FLOATS_PER_VERTEX);
    }

    private void uniform(String name, float value) {
        GLES20.glUniform1f(GLES20.glGetUniformLocation(mProgram, name), value);
    }

    /** The brand's star (inner radius 0.382) cut like a gem: ridges to a raised centre, front and back. */
    private static FloatBuffer createStar() {
        float[] x = new float[10];
        float[] y = new float[10];
        for (int i = 0; i < 10; i++) {
            double angle = Math.toRadians(90 + i * 36);
            double radius = i % 2 == 0 ? 1 : 0.382;
            x[i] = (float) (radius * Math.cos(angle));
            y[i] = (float) (radius * Math.sin(angle));
        }
        final float rim = 0.07f;
        final float peak = 0.24f;
        float[] out = new float[10 * 4 * 3 * FLOATS_PER_VERTEX];
        int at = 0;
        for (int i = 0; i < 10; i++) {
            int j = (i + 1) % 10;
            at = triangle(out, at, 0, 0, peak, x[i], y[i], rim, x[j], y[j], rim);
            at = triangle(out, at, 0, 0, -peak, x[j], y[j], -rim, x[i], y[i], -rim);
            at = triangle(out, at, x[i], y[i], rim, x[i], y[i], -rim, x[j], y[j], -rim);
            at = triangle(out, at, x[i], y[i], rim, x[j], y[j], -rim, x[j], y[j], rim);
        }
        return toBuffer(out);
    }

    /** Appends a counter-clockwise triangle with its own flat normal. */
    private static int triangle(float[] out, int at, float ax, float ay, float az,
                                float bx, float by, float bz, float cx, float cy, float cz) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float[] p = {ax, ay, az, bx, by, bz, cx, cy, cz};
        for (int i = 0; i < 3; i++) {
            out[at++] = p[i * 3];
            out[at++] = p[i * 3 + 1];
            out[at++] = p[i * 3 + 2];
            out[at++] = nx / length;
            out[at++] = ny / length;
            out[at++] = nz / length;
        }
        return at;
    }

    private static int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            throw new IllegalStateException("Intro shader: " + GLES20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    private static FloatBuffer toBuffer(float[] values) {
        FloatBuffer buffer = ByteBuffer.allocateDirect(values.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        buffer.put(values);
        return buffer;
    }

    private static byte[] readAll(Context context) throws IOException {
        try (InputStream in = context.getResources().openRawResource(R.raw.ddtube_wordmark_mesh)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(160 * 1024);
            byte[] chunk = new byte[16 * 1024];
            for (int read = in.read(chunk); read != -1; read = in.read(chunk)) {
                out.write(chunk, 0, read);
            }
            return out.toByteArray();
        }
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float mix(float from, float to, float k) {
        return from + (to - from) * k;
    }

    private static float ease(float v) {
        float k = clamp(v);
        return k * k * (3f - 2f * k);
    }

    private static float easeOut(float v) {
        float k = 1f - clamp(v);
        return 1f - k * k * k;
    }
}
