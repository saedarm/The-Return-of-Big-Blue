package com.saedarm.bigblue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.loaders.gltf.GLTFLoader;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRTextureAttribute;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Everything visual that is built in code: cartoon sprites (Pixmap painter with a
 * thick outline pass, Smash-style flat colours), photo faces, and the 3D house.
 */
public class Art implements Disposable {
    // ------------------------------------------------------------ sprite keys
    public static final String[] CHAR_KEYS = {"sam", "jack", "juice", "molly"};
    public static final Color[] CHAR_COLORS = {
            new Color(0.25f, 0.45f, 0.95f, 1), new Color(0.3f, 0.75f, 0.35f, 1),
            new Color(0.15f, 0.75f, 0.75f, 1), new Color(0.95f, 0.35f, 0.4f, 1)};
    public static final Color[] PERK_COLORS = {
            new Color(0.55f, 0.35f, 0.85f, 1), new Color(0.9f, 0.75f, 0.35f, 1), new Color(0.35f, 0.8f, 0.35f, 1),
            new Color(0.35f, 0.22f, 0.12f, 1), new Color(0.9f, 0.45f, 0.15f, 1)};
    public static final Color[] WEAPON_COLORS = {
            new Color(0.7f, 0.45f, 0.2f, 1), new Color(1f, 0.55f, 0.1f, 1), new Color(0.2f, 0.6f, 1f, 1),
            new Color(0.6f, 0.2f, 0.8f, 1), new Color(0.9f, 0.85f, 0.2f, 1), new Color(0.6f, 0.45f, 0.3f, 1),
            new Color(0.85f, 0.55f, 0.25f, 1), new Color(0.3f, 0.95f, 1f, 1), new Color(1f, 0.4f, 0.8f, 1)};
    public static final Color[] PU_COLORS = {
            new Color(0.2f, 0.45f, 0.9f, 1), new Color(0.85f, 0.3f, 0.3f, 1), new Color(0.15f, 0.15f, 0.15f, 1),
            new Color(0.95f, 0.6f, 0.15f, 1), new Color(0.95f, 0.5f, 0.1f, 1)};
    public static final Color[] STASH_COLORS = {new Color(1f, 0.35f, 0.6f, 1), new Color(0.3f, 0.8f, 0.3f, 1), new Color(0.85f, 0.65f, 0.35f, 1)};

    final HashMap<String, Texture> tex = new HashMap<>();
    final HashMap<String, TextureRegion> regions = new HashMap<>();
    public final Texture[] faces = new Texture[6]; // sam jack juice molly gary bigblue
    public final boolean[] facePhoto = new boolean[6];
    public static final String[] FACE_KEYS = {"sam", "jack", "juice", "molly", "gary", "bigblue"};
    Pixmap[] facePix = new Pixmap[6];
    public Texture white;

    public Art() {
        Pixmap w = new Pixmap(4, 4, Pixmap.Format.RGBA8888);
        w.setColor(Color.WHITE); w.fill();
        white = new Texture(w);
        w.dispose();
        for (int i = 0; i < 6; i++) loadFace(i);
        build();
    }

    // ============================================================ faces
    void loadFace(int i) {
        String k = FACE_KEYS[i];
        Pixmap src = null;
        for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
            FileHandle[] tries = {Gdx.files.local("faces/" + k + ext), Gdx.files.local("assets/faces/" + k + ext), Gdx.files.internal("faces/" + k + ext)};
            for (FileHandle f : tries) {
                try {
                    if (f.exists()) { src = new Pixmap(f); break; }
                } catch (Exception ignored) {}
            }
            if (src != null) break;
        }
        int S = 192;
        Pixmap out = new Pixmap(S, S, Pixmap.Format.RGBA8888);
        out.setBlending(Pixmap.Blending.None);
        out.setColor(0, 0, 0, 0); out.fill();
        if (src != null) {
            facePhoto[i] = true;
            int side = Math.min(src.getWidth(), src.getHeight());
            int sx = (src.getWidth() - side) / 2, sy = Math.max(0, (src.getHeight() - side) / 3);
            Pixmap sq = new Pixmap(S, S, Pixmap.Format.RGBA8888);
            sq.setFilter(Pixmap.Filter.BiLinear);
            sq.drawPixmap(src, sx, sy, side, side, 0, 0, S, S);
            float c = S / 2f, r = S / 2f - 6;
            for (int y = 0; y < S; y++)
                for (int x = 0; x < S; x++) {
                    float d = (float) Math.hypot(x + 0.5f - c, y + 0.5f - c);
                    if (d <= r) {
                        // posterize a touch so photos sit with the cartoon art
                        int px = sq.getPixel(x, y);
                        float rr = ((px >>> 24) & 255) / 255f, gg = ((px >>> 16) & 255) / 255f, bb = ((px >>> 8) & 255) / 255f;
                        rr = Math.round(rr * 10) / 10f; gg = Math.round(gg * 10) / 10f; bb = Math.round(bb * 10) / 10f;
                        float sat = 1.25f, l = (rr + gg + bb) / 3f;
                        rr = MathUtils.clamp(l + (rr - l) * sat, 0, 1); gg = MathUtils.clamp(l + (gg - l) * sat, 0, 1); bb = MathUtils.clamp(l + (bb - l) * sat, 0, 1);
                        out.drawPixel(x, y, Color.rgba8888(rr, gg, bb, 1));
                    } else if (d <= r + 6) out.drawPixel(x, y, Color.rgba8888(0.05f, 0.05f, 0.08f, 1));
                }
            sq.dispose();
            src.dispose();
        } else {
            P p = new P(out);
            cartoonFace(p, i, S);
            p.render();
        }
        facePix[i] = out;
        faces[i] = new Texture(out);
        faces[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    /** Placeholder face when no photo is in faces/. */
    void cartoonFace(P p, int i, int S) {
        float c = S / 2f;
        Color skin = i == 4 ? new Color(0.95f, 0.68f, 0.55f, 1) : i == 5 ? new Color(1f, 0.75f, 0.68f, 1) : new Color(0.98f, 0.82f, 0.68f, 1);
        Color hair = new Color[]{new Color(0.35f, 0.22f, 0.12f, 1), new Color(0.25f, 0.18f, 0.1f, 1), new Color(0.12f, 0.1f, 0.08f, 1),
                new Color(0.75f, 0.5f, 0.2f, 1), new Color(0.4f, 0.26f, 0.14f, 1), new Color(1f, 0.88f, 0.45f, 1)}[i];
        if (i == 5) { // teased-up blonde hair behind the head
            p.circle(c - 50, c - 40, 46, hair); p.circle(c + 50, c - 40, 46, hair); p.circle(c, c - 62, 52, hair);
            p.circle(c - 66, c + 10, 34, hair); p.circle(c + 66, c + 10, 34, hair);
        }
        p.circle(c, c + 4, c - (i == 5 ? 26 : 14), skin);
        if (i < 4) p.ellipse(c, c - 38, c - 20, 34, hair);
        if (i == 3) { p.ellipse(c - 62, c + 10, 18, 50, hair); p.ellipse(c + 62, c + 10, 18, 50, hair); }
        if (i == 4) { // beard + red trucker cap
            p.ellipse(c, c + 52, 58, 38, hair);
            p.ellipse(c, c - 46, 70, 34, new Color(0.85f, 0.12f, 0.12f, 1));
            p.rect(c - 10, c - 30, 92, 16, new Color(0.85f, 0.12f, 0.12f, 1));
        }
        p.detail(() -> {
            if (i == 5) { p.dot(c - 26, c - 6, 16, new Color(0.3f, 0.55f, 1f, 1)); p.dot(c + 26, c - 6, 16, new Color(0.3f, 0.55f, 1f, 1)); } // eyeshadow
            p.dot(c - 26, c, 13, Color.WHITE); p.dot(c + 26, c, 13, Color.WHITE);
            p.dot(c - 23, c + 2, 6, Color.BLACK); p.dot(c + 29, c + 2, 6, Color.BLACK);
            if (i == 5) { p.dot(c - 50, c + 24, 10, new Color(1f, 0.5f, 0.55f, 1)); p.dot(c + 50, c + 24, 10, new Color(1f, 0.5f, 0.55f, 1)); }
            p.arc(c, c + 34, 26, i == 5 ? new Color(0.9f, 0.05f, 0.15f, 1) : new Color(0.35f, 0.1f, 0.1f, 1));
            if (i == 4) p.dot(c, c + 16, 9, new Color(0.85f, 0.5f, 0.45f, 1)); // nose
            if (i == 5) for (int k = 0; k < 5; k++) p.dot(c - 60 + k * 30, c - 78 + (k % 2) * 10, 9, new Color(1f, 0.55f, 0.75f, 1)); // curlers
            if (i == 1) { p.rectRaw(c - 46, c - 6, 38, 6, Color.BLACK); p.rectRaw(c + 8, c - 6, 38, 6, Color.BLACK); }
        });
    }

    // ============================================================ painter
    /** Records shapes so the black outline of every shape is drawn under every fill: one clean silhouette. */
    static class P {
        final Pixmap px;
        final ArrayList<float[]> shapes = new ArrayList<>();
        final ArrayList<Runnable> details = new ArrayList<>();
        float outline = 7;

        P(Pixmap px) { this.px = px; }

        void circle(float x, float y, float r, Color c) { shapes.add(new float[]{0, x, y, r, r, c.r, c.g, c.b}); }
        void ellipse(float x, float y, float rx, float ry, Color c) { shapes.add(new float[]{0, x, y, rx, ry, c.r, c.g, c.b}); }
        void rect(float x, float y, float w, float h, Color c) { shapes.add(new float[]{1, x, y, w, h, c.r, c.g, c.b}); }
        void limb(float x0, float y0, float x1, float y1, float r, Color c) { shapes.add(new float[]{2, x0, y0, x1, y1, c.r, c.g, c.b, r}); }
        void detail(Runnable r) { details.add(r); }

        void dot(float x, float y, float r, Color c) { px.setColor(c); px.fillCircle(Math.round(x), Math.round(y), Math.round(r)); }
        void rectRaw(float x, float y, float w, float h, Color c) { px.setColor(c); px.fillRectangle(Math.round(x), Math.round(y), Math.round(w), Math.round(h)); }
        void line(float x0, float y0, float x1, float y1, float r, Color c) {
            px.setColor(c);
            int n = (int) Math.max(2, Math.hypot(x1 - x0, y1 - y0) / Math.max(1, r * 0.5f));
            for (int i = 0; i <= n; i++) { float t = i / (float) n; px.fillCircle(Math.round(x0 + (x1 - x0) * t), Math.round(y0 + (y1 - y0) * t), Math.round(r)); }
        }
        void arc(float x, float y, float r, Color c) { // smile
            px.setColor(c);
            for (int a = 20; a <= 160; a += 4) {
                float rad = a * MathUtils.degRad;
                px.fillCircle(Math.round(x + MathUtils.cos(rad) * r), Math.round(y + MathUtils.sin(rad) * r * 0.55f - r * 0.3f), 4);
            }
        }

        void render() {
            for (float[] s : shapes) draw(s, outline, true);
            for (float[] s : shapes) draw(s, 0, false);
            for (Runnable r : details) r.run();
        }

        void draw(float[] s, float grow, boolean black) {
            if (black) px.setColor(0.05f, 0.05f, 0.08f, 1);
            else px.setColor(s[5], s[6], s[7], 1);
            if (s[0] == 0) fillEllipse(s[1], s[2], s[3] + grow, s[4] + grow);
            else if (s[0] == 1) px.fillRectangle(Math.round(s[1] - grow), Math.round(s[2] - grow), Math.round(s[3] + grow * 2), Math.round(s[4] + grow * 2));
            else {
                float r = s[8] + grow;
                int n = (int) Math.max(2, Math.hypot(s[3] - s[1], s[4] - s[2]) / Math.max(1, r * 0.4f));
                for (int i = 0; i <= n; i++) { float t = i / (float) n; px.fillCircle(Math.round(s[1] + (s[3] - s[1]) * t), Math.round(s[2] + (s[4] - s[2]) * t), Math.round(r)); }
            }
            if (!black) { // soft top highlight for a toon-shaded look
                if (s[0] == 0 && s[3] > 14) {
                    px.setColor(Math.min(1, s[5] + 0.12f), Math.min(1, s[6] + 0.12f), Math.min(1, s[7] + 0.12f), 1);
                    fillEllipse(s[1] - s[3] * 0.25f, s[2] - s[4] * 0.3f, s[3] * 0.45f, s[4] * 0.35f);
                }
            }
        }

        void fillEllipse(float cx, float cy, float rx, float ry) {
            int y0 = (int) (cy - ry), y1 = (int) (cy + ry);
            for (int y = y0; y <= y1; y++) {
                float dy = (y + 0.5f - cy) / ry;
                if (dy * dy > 1) continue;
                float hw = rx * (float) Math.sqrt(1 - dy * dy);
                px.fillRectangle(Math.round(cx - hw), y, Math.max(1, Math.round(hw * 2)), 1);
            }
        }
    }

    static Color c(float r, float g, float b) { return new Color(r, g, b, 1); }

    Texture make(String key, int w, int h, java.util.function.Consumer<P> paint) {
        Pixmap px = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        px.setBlending(Pixmap.Blending.SourceOver);
        px.setColor(0, 0, 0, 0); px.fill();
        P p = new P(px);
        paint.accept(p);
        p.render();
        Texture t = new Texture(px, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        px.dispose();
        tex.put(key, t);
        regions.put(key, new TextureRegion(t));
        return t;
    }

    public TextureRegion region(String key) { return regions.get(key); }

    /** paste a face pixmap into a sprite's head circle */
    void faceInto(P p, int faceIdx, float cx, float cy, float r) {
        Pixmap f = facePix[faceIdx];
        p.detail(() -> {
            p.px.setFilter(Pixmap.Filter.BiLinear);
            p.px.drawPixmap(f, 0, 0, f.getWidth(), f.getHeight(), Math.round(cx - r), Math.round(cy - r), Math.round(r * 2), Math.round(r * 2));
        });
    }

    // ============================================================ sprites
    void build() {
        for (int f = 0; f < 2; f++) {
            final int fr = f;
            make("goon" + f, 256, 512, p -> { // one of Gary's cousins: flannel, jeans, trucker cap
                humanoid(p, fr, c(0.62f, 0.78f, 0.5f), c(0.78f, 0.15f, 0.15f), c(0.25f, 0.35f, 0.6f), -1, true);
                p.ellipse(128, 62, 70, 30, c(0.2f, 0.45f, 0.25f));
                p.rect(118, 66, 86, 14, c(0.2f, 0.45f, 0.25f));
                p.detail(() -> {
                    for (int y = 190; y < 350; y += 26) p.rectRaw(66, y, 124, 6, c(0.15f, 0.05f, 0.05f));
                    for (int x = 74; x < 186; x += 26) p.rectRaw(x, 186, 6, 160, c(0.15f, 0.05f, 0.05f));
                    p.rectRaw(98, 52, 60, 14, Color.WHITE);
                });
            });
            make("grabber" + f, 256, 512, p -> {
                humanoid(p, fr, c(0.7f, 0.7f, 0.72f), c(0.12f, 0.12f, 0.14f), c(0.2f, 0.2f, 0.25f), -1, false);
                p.ellipse(200, 300, 46, 60, c(0.75f, 0.65f, 0.45f)); // loot sack
                p.detail(() -> {
                    for (int y = 190; y < 330; y += 28) p.rectRaw(70, y, 116, 12, Color.WHITE); // burglar stripes
                    p.rectRaw(84, 98, 88, 26, Color.BLACK); // mask
                    p.dot(108, 110, 9, Color.WHITE); p.dot(148, 110, 9, Color.WHITE);
                    p.dot(110, 111, 4, Color.BLACK); p.dot(150, 111, 4, Color.BLACK);
                });
            });
            make("sugar" + f, 256, 512, p -> {
                float bob = fr * 8;
                p.limb(108, 400, 90 - fr * 18, 500, 14, c(0.95f, 0.4f, 0.7f));
                p.limb(148, 400, 166 + fr * 18, 500, 14, c(0.95f, 0.4f, 0.7f));
                p.ellipse(128, 340 + bob, 62, 72, c(1f, 0.55f, 0.8f));
                p.limb(80, 320, 30, 250 - fr * 30, 13, c(1f, 0.55f, 0.8f));
                p.limb(176, 320, 226, 250 + fr * 30, 13, c(1f, 0.55f, 0.8f));
                p.circle(128, 232 + bob, 64, c(1f, 0.85f, 0.75f));
                p.rect(118, 140 + bob, 20, 30, c(0.6f, 0.95f, 0.95f));
                p.circle(128, 132 + bob, 22, c(1f, 0.95f, 0.3f));
                p.detail(() -> {
                    for (int k = 0; k < 2; k++) {
                        float ex = 102 + k * 52, ey = 228 + bob;
                        p.dot(ex, ey, 18, Color.WHITE);
                        for (int r = 14; r > 2; r -= 5) { p.dot(ex, ey, r, k == 0 ? c(0.9f, 0.1f, 0.5f) : c(0.1f, 0.6f, 0.9f)); p.dot(ex, ey, r - 2, Color.WHITE); }
                    }
                    p.arc(128, 270 + bob, 26, c(0.6f, 0.05f, 0.2f));
                    for (int k = 0; k < 6; k++) p.dot(90 + k * 15, 330 + bob + (k % 2) * 14, 5, k % 2 == 0 ? Color.YELLOW : Color.CYAN);
                });
            });
            make("brute" + f, 320, 512, p -> {
                Color blue = c(0.25f, 0.35f, 0.9f);
                p.limb(120, 400, 108 - fr * 14, 500, 26, c(0.15f, 0.2f, 0.55f));
                p.limb(200, 400, 212 + fr * 14, 500, 26, c(0.15f, 0.2f, 0.55f));
                p.ellipse(160, 300, 130, 130, blue);
                p.limb(50, 260, 20, 380 - fr * 20, 30, blue);
                p.limb(270, 260, 300, 380 + fr * 20, 30, blue);
                p.circle(160, 140, 56, c(0.35f, 0.45f, 0.95f));
                p.circle(160, 88, 14, c(0.2f, 0.6f, 0.2f)); // berry stem
                p.detail(() -> {
                    p.rectRaw(118, 118, 34, 10, Color.BLACK); p.rectRaw(168, 118, 34, 10, Color.BLACK);
                    p.dot(135, 142, 8, Color.WHITE); p.dot(185, 142, 8, Color.WHITE);
                    p.rectRaw(130, 175, 60, 12, c(0.1f, 0.1f, 0.3f));
                    for (int k = 0; k < 7; k++) p.dot(90 + (k * 37) % 150, 250 + (k * 53) % 120, 6, c(0.5f, 0.6f, 1f));
                });
            });
            make("gary" + f, 320, 512, p -> { // Big Blue's husband: overalls, tank top, beer belly
                float sw = fr == 0 ? 1 : -1;
                Color skin = c(0.95f, 0.68f, 0.55f), denim = c(0.22f, 0.36f, 0.62f), tank = c(0.96f, 0.96f, 0.92f);
                p.limb(130, 380, 118 - 20 * sw, 488, 26, denim);
                p.limb(190, 380, 202 + 20 * sw, 488, 26, denim);
                p.ellipse(118 - 20 * sw, 494, 32, 13, c(0.3f, 0.2f, 0.1f));
                p.ellipse(202 + 20 * sw, 494, 32, 13, c(0.3f, 0.2f, 0.1f));
                p.limb(70, 220, 46, 340 + 12 * sw, 24, skin); p.circle(46, 346 + 12 * sw, 24, skin);
                p.limb(250, 220, 274, 340 - 12 * sw, 24, skin); p.circle(274, 346 - 12 * sw, 24, skin);
                p.ellipse(160, 290, 112, 120, tank);
                p.ellipse(160, 330, 104, 80, denim); // overall bib + belly
                p.rect(108, 210, 22, 110, denim); p.rect(190, 210, 22, 110, denim); // straps
                p.rect(146, 160, 28, 24, skin);
                p.circle(160, 110, 66, skin);
                faceInto(p, 4, 160, 110, 60);
                p.detail(() -> {
                    p.dot(118, 300, 7, Color.YELLOW); p.dot(202, 300, 7, Color.YELLOW); // buckles
                    p.rectRaw(140, 330, 40, 30, c(0.18f, 0.3f, 0.55f)); // bib pocket
                    if (facePhoto[4]) { // cap over a photo face
                        p.px.setColor(c(0.85f, 0.12f, 0.12f));
                        p.px.fillRectangle(100, 40, 120, 34); p.px.fillRectangle(150, 66, 96, 12);
                    }
                });
            });
            make("bigblue" + f, 384, 512, p -> { // Big Blue: big lady, blue polka-dot dress, curlers
                float sw = fr == 0 ? 1 : -1;
                Color skin = c(1f, 0.75f, 0.68f), dress = c(0.16f, 0.36f, 0.92f), hair = c(1f, 0.88f, 0.45f);
                p.limb(160, 400, 150 - 18 * sw, 490, 30, skin);
                p.limb(224, 400, 234 + 18 * sw, 490, 30, skin);
                p.ellipse(150 - 18 * sw, 498, 34, 10, c(1f, 0.4f, 0.7f)); // flip-flops
                p.ellipse(234 + 18 * sw, 498, 34, 10, c(1f, 0.4f, 0.7f));
                p.limb(80, 230, 40, 360 - 22 * sw, 36, skin); p.circle(40, 366 - 22 * sw, 34, skin);
                p.limb(304, 230, 344, 360 + 22 * sw, 36, skin); p.circle(344, 366 + 22 * sw, 34, skin);
                p.ellipse(192, 300, 150, 140, dress);
                p.ellipse(192, 230, 110, 70, dress);
                p.circle(130, 78, 56, hair); p.circle(254, 78, 56, hair); p.circle(192, 50, 60, hair);
                p.circle(192, 118, 64, skin);
                faceInto(p, 5, 192, 118, 58);
                p.detail(() -> {
                    for (int k = 0; k < 14; k++) p.dot(90 + (k * 53) % 210, 210 + (k * 37) % 210, 10, Color.WHITE); // polka dots
                    p.rectRaw(120, 186, 144, 14, Color.WHITE); // collar
                    for (int k = 0; k < 5; k++) p.dot(110 + k * 40, 28 + (k % 2) * 12, 11, c(1f, 0.55f, 0.75f)); // curlers
                });
            });
            for (int ch = 0; ch < 4; ch++) {
                final int cc = ch;
                make(CHAR_KEYS[ch] + f, 256, 512, p -> character(p, cc, fr));
            }
            make("yuri" + f, 256, 160, p -> {
                Color fur = c(0.52f, 0.58f, 0.68f);
                p.ellipse(128, 100, 80, 36, fur);
                p.limb(70, 110, 60 - fr * 12, 150, 9, fur); p.limb(186, 110, 196 + fr * 12, 150, 9, fur);
                p.limb(206, 90, 246, 40 - fr * 12, 9, fur); // tail
                p.circle(56, 68, 34, fur);
                p.limb(34, 46, 30, 18, 8, fur); p.limb(74, 44, 82, 18, 8, fur); // ears
                p.detail(() -> {
                    p.dot(44, 64, 9, c(0.4f, 0.95f, 0.35f)); p.dot(68, 64, 9, c(0.4f, 0.95f, 0.35f));
                    p.rectRaw(42, 58, 4, 12, Color.BLACK); p.rectRaw(66, 58, 4, 12, Color.BLACK);
                    p.dot(56, 80, 4, c(0.95f, 0.5f, 0.6f));
                    p.line(20, 82, 46, 80, 1, Color.WHITE); p.line(66, 80, 92, 82, 1, Color.WHITE);
                });
            });
        }
        make("turret", 256, 256, p -> {
            p.rect(88, 170, 80, 70, c(0.45f, 0.48f, 0.55f));
            p.limb(128, 170, 128, 130, 14, c(0.3f, 0.3f, 0.35f));
            p.circle(128, 100, 58, c(0.85f, 0.88f, 0.95f));
            p.limb(128, 100, 220, 90, 14, c(0.3f, 0.3f, 0.35f));
            p.limb(128, 42, 128, 10, 5, c(0.3f, 0.3f, 0.35f));
            p.detail(() -> { p.rectRaw(88, 82, 80, 30, c(0.1f, 0.12f, 0.2f)); p.dot(108, 97, 9, Color.CYAN); p.dot(148, 97, 9, Color.CYAN); p.dot(128, 12, 8, Color.RED); });
        });
        make("loaf", 256, 160, p -> {
            p.ellipse(128, 90, 110, 56, c(0.82f, 0.55f, 0.25f));
            p.detail(() -> { for (int k = 0; k < 4; k++) p.line(60 + k * 40, 60, 80 + k * 40, 110, 4, c(0.95f, 0.85f, 0.6f)); });
        });
        make("potato", 128, 128, p -> p.ellipse(64, 64, 52, 40, c(0.65f, 0.48f, 0.3f)));
        make("turkey", 192, 160, p -> {
            p.ellipse(96, 90, 70, 52, c(0.78f, 0.45f, 0.18f));
            p.limb(40, 60, 16, 30, 10, c(0.95f, 0.9f, 0.8f)); p.limb(152, 60, 176, 30, 10, c(0.95f, 0.9f, 0.8f));
        });
        String[] puKeys = {"pu0", "pu1", "pu2", "pu3", "pu4"};
        for (int i = 0; i < 5; i++) {
            final int k = i;
            make(puKeys[i], 192, 192, p -> powerupIcon(p, k));
        }
        make("dot", 64, 64, p -> { p.outline = 0; p.circle(32, 32, 28, Color.WHITE); });
        make("star", 64, 64, p -> {
            p.outline = 0;
            p.detail(() -> { p.px.setColor(Color.WHITE); p.px.fillTriangle(32, 2, 40, 40, 24, 40); p.px.fillTriangle(2, 26, 62, 26, 32, 46); p.px.fillTriangle(32, 34, 10, 62, 54, 62); });
        });
        make("splinter", 64, 32, p -> { p.outline = 2; p.rect(4, 12, 56, 8, c(0.6f, 0.4f, 0.2f)); });
        make("ring", 128, 128, p -> {
            p.outline = 0;
            p.detail(() -> { p.px.setColor(Color.WHITE); p.px.fillCircle(64, 64, 60); p.px.setBlending(Pixmap.Blending.None); p.px.setColor(0, 0, 0, 0); p.px.fillCircle(64, 64, 48); p.px.setBlending(Pixmap.Blending.SourceOver); });
        });
        make("lego", 128, 128, p -> {
            Color[] cs = {Color.RED, Color.YELLOW, c(0.2f, 0.5f, 1), c(0.2f, 0.8f, 0.3f)};
            for (int k = 0; k < 9; k++) {
                float x = 14 + (k * 37) % 100, y = 14 + (k * 53) % 100;
                p.rect(x, y, 22, 14, cs[k % 4]);
            }
            p.outline = 3;
        });
        make("mousetrap", 128, 128, p -> {
            p.rect(14, 30, 100, 70, c(0.8f, 0.65f, 0.4f));
            p.detail(() -> { p.line(20, 40, 108, 40, 4, c(0.7f, 0.7f, 0.75f)); p.line(20, 40, 20, 90, 4, c(0.7f, 0.7f, 0.75f)); p.dot(64, 66, 14, Color.YELLOW); });
        });
        make("box", 256, 160, p -> {
            p.rect(14, 30, 228, 110, c(0.55f, 0.35f, 0.18f));
            p.detail(() -> {
                for (int k = 0; k < 4; k++) p.rectRaw(14, 30 + k * 28, 228, 4, c(0.35f, 0.2f, 0.1f));
                p.dot(128, 84, 34, c(0.15f, 0.35f, 0.95f));
                p.px.setColor(Color.WHITE);
                p.px.fillRectangle(116, 60, 26, 10); p.px.fillRectangle(134, 60, 10, 26); p.px.fillRectangle(122, 82, 16, 10); p.px.fillRectangle(122, 98, 12, 10);
            });
        });
    }

    void humanoid(P p, int fr, Color skin, Color shirt, Color pants, int face, boolean zombieArms) {
        float sw = fr == 0 ? 1 : -1;
        p.limb(110, 360, 100 - 22 * sw, 490, 20, pants);
        p.limb(146, 360, 156 + 22 * sw, 490, 20, pants);
        p.ellipse(100 - 22 * sw, 494, 26, 12, c(0.15f, 0.1f, 0.08f));
        p.ellipse(156 + 22 * sw, 494, 26, 12, c(0.15f, 0.1f, 0.08f));
        p.rect(78, 330, 100, 40, pants);
        p.ellipse(128, 270, 64, 90, shirt);
        if (zombieArms) {
            p.limb(80, 220, 26, 205 + 10 * sw, 17, shirt); p.circle(22, 205 + 10 * sw, 19, skin);
            p.limb(176, 220, 230, 215 - 10 * sw, 17, shirt); p.circle(234, 215 - 10 * sw, 19, skin);
        } else {
            p.limb(76, 220, 56, 330 + 12 * sw, 17, shirt); p.circle(56, 336 + 12 * sw, 19, skin);
            p.limb(180, 220, 200, 330 - 12 * sw, 17, shirt); p.circle(200, 336 - 12 * sw, 19, skin);
        }
        p.rect(112, 160, 32, 24, skin);
        p.circle(128, 110, 66, skin);
        if (face >= 0) faceInto(p, face, 128, 110, 60);
        else p.detail(() -> {
            p.dot(104, 102, 17, Color.WHITE); p.dot(152, 102, 17, Color.WHITE);
            p.dot(108 + 4 * sw, 106, 7, Color.BLACK); p.dot(156 + 4 * sw, 106, 7, Color.BLACK);
            p.arc(128, 150, 30, c(0.3f, 0.05f, 0.05f));
            p.rectRaw(92, 80, 26, 6, Color.BLACK); p.rectRaw(138, 80, 26, 6, Color.BLACK);
            p.rectRaw(116, 236, 24, 80, c(0.95f, 0.95f, 0.95f)); // polo placket
        });
    }

    void character(P p, int ch, int fr) {
        Color shirt = CHAR_COLORS[ch], pants = c(0.2f, 0.22f, 0.3f), skin = c(0.98f, 0.82f, 0.68f);
        if (ch == JUICE_I) { pants = shirt; }
        if (ch == MOLLY_I) pants = c(0.95f, 0.95f, 0.92f);
        if (ch == SAM_I) { p.rect(50, 200, 40, 110, c(0.6f, 0.62f, 0.68f)); p.circle(70, 196, 14, c(0.9f, 0.2f, 0.2f)); } // robot backpack
        humanoid(p, fr, skin, shirt, pants, ch, false);
        if (ch == JACK_I) {
            Color fur = c(0.52f, 0.58f, 0.68f);
            p.ellipse(196, 186, 40, 24, fur); p.circle(222, 166, 20, fur);
            p.limb(214, 150, 212, 136, 6, fur); p.limb(230, 150, 234, 136, 6, fur);
            p.detail(() -> { p.dot(216, 164, 5, c(0.4f, 0.95f, 0.35f)); p.dot(230, 164, 5, c(0.4f, 0.95f, 0.35f)); });
        }
        if (ch == JUICE_I) p.detail(() -> { p.line(96, 200, 110, 290, 4, c(0.2f, 0.2f, 0.2f)); p.line(160, 200, 146, 290, 4, c(0.2f, 0.2f, 0.2f)); p.dot(128, 296, 12, c(0.75f, 0.75f, 0.8f)); });
        if (ch == MOLLY_I) {
            p.ellipse(128, 300, 50, 70, c(1f, 0.97f, 0.9f)); // apron
            p.ellipse(200, 336, 28, 22, c(0.85f, 0.55f, 0.25f)); // loaf in hand
        }
        if (ch == SAM_I) p.detail(() -> { p.rectRaw(98, 250, 60, 40, c(0.12f, 0.12f, 0.18f)); p.dot(114, 268, 6, Color.CYAN); p.dot(142, 268, 6, Color.CYAN); });
    }

    static final int SAM_I = 0, JACK_I = 1, JUICE_I = 2, MOLLY_I = 3;

    void powerupIcon(P p, int k) {
        p.circle(96, 96, 80, PU_COLORS[k]);
        switch (k) {
            case 0: p.rect(46, 56, 100, 80, c(0.9f, 0.85f, 0.75f)); p.detail(() -> { p.rectRaw(46, 56, 100, 22, c(0.85f, 0.15f, 0.15f)); p.rectRaw(46, 78, 100, 10, c(0.1f, 0.3f, 0.8f)); }); break; // bulk box
            case 1: p.ellipse(96, 100, 70, 34, c(0.95f, 0.75f, 0.8f)); p.detail(() -> p.dot(70, 100, 16, c(1f, 0.9f, 0.95f))); break; // slipper
            case 2: p.rect(50, 60, 92, 70, c(0.95f, 0.85f, 0.2f)); p.detail(() -> { p.dot(70, 80, 10, Color.BLACK); p.rectRaw(90, 92, 40, 10, Color.BLACK); p.rectRaw(105, 77, 10, 40, Color.BLACK); }); break; // +$ tag
            case 3: p.rect(52, 52, 88, 100, c(0.2f, 0.2f, 0.22f)); p.detail(() -> { p.rectRaw(62, 66, 68, 40, c(0.4f, 0.4f, 0.45f)); p.dot(96, 128, 10, c(0.95f, 0.4f, 0.1f)); }); break; // air fryer
            case 4: p.rect(40, 84, 112, 26, c(0.8f, 0.6f, 0.35f)); p.rect(40, 118, 112, 26, c(0.8f, 0.6f, 0.35f)); p.limb(60, 50, 120, 60, 10, c(0.5f, 0.5f, 0.55f)); break; // planks + hammer
        }
    }

    // ============================================================ 3D house (PBR, textured)
    public final ArrayList<Model> models = new ArrayList<>();
    public final Array<ModelInstance> staticInst = new Array<>();
    public final HashMap<Integer, ModelInstance> doorInst = new HashMap<>();
    public final ArrayList<ModelInstance[]> planks = new ArrayList<>();
    public final ArrayList<ModelInstance> fixtureInst = new ArrayList<>();
    public ModelInstance boxInst;
    public final ArrayList<ModelInstance> stashInst = new ArrayList<>();
    public final float[] stashBaseY = {0.52f, 0.83f, 0.55f}, stashScale = {1.6f, 3.2f, 2.6f};
    public final ArrayList<ModelInstance> boxSpotMarks = new ArrayList<>();
    final HashMap<String, SceneAsset> assets = new HashMap<>();
    final HashMap<String, Texture> houseTex = new HashMap<>();
    /** x, y, z, r, g, b of each room's ceiling light */
    public final ArrayList<float[]> roomLights = new ArrayList<>();

    static final String[] ROOM_KEYS = {"living", "kitchen", "hall", "bedroom", "garage", "bakery"};
    static final Color[] WALL_TINT = {c(1, 0.97f, 0.9f), c(1, 1, 1), c(1, 1, 1), c(0.72f, 0.82f, 1f), c(0.9f, 0.9f, 0.9f), c(1, 0.92f, 0.85f)};
    static final float[][] LIGHTS = {{18.5f, 18.5f}, {6, 18}, {18, 6.5f}, {6, 5.5f}, {27.5f, 15.5f}, {30, 5}};

    static FileHandle findAsset(String path) {
        FileHandle[] tries = {Gdx.files.local(path), Gdx.files.local("assets/" + path), Gdx.files.internal(path)};
        for (FileHandle f : tries) {
            try { if (f.exists()) return f; } catch (Exception ignored) {}
        }
        return null;
    }

    Texture houseTexture(String name) {
        Texture t = houseTex.get(name);
        if (t != null) return t;
        FileHandle f = findAsset("textures/" + name + ".jpg");
        if (f == null) f = findAsset("textures/" + name + ".png");
        if (f == null) return null;
        t = new Texture(f, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        t.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        try { t.setAnisotropicFilter(8); } catch (Throwable ignored) {}
        houseTex.put(name, t);
        return t;
    }

    Material pbr(String tex, Color tint, float rough, Color emissive) {
        Material m = new Material();
        Texture t = tex == null ? null : houseTexture(tex);
        if (t != null) m.set(PBRTextureAttribute.createBaseColorTexture(t));
        m.set(PBRColorAttribute.createBaseColorFactor(tint));
        m.set(PBRFloatAttribute.createMetallic(0f));
        m.set(PBRFloatAttribute.createRoughness(rough));
        if (emissive != null) m.set(ColorAttribute.createEmissive(emissive));
        m.set(IntAttribute.createCullFace(GL20.GL_NONE));
        return m;
    }

    Model box(float w, float h, float d, Color col) { return box(w, h, d, col, null); }

    Model box(float w, float h, float d, Color col, Color emissive) { return box(w, h, d, pbr(null, col, 0.7f, emissive)); }

    Model box(float w, float h, float d, Material m) {
        ModelBuilder mb = new ModelBuilder();
        Model mod = mb.createBox(w, h, d, m, VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal | VertexAttributes.Usage.TextureCoordinates);
        models.add(mod);
        return mod;
    }

    final HashMap<String, Model> boxCache = new HashMap<>();

    Model cbox(float w, float h, float d, Color col) {
        String k = w + "," + h + "," + d + "," + col;
        Model m = boxCache.get(k);
        if (m == null) { m = box(w, h, d, col); boxCache.put(k, m); }
        return m;
    }

    ModelInstance at(Model m, float x, float y, float z) {
        ModelInstance i = new ModelInstance(m);
        i.transform.setToTranslation(x, y, z);
        return i;
    }

    /** Loads a Poly Haven prop from assets/props/<name>/<name>.gltf (or a .glb dropped in assets/props/). */
    public SceneAsset prop(String name) {
        if (assets.containsKey(name)) return assets.get(name);
        SceneAsset a = null;
        try {
            FileHandle f = findAsset("props/" + name + "/" + name + ".gltf");
            if (f != null) a = new GLTFLoader().load(f);
            else {
                f = findAsset("props/" + name + ".glb");
                if (f != null) a = new GLBLoader().load(f);
            }
        } catch (Throwable e) {
            Gdx.app.error("art", "could not load prop " + name + ": " + e.getMessage());
        }
        assets.put(name, a);
        return a;
    }

    // ---- quad collector: one textured mesh part per material, UVs in world metres so textures tile
    final java.util.LinkedHashMap<String, ArrayList<float[]>> quads = new java.util.LinkedHashMap<>();

    /** 4 corners (x,y,z each) in order around the quad, then the normal */
    void quad(String mat, float nx, float ny, float nz, float... c) {
        float[] q = new float[15];
        System.arraycopy(c, 0, q, 0, 12);
        q[12] = nx; q[13] = ny; q[14] = nz;
        quads.computeIfAbsent(mat, k -> new ArrayList<>()).add(q);
    }

    /** vertical face of cell (cx,cz) on the side (dx,dz), from y0 to y1 */
    void face(String mat, int cx, int cz, int dx, int dz, float y0, float y1) {
        if (dx != 0) {
            float x = dx > 0 ? cx + 1 : cx;
            quad(mat, dx, 0, 0, x, y0, cz, x, y0, cz + 1, x, y1, cz + 1, x, y1, cz);
        } else {
            float z = dz > 0 ? cz + 1 : cz;
            quad(mat, 0, 0, dz, cx, y0, z, cx + 1, y0, z, cx + 1, y1, z, cx, y1, z);
        }
    }

    void hquad(String mat, float x0, float z0, float x1, float z1, float y, float ny) {
        quad(mat, 0, ny, 0, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1);
    }

    float texScale(String mat) {
        if (mat.startsWith("floor_kitchen") || mat.startsWith("floor_bakery") || mat.equals("wall_kitchen")) return 1.5f;
        if (mat.equals("yard")) return 4f;
        if (mat.equals("wall_outside")) return 2.5f;
        return 2.2f;
    }

    Material matFor(String key) {
        if (key.startsWith("wall_")) {
            String room = key.substring(5);
            int r = java.util.Arrays.asList(ROOM_KEYS).indexOf(room);
            return pbr(key, r >= 0 ? WALL_TINT[r] : Color.WHITE, 0.9f, null);
        }
        if (key.equals("sill")) return pbr("ceiling", c(0.95f, 0.95f, 0.95f), 0.6f, null);
        if (key.equals("ceiling")) return pbr("ceiling", c(0.92f, 0.9f, 0.86f), 0.95f, null);
        if (key.startsWith("floor_")) return pbr(key, Color.WHITE, key.contains("kitchen") || key.contains("bakery") ? 0.45f : 0.75f, null);
        return pbr(key, Color.WHITE, 0.9f, null);
    }

    Model buildQuads() {
        ModelBuilder mb = new ModelBuilder();
        mb.begin();
        MeshPartBuilder.VertexInfo[] v = new MeshPartBuilder.VertexInfo[4];
        for (int i = 0; i < 4; i++) v[i] = new MeshPartBuilder.VertexInfo();
        int part = 0;
        for (java.util.Map.Entry<String, ArrayList<float[]>> e : quads.entrySet()) {
            float sc = texScale(e.getKey());
            Material m = matFor(e.getKey());
            ArrayList<float[]> list = e.getValue();
            for (int start = 0; start < list.size(); start += 4000) {
                MeshPartBuilder b = mb.part("p" + (part++), GL20.GL_TRIANGLES,
                        VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal | VertexAttributes.Usage.TextureCoordinates, m);
                for (int qi = start; qi < Math.min(list.size(), start + 4000); qi++) {
                    float[] q = list.get(qi);
                    for (int k = 0; k < 4; k++) {
                        float x = q[k * 3], y = q[k * 3 + 1], z = q[k * 3 + 2];
                        float u, vv;
                        if (Math.abs(q[12]) > 0.5f) { u = z / sc; vv = -y / sc; }
                        else if (Math.abs(q[14]) > 0.5f) { u = x / sc; vv = -y / sc; }
                        else { u = x / sc; vv = z / sc; }
                        v[k].setPos(x, y, z).setNor(q[12], q[13], q[14]).setUV(u, vv);
                        v[k].hasColor = false;
                    }
                    b.rect(v[0], v[1], v[2], v[3]);
                }
            }
        }
        Model m = mb.end();
        models.add(m);
        quads.clear();
        return m;
    }

    String floorKey(House h, int x, int z) {
        int r = h.roomOf[x + z * House.W];
        if (r < 0) for (House.Door d : h.doors) for (int[] c : d.cells) if (c[0] == x && c[1] == z) r = d.room;
        return "floor_" + ROOM_KEYS[Math.max(0, r)];
    }

    String wallKeyToward(House h, int x, int z, int nx, int nz) {
        if (nx < 0 || nz < 0 || nx >= House.W || nz >= House.H) return "wall_outside";
        int nc = h.cell[nx + nz * House.W];
        int r = nc == House.C_DOOR || nc == House.C_WINDOW || nc == House.C_WALL ? wallRoom(h, x, z) : h.roomOf[nx + nz * House.W];
        return "wall_" + ROOM_KEYS[Math.max(0, r)];
    }

    static final int[][] N4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public void buildHouse(House h) {
        final float WH = 3f;
        for (int z = 0; z < House.H; z++)
            for (int x = 0; x < House.W; x++) {
                int c = h.cell[x + z * House.W];
                if (c == House.C_FLOOR || c == House.C_PROP || c == House.C_DOOR) {
                    hquad(floorKey(h, x, z), x, z, x + 1, z + 1, 0, 1);
                    hquad("ceiling", x, z, x + 1, z + 1, WH, -1);
                    if (c == House.C_DOOR) { // lintel above the doorway
                        for (int[] d : N4) {
                            int nx = x + d[0], nz = z + d[1];
                            if (nx >= 0 && nz >= 0 && nx < House.W && nz < House.H && h.cell[nx + nz * House.W] != House.C_WALL && h.cell[nx + nz * House.W] != House.C_DOOR)
                                face(wallKeyToward(h, x, z, nx, nz), x, z, d[0], d[1], 2.4f, WH);
                        }
                        hquad("ceiling", x, z, x + 1, z + 1, 2.4f, -1);
                    }
                } else if (c == House.C_WALL) {
                    for (int[] d : N4) {
                        int nx = x + d[0], nz = z + d[1];
                        boolean out = nx < 0 || nz < 0 || nx >= House.W || nz >= House.H;
                        if (!out && h.cell[nx + nz * House.W] == House.C_WALL) continue;
                        face(wallKeyToward(h, x, z, nx, nz), x, z, d[0], d[1], 0, WH);
                    }
                } else if (c == House.C_WINDOW) {
                    for (int[] d : N4) {
                        int nx = x + d[0], nz = z + d[1];
                        boolean out = nx < 0 || nz < 0 || nx >= House.W || nz >= House.H;
                        if (!out && h.cell[nx + nz * House.W] == House.C_WALL) continue;
                        String k = wallKeyToward(h, x, z, nx, nz);
                        face(k, x, z, d[0], d[1], 0, 0.9f);
                        face(k, x, z, d[0], d[1], 2.1f, WH);
                    }
                    hquad("sill", x, z, x + 1, z + 1, 0.9f, 1);
                    hquad("sill", x, z, x + 1, z + 1, 2.1f, -1);
                }
            }
        // yard
        hquad("yard", -60, -60, House.W + 60, House.H + 60, -0.01f, 1);
        staticInst.add(new ModelInstance(buildQuads()));

        // doors
        Material doorMat = pbr("wood_door", c(0.85f, 0.7f, 0.55f), 0.6f, null);
        for (House.Door d : h.doors) {
            boolean vertical = d.cells.get(0)[0] == d.cells.get(1)[0];
            float w = vertical ? 0.18f : 2f, dd = vertical ? 2f : 0.18f;
            doorInst.put(d.id, at(box(w, 2.4f, dd, doorMat), d.x, 1.2f, d.z));
        }
        // window planks
        Model plank = box(1.25f, 0.17f, 0.07f, pbr("wood_planks", c(0.9f, 0.8f, 0.7f), 0.85f, null));
        for (House.Window w : h.windows) {
            float cx = w.cx + 0.5f, cz = w.cz + 0.5f;
            ModelInstance[] ps = new ModelInstance[House.BOARDS];
            for (int k = 0; k < House.BOARDS; k++) {
                ModelInstance pi = new ModelInstance(plank);
                float y = 1.0f + k * 0.19f + 0.05f;
                float tilt = ((k * 37) % 5 - 2) * 6f;
                pi.transform.setToTranslation(cx - w.ox * 0.47f, y, cz - w.oz * 0.47f);
                if (w.ox != 0) pi.transform.rotate(0, 1, 0, 90);
                pi.transform.rotate(0, 0, 1, tilt);
                ps[k] = pi;
            }
            planks.add(ps);
        }
        // fixtures
        for (House.Fixture f : h.fixtures) {
            ModelInstance mi = null;
            if (f.type == House.FX_PERK) {
                Color col = PERK_COLORS[f.param];
                mi = at(box(0.8f, 1.9f, 0.8f, pbr(null, col, 0.25f, col.cpy().mul(0.35f))), f.x, 0.95f, f.z);
            } else if (f.type == House.FX_WALL) {
                float[] wp = nearestWallFace(h, f.x, f.z);
                mi = new ModelInstance(box(wp[2] != 0 ? 0.04f : 1.1f, 0.55f, wp[3] != 0 ? 0.04f : 1.1f,
                        pbr(null, WEAPON_COLORS[f.param], 0.6f, WEAPON_COLORS[f.param].cpy().mul(0.7f))));
                mi.transform.setToTranslation(wp[0], 1.4f, wp[1]);
            } else if (f.type == House.FX_OVEN) {
                if (prop("scandinavian_masonry_heater") == null) mi = at(box(1.1f, 1.4f, 0.9f, c(0.85f, 0.5f, 0.35f), c(0.4f, 0.12f, 0f)), f.x, 0.7f, f.z - 1);
            }
            fixtureInst.add(mi);
        }
        // mystery box
        SceneAsset crate = prop("wooden_crate_01");
        if (crate != null) {
            boxInst = new ModelInstance(crate.scene.model);
        } else boxInst = new ModelInstance(box(1.4f, 0.7f, 0.8f, c(0.5f, 0.32f, 0.16f), c(0.05f, 0.08f, 0.25f)));
        for (House.Fixture s : h.boxSpots) boxSpotMarks.add(at(cbox(1.6f, 0.02f, 1.0f, c(0.25f, 0.3f, 0.7f)), s.x, 0.01f, s.z));
        // stashes
        String[] stashModels = {"wicker_basket_01", "seeding_tray_01", "hamburger_buns"};
        for (int i = 0; i < 3; i++) {
            SceneAsset a = prop(stashModels[i]);
            stashInst.add(a != null ? new ModelInstance(a.scene.model) : new ModelInstance(box(0.6f, 0.3f, 0.6f, STASH_COLORS[i], STASH_COLORS[i].cpy().mul(0.4f))));
            if (a == null) stashScale[i] = 1;
        }
        // furniture
        for (House.Prop p : h.props) {
            SceneAsset a = prop(p.model);
            if (a == null) continue;
            ModelInstance mi = new ModelInstance(a.scene.model);
            mi.transform.setToTranslation(p.x, p.y, p.z).rotate(0, 1, 0, p.rot).scale(p.scale, p.scale, p.scale);
            staticInst.add(mi);
        }
        // fence + street lights
        Model fence = box(0.12f, 1.2f, 0.12f, c(0.9f, 0.9f, 0.85f));
        for (int k = -12; k <= House.W + 12; k += 2) {
            staticInst.add(at(fence, k, 0.6f, -12)); staticInst.add(at(fence, k, 0.6f, House.H + 12));
        }
        for (int k = -12; k <= House.H + 12; k += 2) {
            staticInst.add(at(fence, -12, 0.6f, k)); staticInst.add(at(fence, House.W + 12, 0.6f, k));
        }
        Model pole = box(0.2f, 6f, 0.2f, c(0.3f, 0.3f, 0.32f));
        Model lamp = box(0.7f, 0.35f, 0.7f, c(1f, 0.95f, 0.7f), c(1f, 0.9f, 0.5f));
        float[][] poles = {{-6, -6}, {House.W + 6, -6}, {-6, House.H + 6}, {House.W + 6, House.H + 6}, {House.W / 2f, House.H + 8}};
        for (float[] pp : poles) { staticInst.add(at(pole, pp[0], 3, pp[1])); staticInst.add(at(lamp, pp[0], 6, pp[1])); }
        // ceiling light fixtures + their lights
        Model bulb = box(0.5f, 0.08f, 0.5f, c(1f, 0.95f, 0.8f), c(1f, 0.92f, 0.7f));
        for (int r = 0; r < LIGHTS.length; r++) {
            float[] L = LIGHTS[r];
            if (r != 0) staticInst.add(at(bulb, L[0], 2.95f, L[1])); // the living room has the ceiling fan
            float warm = r == 4 ? 0.85f : 1f;
            roomLights.add(new float[]{L[0], 2.6f, L[1], 1f, 0.86f * warm + (r == 4 ? 0.1f : 0), 0.66f * warm + (r == 4 ? 0.25f : 0)});
        }
    }

    int wallRoom(House h, int x, int z) {
        for (int[] d : N4) {
            int nx = x + d[0], nz = z + d[1];
            if (nx < 0 || nz < 0 || nx >= House.W || nz >= House.H) continue;
            int r = h.roomOf[nx + nz * House.W];
            if (r >= 0 && (h.cell[nx + nz * House.W] == House.C_FLOOR || h.cell[nx + nz * House.W] == House.C_PROP)) return r;
        }
        return 0;
    }

    /** {x, z, nx, nz}: point on the wall face nearest a fixture */
    float[] nearestWallFace(House h, float x, float z) {
        int cx = (int) x, cz = (int) z;
        for (int[] d : N4)
            if (h.cell[(cx + d[0]) + (cz + d[1]) * House.W] == House.C_WALL) return new float[]{cx + 0.5f + d[0] * 0.49f, cz + 0.5f + d[1] * 0.49f, d[0], d[1]};
        return new float[]{x, z, 0, 1};
    }

    // ============================================================ character models (your .glb files)
    /** A rigged character from assets/models/<key>.glb, scaled to gameplay height. */
    public static class CharModel {
        public SceneAsset asset;
        public float scale = 1, yaw, lift;
        public String key;

        /** id of the first animation whose name contains any of the words, or null */
        public String clip(String... words) {
            for (String w : words)
                for (com.badlogic.gdx.graphics.g3d.model.Animation a : asset.animations)
                    if (a.id.toLowerCase().contains(w)) return a.id;
            return null;
        }

        public float duration(String id) {
            for (com.badlogic.gdx.graphics.g3d.model.Animation a : asset.animations) if (a.id.equals(id)) return a.duration;
            return 0;
        }
    }

    final HashMap<String, CharModel> charModels = new HashMap<>();
    java.util.Properties modelProps;

    public CharModel charModel(String key, float height) {
        if (charModels.containsKey(key)) return charModels.get(key);
        CharModel cm = null;
        try {
            FileHandle f = findAsset("models/" + key + ".glb");
            SceneAsset a = null;
            if (f != null) a = new GLBLoader().load(f);
            else {
                f = findAsset("models/" + key + ".gltf");
                if (f != null) a = new GLTFLoader().load(f);
            }
            if (a != null) {
                if (modelProps == null) {
                    modelProps = new java.util.Properties();
                    FileHandle pf = findAsset("models/models.properties");
                    if (pf != null) try (java.io.Reader r = pf.reader()) { modelProps.load(r); }
                }
                cm = new CharModel();
                cm.asset = a; cm.key = key;
                float target = Float.parseFloat(modelProps.getProperty(key + ".height", "" + height));
                ModelInstance tmp = new ModelInstance(a.scene.model);
                com.badlogic.gdx.math.collision.BoundingBox bb = new com.badlogic.gdx.math.collision.BoundingBox();
                tmp.calculateBoundingBox(bb);
                float hgt = bb.getHeight();
                cm.scale = hgt > 0.01f ? target / hgt : 1;
                cm.scale *= Float.parseFloat(modelProps.getProperty(key + ".scale", "1"));
                cm.lift = -bb.min.y * cm.scale;
                cm.yaw = Float.parseFloat(modelProps.getProperty(key + ".yaw", "0"));
                StringBuilder clips = new StringBuilder();
                for (com.badlogic.gdx.graphics.g3d.model.Animation an : a.animations) clips.append(an.id).append(", ");
                Gdx.app.log("art", "model " + key + ": height " + hgt + " -> " + target + ", clips: " + clips);
            }
        } catch (Throwable e) {
            Gdx.app.error("art", "could not load model " + key + ": " + e);
        }
        charModels.put(key, cm);
        return cm;
    }

    @Override
    public void dispose() {
        for (Texture t : tex.values()) t.dispose();
        for (Texture t : faces) if (t != null) t.dispose();
        for (Pixmap p : facePix) if (p != null) p.dispose();
        for (Model m : models) m.dispose();
        for (SceneAsset a : assets.values()) if (a != null) a.dispose();
        for (CharModel cm : charModels.values()) if (cm != null) cm.asset.dispose();
        for (Texture t : houseTex.values()) t.dispose();
        white.dispose();
    }
}
