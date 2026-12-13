package com.saedarm.bigblue;

import com.badlogic.gdx.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.decals.CameraGroupStrategy;
import com.badlogic.gdx.graphics.g3d.decals.Decal;
import com.badlogic.gdx.graphics.g3d.decals.DecalBatch;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import net.mgsx.gltf.scene3d.lights.DirectionalLightEx;
import net.mgsx.gltf.scene3d.lights.PointLightEx;
import net.mgsx.gltf.scene3d.shaders.PBRShaderConfig;
import net.mgsx.gltf.scene3d.shaders.PBRShaderProvider;

import java.util.ArrayList;
import java.util.HashMap;

import static com.saedarm.bigblue.House.*;

/** Screens, first-person renderer, HUD, cutscene. Rules live in House; this only draws and plays sound. */
public class BigBlue extends ApplicationAdapter implements InputProcessor {
    enum Scr { TITLE, SETTINGS, JOIN, HOWTO, GAME }

    // ---- launch flags
    public boolean argSolo, argAutoplay, argSetup;
    public String shotFile;
    public float shotTime = -1;
    public int argChar = -1;

    Save save;
    Sfx sfx;
    Art art;
    SpriteBatch batch;
    ShapeRenderer shapes;
    BitmapFont f18, f26, f46, f110, f64;
    final GlyphLayout gl = new GlyphLayout();
    ExtendViewport ui;
    PerspectiveCamera cam;
    ModelBatch mb;
    Environment env;
    ModelCache cache;
    DecalBatch decals;

    Scr scr = Scr.TITLE;
    Scr settingsBack = Scr.TITLE;
    Session session;
    boolean paused, houseBuilt, showScores;
    float yaw = (float) Math.PI, pitch, time, phaseT, shake, hurtFlash, hitMarker, recoil, meleeAnim, bob, fpsT;
    int lastPhase = -1, lastPoints = -1, lastRound = -1;
    final House.Input in = new House.Input();
    int pressLatch;
    boolean skipSent;
    String focus = null; // text field
    final StringBuilder fieldName = new StringBuilder(), fieldServer = new StringBuilder();
    String toast = "";
    float toastT;

    // banners / popups
    static class Banner { String text, sub; Color col; float t, max; }
    final ArrayList<Banner> banners = new ArrayList<>();
    static class Popup { String text; float t; Color col; float dx; }
    final ArrayList<Popup> popups = new ArrayList<>();
    final ArrayList<String> feed = new ArrayList<>();
    final ArrayList<Float> feedT = new ArrayList<>();

    // particles
    static class Part { float x, y, z, vx, vy, vz, life, max, size, grav; Color col = new Color(); String tex = "dot"; }
    final ArrayList<Part> parts = new ArrayList<>();
    // smoothing (remote)
    final HashMap<Integer, float[]> smoothE = new HashMap<>(), smoothP = new HashMap<>();

    public BigBlue() {}

    // =================================================================== setup
    @Override
    public void create() {
        save = new Save();
        sfx = new Sfx();
        sfx.volume = save.sfx; sfx.musicVolume = save.musicVol; sfx.musicOn = save.music;
        art = new Art();
        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        ui = new ExtendViewport(1280, 720);
        FileHandle ff = Gdx.files.internal("fonts/DejaVuSans-Bold.ttf");
        if (!ff.exists()) ff = Gdx.files.local("assets/fonts/DejaVuSans-Bold.ttf");
        FreeTypeFontGenerator gen = new FreeTypeFontGenerator(ff);
        f18 = font(gen, 18, 1);
        f26 = font(gen, 26, 2);
        f46 = font(gen, 46, 3);
        f64 = font(gen, 64, 4);
        f110 = font(gen, 110, 6);
        gen.dispose();
        cam = new PerspectiveCamera(save.fov, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        cam.near = 0.05f; cam.far = 120;
        PBRShaderConfig cfg = PBRShaderProvider.createDefaultConfig();
        cfg.numBones = 100;            // Mixamo rigs have ~65 bones
        cfg.numDirectionalLights = 1;
        cfg.numPointLights = 6;        // one ceiling light per room
        cfg.numSpotLights = 0;
        cfg.manualSRGB = PBRShaderConfig.SRGB.NONE; // classic (non-linear) shading: punchier, less washed out
        cfg.manualGammaCorrection = false;
        String g = System.getenv("BB_SRGB"); // debug
        if (g != null) { cfg.manualSRGB = PBRShaderConfig.SRGB.valueOf(g.split(",")[0]); cfg.manualGammaCorrection = Boolean.parseBoolean(g.split(",")[1]); }
        Gdx.app.log("pbr", "srgb " + cfg.manualSRGB + " gamma " + cfg.manualGammaCorrection + " " + cfg.gamma);
        mb = new ModelBatch(PBRShaderProvider.createDefault(cfg));
        env = makeEnv(null);
        decals = new DecalBatch(new CameraGroupStrategy(cam));
        fieldName.append(save.name);
        fieldServer.append(save.server);
        Gdx.input.setInputProcessor(this);
        if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        if (argSolo) startSolo(true);
        if (argSetup) startSolo(false);
        sfx.music("menu");
    }

    BitmapFont font(FreeTypeFontGenerator gen, int size, int border) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size;
        p.borderWidth = border;
        p.borderColor = new Color(0.04f, 0.04f, 0.07f, 1);
        p.minFilter = Texture.TextureFilter.Linear;
        p.magFilter = Texture.TextureFilter.Linear;
        return gen.generateFont(p);
    }

    void startSolo(boolean straightIn) {
        int chr = argChar >= 0 ? argChar : save.chr;
        Session.Local l = new Session.Local(save.name, chr);
        l.house().difficulty = save.difficulty;
        l.house().mutators = save.mutators;
        if (argAutoplay) l.autopilot = new Bot(l.myId(), 0.9f, 1);
        setSession(l);
        if (straightIn) l.cmd(Net.CMD_START, 0);
    }

    void setSession(Session s) {
        if (session != null) session.close();
        session = s;
        scr = Scr.GAME;
        paused = false;
        houseBuilt = false;
        lastPhase = -1; lastPoints = -1; lastRound = -1;
        skipSent = false;
        banners.clear(); popups.clear(); parts.clear(); smoothE.clear(); smoothP.clear(); actors.clear(); dying.clear();
    }

    void leaveGame() {
        if (session != null) session.close();
        session = null;
        scr = Scr.TITLE;
        Gdx.input.setCursorCatched(false);
        sfx.music("menu");
        actors.clear(); dying.clear();
        art.dispose();
        art = new Art();
        houseBuilt = false;
        if (cache != null) { cache.dispose(); cache = null; }
    }

    @Override
    public void resize(int w, int h) {
        ui.update(w, h, true);
        cam.viewportWidth = w; cam.viewportHeight = h;
    }

    // =================================================================== main loop
    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        time += dt;
        sfx.update(dt);
        if (toastT > 0) toastT -= dt;
        ScreenUtils.clear(0.05f, 0.06f, 0.13f, 1, true);
        clicked = clickedRaw;
        clickedRaw = false;
        if (scr == Scr.GAME && session != null) renderGame(dt);
        else renderMenus(dt);
        if (save.showFps) {
            beginUI();
            batch.begin();
            f18.draw(batch, Gdx.graphics.getFramesPerSecond() + " fps", 8, ui.getWorldHeight() - 8);
            batch.end();
        }
        if (shotFile != null && shotTime >= 0 && time >= shotTime) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, Deflater_BEST, true);
            pm.dispose();
            Gdx.app.exit();
            shotTime = -1;
        }
    }

    static final int Deflater_BEST = 9;

    // =================================================================== input
    boolean clicked, clickedRaw;
    int scrolled;

    @Override public boolean keyDown(int k) {
        if (k == com.badlogic.gdx.Input.Keys.ESCAPE) {
            if (focus != null) { focus = null; return true; }
            if (scr == Scr.GAME) {
                House h = session != null ? session.house() : null;
                if (h != null && h.phase == INTRO) { pressLatch |= P_SKIP; return true; }
                paused = !paused;
                sfx.play("click");
            } else if (scr != Scr.TITLE) scr = Scr.TITLE;
            return true;
        }
        if (focus != null) {
            StringBuilder sb = focus.equals("name") ? fieldName : fieldServer;
            if (k == com.badlogic.gdx.Input.Keys.BACKSPACE && sb.length() > 0) sb.setLength(sb.length() - 1);
            if (k == com.badlogic.gdx.Input.Keys.ENTER || k == com.badlogic.gdx.Input.Keys.TAB) focus = null;
            return true;
        }
        if (k == com.badlogic.gdx.Input.Keys.F11) toggleFullscreen();
        if (scr == Scr.GAME && !paused) {
            switch (k) {
                case com.badlogic.gdx.Input.Keys.SPACE: pressLatch |= P_JUMP | P_SKIP; break;
                case com.badlogic.gdx.Input.Keys.ENTER: pressLatch |= P_SKIP; break;
                case com.badlogic.gdx.Input.Keys.R: pressLatch |= P_RELOAD; break;
                case com.badlogic.gdx.Input.Keys.E: case com.badlogic.gdx.Input.Keys.F: pressLatch |= P_USE; break;
                case com.badlogic.gdx.Input.Keys.Q: pressLatch |= P_POWER; break;
                case com.badlogic.gdx.Input.Keys.V: case com.badlogic.gdx.Input.Keys.C: pressLatch |= P_MELEE; break;
                case com.badlogic.gdx.Input.Keys.T: pressLatch |= P_TRAP1; break;
                case com.badlogic.gdx.Input.Keys.G: pressLatch |= P_TRAP2; break;
                case com.badlogic.gdx.Input.Keys.NUM_1: pressLatch |= P_SLOT1; break;
                case com.badlogic.gdx.Input.Keys.NUM_2: pressLatch |= P_SLOT2; break;
                case com.badlogic.gdx.Input.Keys.NUM_3: pressLatch |= P_SLOT3; break;
                case com.badlogic.gdx.Input.Keys.X: pressLatch |= P_SWAP; break;
                case com.badlogic.gdx.Input.Keys.TAB: showScores = true; break;
            }
        }
        return true;
    }

    @Override public boolean keyUp(int k) { if (k == com.badlogic.gdx.Input.Keys.TAB) showScores = false; return true; }

    @Override public boolean keyTyped(char c) {
        if (focus == null) return false;
        StringBuilder sb = focus.equals("name") ? fieldName : fieldServer;
        if (c >= 32 && c < 127 && sb.length() < (focus.equals("name") ? 14 : 60)) sb.append(c);
        return true;
    }

    @Override public boolean touchDown(int x, int y, int p, int b) {
        if (scr == Scr.GAME && !paused && session != null && session.house().phase == INTRO) pressLatch |= P_SKIP;
        if (scr == Scr.GAME && !paused && b == com.badlogic.gdx.Input.Buttons.MIDDLE) pressLatch |= P_MELEE;
        return true;
    }
    @Override public boolean touchUp(int x, int y, int p, int b) { if (b == com.badlogic.gdx.Input.Buttons.LEFT) clickedRaw = true; return true; }
    @Override public boolean touchDragged(int x, int y, int p) { return false; }
    @Override public boolean mouseMoved(int x, int y) { return false; }
    @Override public boolean scrolled(float ax, float ay) { if (scr == Scr.GAME && ay != 0) pressLatch |= P_SWAP; return true; }
    @Override public boolean touchCancelled(int x, int y, int p, int b) { return false; }

    void toggleFullscreen() {
        save.fullscreen = !Gdx.graphics.isFullscreen();
        if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        else Gdx.graphics.setWindowedMode(1280, 720);
        save.save();
    }

    Vector2 mouse() {
        Vector2 v = new Vector2(Gdx.input.getX(), Gdx.input.getY());
        ui.unproject(v);
        return v;
    }

    // =================================================================== UI helpers
    void beginUI() {
        ui.apply();
        batch.setProjectionMatrix(ui.getCamera().combined);
        shapes.setProjectionMatrix(ui.getCamera().combined);
    }

    static class Q { int kind; float x, y, w, h, scale = 1; Color c; String s; BitmapFont f; int align; TextureRegion tr; }
    final ArrayList<Q> qShapes = new ArrayList<>(), qText = new ArrayList<>();

    void qRect(float x, float y, float w, float h, Color c) { Q q = new Q(); q.kind = 0; q.x = x; q.y = y; q.w = w; q.h = h; q.c = c; qShapes.add(q); }
    void qText(BitmapFont f, String s, float x, float y, Color c, int align) { Q q = new Q(); q.kind = 1; q.f = f; q.s = s; q.x = x; q.y = y; q.c = new Color(c); q.align = align; q.scale = f.getData().scaleX; qText.add(q); }
    void qImg(TextureRegion tr, float x, float y, float w, float h, Color c) { Q q = new Q(); q.kind = 2; q.tr = tr; q.x = x; q.y = y; q.w = w; q.h = h; q.c = c == null ? Color.WHITE : c; qText.add(q); }

    void flushUI() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (Q q : qShapes) { shapes.setColor(q.c); shapes.rect(q.x, q.y, q.w, q.h); }
        shapes.end();
        batch.begin();
        for (Q q : qText) {
            if (q.kind == 2) { batch.setColor(q.c); batch.draw(q.tr, q.x, q.y, q.w, q.h); batch.setColor(Color.WHITE); continue; }
            q.f.getData().setScale(q.scale);
            q.f.setColor(q.c);
            gl.setText(q.f, q.s);
            float x = q.align == Align.center ? q.x - gl.width / 2 : q.align == Align.right ? q.x - gl.width : q.x;
            q.f.draw(batch, q.s, x, q.y);
            q.f.getData().setScale(1);
        }
        batch.end();
        qShapes.clear(); qText.clear();
    }

    static final Color BTN = new Color(0.12f, 0.16f, 0.35f, 0.92f), BTN_HOT = new Color(0.25f, 0.4f, 0.9f, 0.95f),
            BTN_ON = new Color(0.2f, 0.62f, 0.35f, 0.95f), INK = new Color(0.04f, 0.04f, 0.07f, 1), GOLD = new Color(1f, 0.82f, 0.25f, 1),
            DIM = new Color(0, 0, 0, 0.55f), RED = new Color(0.9f, 0.15f, 0.15f, 1);

    boolean button(String label, float x, float y, float w, float h) { return button(label, x, y, w, h, false); }

    boolean button(String label, float x, float y, float w, float h, boolean on) {
        Vector2 m = mouse();
        boolean hot = m.x >= x && m.x <= x + w && m.y >= y && m.y <= y + h;
        qRect(x - 3, y - 3, w + 6, h + 6, INK);
        qRect(x, y, w, h, on ? BTN_ON : hot ? BTN_HOT : BTN);
        qRect(x, y + h - 5, w, 5, new Color(1, 1, 1, hot ? 0.25f : 0.12f));
        qText(h >= 54 ? f26 : f18, label, x + w / 2, y + h / 2 + (h >= 54 ? 11 : 8), Color.WHITE, Align.center);
        if (hot && clicked) { sfx.play("click"); clicked = false; return true; }
        return false;
    }

    void panel(float x, float y, float w, float h) {
        qRect(x - 4, y - 4, w + 8, h + 8, INK);
        qRect(x, y, w, h, new Color(0.08f, 0.1f, 0.2f, 0.92f));
    }

    boolean textField(String id, StringBuilder sb, float x, float y, float w) {
        Vector2 m = mouse();
        boolean hot = m.x >= x && m.x <= x + w && m.y >= y && m.y <= y + 44;
        if (hot && clicked) { focus = id; clicked = false; }
        boolean f = id.equals(focus);
        qRect(x - 3, y - 3, w + 6, 50, INK);
        qRect(x, y, w, 44, f ? new Color(0.2f, 0.24f, 0.45f, 1) : new Color(0.12f, 0.14f, 0.26f, 1));
        qText(f18, sb + (f && (time % 1 < 0.5f) ? "|" : ""), x + 12, y + 30, Color.WHITE, Align.left);
        return f;
    }

    // =================================================================== menus
    void renderMenus(float dt) {
        sfx.music("menu");
        Gdx.input.setCursorCatched(false);
        beginUI();
        float W = ui.getWorldWidth(), H = ui.getWorldHeight();
        drawMenuBackdrop(W, H);
        switch (scr) {
            case TITLE: titleScreen(W, H); break;
            case SETTINGS: settingsScreen(W, H); break;
            case JOIN: joinScreen(W, H); break;
            case HOWTO: howtoScreen(W, H); break;
            default: break;
        }
        if (toastT > 0) {
            panel(W / 2 - 330, 30, 660, 50);
            qText(f18, toast, W / 2, 62, GOLD, Align.center);
        }
        flushUI();
    }

    void drawMenuBackdrop(float W, float H) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < 12; i++) {
            float t = i / 12f;
            shapes.setColor(0.05f + t * 0.08f, 0.06f + t * 0.05f, 0.18f + t * 0.12f, 1);
            shapes.rect(0, H * t, W, H / 12f + 1);
        }
        // house silhouette
        shapes.setColor(0.03f, 0.03f, 0.06f, 1);
        shapes.rect(W * 0.55f, 0, W * 0.4f, H * 0.34f);
        shapes.triangle(W * 0.52f, H * 0.34f, W * 0.98f, H * 0.34f, W * 0.75f, H * 0.52f);
        for (int i = 0; i < 4; i++) {
            float flick = 0.7f + 0.3f * MathUtils.sin(time * 3 + i * 1.7f);
            shapes.setColor(1f * flick, 0.8f * flick, 0.35f * flick, 1);
            shapes.rect(W * 0.6f + i * W * 0.085f, H * 0.12f, W * 0.05f, H * 0.09f);
        }
        shapes.setColor(0.09f, 0.18f, 0.09f, 1);
        shapes.rect(0, 0, W, H * 0.05f);
        shapes.end();
        batch.begin();
        float bob = MathUtils.sin(time * 2) * 6;
        batch.draw(art.region("bigblue" + ((int) (time * 2) % 2)), W * 0.08f, 20 + bob, 260, 347);
        batch.draw(art.region("gary" + ((int) (time * 2.6f) % 2)), W * 0.24f, 18 - bob, 175, 280);
        for (int i = 0; i < 4; i++)
            batch.draw(art.region("goon" + ((int) (time * 3 + i) % 2)), W * 0.34f + i * 60, 14 + MathUtils.sin(time * 3 + i) * 4, 70, 140);
        batch.end();
    }

    void titleScreen(float W, float H) {
        float s = 1 + MathUtils.sin(time * 2.2f) * 0.02f;
        f110.getData().setScale(s);
        qText(f110, "BIG BLUE'S", W / 2, H - 70, new Color(0.35f, 0.55f, 1f, 1), Align.center);
        qText(f110, "REVENGE", W / 2, H - 185, GOLD, Align.center);
        qText(f26, "Big Blue and Gary want Juice's candy, herbs, and Molly's bread.", W / 2, H - 300, Color.WHITE, Align.center);
        float bx = W / 2 - 170, by = H - 390, bw = 340, bh = 56;
        if (button("Play Solo", bx, by, bw, bh)) startSolo(false);
        if (button("Host Online Game", bx, by - 68, bw, bh)) hostOnline();
        if (button("Join Online Game", bx, by - 136, bw, bh)) scr = Scr.JOIN;
        if (button("How To Play", bx, by - 204, bw, bh)) scr = Scr.HOWTO;
        if (button("Settings", bx, by - 272, bw / 2 - 6, bh)) { settingsBack = Scr.TITLE; scr = Scr.SETTINGS; }
        if (button("Quit", bx + bw / 2 + 6, by - 272, bw / 2 - 6, bh)) Gdx.app.exit();
        if (save.bestRound > 0) qText(f18, "Best: round " + save.bestRound + ", " + save.bestKills + " kills", W / 2, by - 300, GOLD, Align.center);
        flushUI();
        f110.getData().setScale(1);
    }

    void hostOnline() {
        try {
            Net.Host host = new Net.Host(7777);
            setSession(new Session.Remote("tcp://127.0.0.1:7777", save.name, save.chr, host));
        } catch (Exception e) {
            toast("Could not host on port 7777: " + e.getMessage());
        }
    }

    void toast(String s) { toast = s; toastT = 4; }

    void joinScreen(float W, float H) {
        panel(W / 2 - 330, H / 2 - 190, 660, 400);
        qText(f46, "Join a Game", W / 2, H / 2 + 180, Color.WHITE, Align.center);
        qText(f18, "Your name", W / 2 - 300, H / 2 + 110, GOLD, Align.left);
        textField("name", fieldName, W / 2 - 300, H / 2 + 50, 600);
        qText(f18, "Server (yourapp.fly.dev:7777 or 192.168.1.20:7777)", W / 2 - 300, H / 2 + 20, GOLD, Align.left);
        textField("server", fieldServer, W / 2 - 300, H / 2 - 40, 600);
        if (button("Connect", W / 2 - 300, H / 2 - 140, 290, 60)) {
            save.name = fieldName.toString().trim().isEmpty() ? "Player" : fieldName.toString().trim();
            save.server = fieldServer.toString().trim();
            save.save();
            setSession(new Session.Remote(save.server, save.name, save.chr, null));
        }
        if (button("Back", W / 2 + 10, H / 2 - 140, 290, 60)) scr = Scr.TITLE;
    }

    void howtoScreen(float W, float H) {
        panel(W / 2 - 520, 40, 1040, H - 80);
        qText(f46, "How To Play", W / 2, H - 70, Color.WHITE, Align.center);
        String[] lines = {
                "Big Blue and her husband Gary send wave after wave of cousins through the windows.",
                "If they carry off ALL of any one stash (Candy, Herbs, Molly's Bread) it's game over.",
                "Sticky Fingers and Gary go for the stash. Big Blue charges. Every 10th round they both show up.",
                "Points: hits, kills, headshots, boarding windows. Spend them on doors, guns, perks, traps.",
                "The Mystery Box (950) gives a random gun. Use it too much and it runs to another room.",
                "Molly's Oven (5000, in her bakery) bakes your gun: double damage, bigger mag.",
                "",
                "WASD move   Mouse look   Left click shoot   Space jump   Shift sprint",
                "E hold: repair window / revive   E tap: buy   R reload   1-3 / wheel / X swap weapons",
                "Q character power   V melee (pool noodle)   T Lego trap (400)   G Mousetrap XL (750)",
                "Tab scoreboard   Esc pause   F11 fullscreen",
                "",
                "Sam: Robot Buddy turret.   Jack: Yuri the cat claws 6 enemies.",
                "Juice: P.A. On Duty heals and revives everyone near him.   Molly: Fresh Loaf lure that explodes.",
                "",
                "Photos: sam.png etc. in faces/.  3D characters: bigblue.glb etc. in models/ (see CHARACTERS.md)."};
        for (int i = 0; i < lines.length; i++) qText(f18, lines[i], W / 2 - 490, H - 140 - i * 30, i >= 7 && i <= 10 ? GOLD : Color.WHITE, Align.left);
        if (button("Back", W / 2 - 120, 60, 240, 54)) scr = Scr.TITLE;
    }

    void settingsScreen(float W, float H) {
        panel(W / 2 - 360, 40, 720, H - 80);
        qText(f46, "Settings", W / 2, H - 70, Color.WHITE, Align.center);
        float y = H - 150, x = W / 2 - 320;
        y = slider("Sound effects", (int) (save.sfx * 100) + "%", x, y, () -> save.sfx = Math.max(0, save.sfx - 0.1f), () -> save.sfx = Math.min(1, save.sfx + 0.1f));
        y = toggle("Music", save.music, x, y, () -> save.music = !save.music);
        y = slider("Music volume", (int) (save.musicVol * 100) + "%", x, y, () -> save.musicVol = Math.max(0, save.musicVol - 0.1f), () -> save.musicVol = Math.min(1, save.musicVol + 0.1f));
        y = slider("Mouse sensitivity", String.format("%.1f", save.sens), x, y, () -> save.sens = Math.max(0.2f, save.sens - 0.1f), () -> save.sens = Math.min(4, save.sens + 0.1f));
        y = slider("Field of view", (int) save.fov + "", x, y, () -> save.fov = Math.max(60, save.fov - 5), () -> save.fov = Math.min(110, save.fov + 5));
        y = toggle("Invert mouse Y", save.invertY, x, y, () -> save.invertY = !save.invertY);
        y = toggle("Fullscreen (F11)", save.fullscreen, x, y, this::toggleFullscreen);
        y = toggle("Show FPS", save.showFps, x, y, () -> save.showFps = !save.showFps);
        y = toggle("Play intro cutscene", save.intro, x, y, () -> save.intro = !save.intro);
        qText(f18, "Name", x, y + 2, Color.WHITE, Align.left);
        textField("name", fieldName, x + 300, y - 26, 340);
        y -= 66;
        sfx.volume = save.sfx; sfx.musicVolume = save.musicVol; sfx.musicOn = save.music;
        cam.fieldOfView = save.fov;
        if (button("Back", W / 2 - 120, 60, 240, 54)) {
            save.name = fieldName.toString().trim().isEmpty() ? "Player" : fieldName.toString().trim();
            save.save();
            scr = settingsBack;
        }
    }

    float slider(String label, String val, float x, float y, Runnable minus, Runnable plus) {
        qText(f18, label, x, y + 2, Color.WHITE, Align.left);
        if (button("-", x + 300, y - 24, 60, 38)) minus.run();
        qText(f18, val, x + 430, y + 2, GOLD, Align.center);
        if (button("+", x + 500, y - 24, 60, 38)) plus.run();
        return y - 50;
    }

    float toggle(String label, boolean on, float x, float y, Runnable flip) {
        qText(f18, label, x, y + 2, Color.WHITE, Align.left);
        if (button(on ? "ON" : "OFF", x + 300, y - 24, 260, 38, on)) flip.run();
        return y - 50;
    }

    // =================================================================== game
    void renderGame(float dt) {
        Session s = session;
        s.update(dt);
        if (!s.ok() && s.house().players.isEmpty()) {
            beginUI();
            float W = ui.getWorldWidth(), H = ui.getWorldHeight();
            drawMenuBackdrop(W, H);
            panel(W / 2 - 360, H / 2 - 90, 720, 200);
            qText(f26, s.status(), W / 2, H / 2 + 60, Color.WHITE, Align.center);
            if (button("Back", W / 2 - 120, H / 2 - 70, 240, 54)) leaveGame();
            flushUI();
            return;
        }
        synchronized (s.lock()) {
            House h = s.house();
            if (s.myId() < 0 || h.find(s.myId()) == null) {
                beginUI();
                float W = ui.getWorldWidth(), H = ui.getWorldHeight();
                drawMenuBackdrop(W, H);
                panel(W / 2 - 300, H / 2 - 60, 600, 140);
                qText(f26, s.status(), W / 2, H / 2 + 40, Color.WHITE, Align.center);
                if (button("Cancel", W / 2 - 100, H / 2 - 40, 200, 50)) { leaveGame(); }
                flushUI();
                return;
            }
            if (h.phase != lastPhase) {
                phaseT = 0;
                if (h.phase == INTRO) { skipSent = false; sfx.music(null); }   // silent cutscene; music comes in on the title card
                if (h.phase == PLAYING) { sfx.music("game"); if (lastPhase == INTRO) sfx.play("ominous"); }
                if (h.phase == LOBBY) sfx.music("menu");
                if (h.phase == OVER) onGameOver(h);
                lastPhase = h.phase;
            }
            phaseT += dt;
            if (h.phase == LOBBY) { h.events.clear(); lobby(h, s); return; }
            if (h.phase == INTRO) {
                h.events.clear();
                if (!save.intro || argAutoplay) pressLatch |= P_SKIP;
                sendInput(s, h, dt, false);
                if ((pressLatch & P_SKIP) != 0) skipSent = true;
                pressLatch = 0;
                cutscene(h, dt);
                return;
            }
            if (!houseBuilt) buildHouse(h);
            Player me = h.find(s.myId());
            boolean active = h.phase == PLAYING && !paused && me.state != DEAD;
            Gdx.input.setCursorCatched(active || (h.phase == PLAYING && !paused));
            sendInput(s, h, dt, active);
            pressLatch = 0;
            handleEvents(h, me);
            draw3D(h, me, dt);
            hud(h, me, dt);
            if (paused) pauseMenu(h, s);
            if (h.phase == OVER) overScreen(h, s);
        }
    }

    void sendInput(Session s, House h, float dt, boolean active) {
        if (active) {
            float sens = 0.0026f * save.sens;
            yaw -= Gdx.input.getDeltaX() * sens;
            pitch -= Gdx.input.getDeltaY() * sens * (save.invertY ? -1 : 1);
            pitch = MathUtils.clamp(pitch, -1.4f, 1.4f);
            in.moveZ = (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.W) ? 1 : 0) - (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.S) ? 1 : 0);
            in.moveX = (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.D) ? 1 : 0) - (Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.A) ? 1 : 0);
            in.fire = Gdx.input.isButtonPressed(com.badlogic.gdx.Input.Buttons.LEFT);
            in.use = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.E) || Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.F);
            in.sprint = Gdx.input.isKeyPressed(com.badlogic.gdx.Input.Keys.SHIFT_LEFT);
        } else {
            in.moveX = 0; in.moveZ = 0; in.fire = false; in.use = false; in.sprint = false;
        }
        in.yaw = yaw; in.pitch = pitch;
        in.presses = active || h.phase == INTRO ? pressLatch : 0;
        if (h.phase == INTRO) in.presses &= P_SKIP;
        s.sendInput(in);
        in.presses = 0;
        if (argAutoplay && s instanceof Session.Local && h.find(s.myId()) != null) {
            // follow the autopilot's view
            Player me = h.find(s.myId());
            yaw = me.yaw; pitch = me.pitch;
        }
    }

    void onGameOver(House h) {
        sfx.play("gameover");
        Player me = h.find(session.myId());
        if (h.round > save.bestRound) save.bestRound = h.round;
        if (me != null && me.kills > save.bestKills) save.bestKills = me.kills;
        save.save();
        Gdx.input.setCursorCatched(false);
    }

    /** night ambient + moonlight + one warm ceiling light per room */
    Environment makeEnv(Art a) {
        Environment e = new Environment();
        e.set(new ColorAttribute(ColorAttribute.AmbientLight, AMBIENT, AMBIENT * 0.97f, AMBIENT * 1.05f, 1f));
        DirectionalLightEx moon = new DirectionalLightEx();
        moon.set(new Color(0.55f, 0.62f, 0.9f, 1), new Vector3(-0.35f, -1f, -0.25f), MOON);
        e.add(moon);
        if (a != null)
            for (float[] L : a.roomLights) {
                PointLightEx pl = new PointLightEx();
                pl.set(new Color(L[3], L[4], L[5], 1), new Vector3(L[0], L[1], L[2]), ROOM_LIGHT, 16f);
                e.add(pl);
            }
        return e;
    }

    static float AMBIENT = 0.22f, MOON = 0.8f, ROOM_LIGHT = 12f;
    static {
        String l = System.getenv("BB_LIGHT"); // debug: "ambient,moon,room"
        if (l != null) { String[] v = l.split(","); AMBIENT = Float.parseFloat(v[0]); MOON = Float.parseFloat(v[1]); ROOM_LIGHT = Float.parseFloat(v[2]); }
    }

    void buildHouse(House h) {
        art.buildHouse(h);
        env = makeEnv(art);
        if (cache != null) cache.dispose();
        cache = new ModelCache();
        cache.begin();
        cache.add(art.staticInst);
        cache.end();
        houseBuilt = true;
        Player me = h.find(session.myId());
        if (me != null) { yaw = me.yaw; pitch = 0; }
    }

    // =================================================================== lobby
    void lobby(House h, Session s) {
        Gdx.input.setCursorCatched(false);
        sfx.music("menu");
        beginUI();
        float W = ui.getWorldWidth(), H = ui.getWorldHeight();
        drawMenuBackdrop(W, H);
        boolean lead = s.isLeader();
        Player me = h.find(s.myId());
        panel(30, 30, W - 60, H - 60);
        qText(f46, s instanceof Session.Local ? "Solo Setup" : "Lobby", 60, H - 60, Color.WHITE, Align.left);
        if (s instanceof Session.Remote) {
            Session.Remote r = (Session.Remote) s;
            qText(f18, r.ownedHost != null ? "Hosting on port 7777. Friends join with your IP:7777" : "Connected to " + save.server,
                    W / 2 - 40, H - 52, GOLD, Align.center);
        }
        // character cards
        qText(f26, "Pick your character", 60, H - 104, GOLD, Align.left);
        float cw = (W - 160) / 4f;
        for (int c = 0; c < 4; c++) {
            float x = 60 + c * (cw + 13), y = H - 440;
            boolean sel = me != null && me.chr == c;
            Vector2 m = mouse();
            boolean hot = m.x > x && m.x < x + cw && m.y > y && m.y < y + 300;
            qRect(x - 4, y - 4, cw + 8, 308, sel ? GOLD : INK);
            qRect(x, y, cw, 300, hot ? new Color(0.18f, 0.22f, 0.45f, 1) : new Color(0.12f, 0.14f, 0.3f, 1));
            qImg(art.region(Art.CHAR_KEYS[c] + ((int) (time * 2) % 2)), x + cw / 2 - 75, y + 128, 80, 160, null);
            qImg(new TextureRegion(art.faces[c]), x + cw - 92, y + 206, 80, 80, null);
            qText(f26, CHAR_NAMES[c], x + 14, y + 122, Art.CHAR_COLORS[c], Align.left);
            qText(f18, POWER_NAMES[c], x + 14, y + 92, GOLD, Align.left);
            wrapText(POWER_DESC[c], x + 14, y + 66, cw - 24, 22);
            if (hot && clicked && h.phase == LOBBY) { s.cmd(Net.CMD_CHAR, c); save.chr = c; save.save(); sfx.play("click"); clicked = false; }
        }
        // players list
        float ly = H - 476;
        qText(f26, "In the house (" + h.players.size() + "/4)", 60, ly, GOLD, Align.left);
        for (int i = 0; i < h.players.size(); i++) {
            Player p = h.players.get(i);
            float y = ly - 36 - i * 32;
            qImg(new TextureRegion(art.faces[p.chr]), 60, y - 22, 28, 28, null);
            qText(f18, p.name + "  -  " + CHAR_NAMES[p.chr] + (p.bot ? "  (bot)" : "") + (p.id == s.myId() ? "  (you)" : ""), 98, y, Color.WHITE, Align.left);
        }
        // leader controls
        float rx = W / 2 + 20;
        qText(f26, "Difficulty", rx, ly, GOLD, Align.left);
        for (int d = 0; d < 4; d++)
            if (button(DIFF_NAMES[d], rx + d * 142, ly - 66, 134, 40, h.difficulty == d) && lead) { s.cmd(Net.CMD_DIFF, d); save.difficulty = d; save.save(); }
        qText(f26, "Modifiers", rx, ly - 92, GOLD, Align.left);
        for (int m = 0; m < MUT_NAMES.length; m++) {
            float bx = rx + (m % 3) * 190, by = ly - 152 - (m / 3) * 48;
            if (button(MUT_NAMES[m], bx, by, 182, 40, h.mutator(m)) && lead) { s.cmd(Net.CMD_MUT, m); save.mutators ^= 1 << m; save.save(); }
            Vector2 mm = mouse();
            if (mm.x > bx && mm.x < bx + 182 && mm.y > by && mm.y < by + 40) qText(f18, MUT_DESC[m], rx + 170, ly - 94, Color.WHITE, Align.left);
        }
        float by = H - 96;
        if (lead) {
            if (button("Add Bot", 60, 44, 180, 48)) s.cmd(Net.CMD_ADD_BOT, 0);
            if (button("Remove Bot", 252, 44, 180, 48)) s.cmd(Net.CMD_KICK_BOT, 0);
            if (button("START", W - 290, by, 220, 56)) s.cmd(Net.CMD_START, 0);
        } else qText(f26, "Waiting for the host to start...", W - 70, by - 20, GOLD, Align.right);
        if (button("Leave", W - 450, by, 150, 56)) { leaveGame(); }
        if (!s.ok()) qText(f18, s.status(), W / 2, 140, RED, Align.center);
        flushUI();
    }

    void wrapText(String s, float x, float y, float w, float lh) {
        String[] words = s.split(" ");
        StringBuilder line = new StringBuilder();
        for (String wd : words) {
            gl.setText(f18, line + wd + " ");
            if (gl.width > w && line.length() > 0) { qText(f18, line.toString(), x, y, Color.WHITE, Align.left); y -= lh; line.setLength(0); }
            line.append(wd).append(' ');
        }
        if (line.length() > 0) qText(f18, line.toString(), x, y, Color.WHITE, Align.left);
    }

    // =================================================================== cutscene
    static class Beat {
        float dur; float[] bg; String text; String big; Color bigCol; String[] actors; int[] anims;
        int scene; String sound;
        final ArrayList<String> voices = new ArrayList<>();
        final ArrayList<Float> voiceAt = new ArrayList<>();
        Beat(float dur, float[] bg, String text, String big, Color bigCol, String[] actors, int[] anims) {
            this.dur = dur; this.bg = bg; this.text = text; this.big = big; this.bigCol = bigCol; this.actors = actors; this.anims = anims;
        }
        Beat scene(int s) { scene = s; return this; }
        Beat snd(String s) { sound = s; return this; }
        /** play assets/voice/<id>.ogg|wav|mp3 this many seconds into the beat, if the file exists */
        Beat vo(String id, float at) { voices.add(id); voiceAt.add(at); return this; }
    }

    static final int A_BOUNCE = 0, A_SHAKE = 1, A_SLIDE_L = 2, A_SLIDE_R = 3, A_ZOOM = 4, A_CROWD = 5, A_POUNCE = 6, A_FLOAT = 7;
    static final int S_TRUCK = 1, S_KNOCK = 2, S_STUCK = 3, S_GROUP = 4;
    static final float[] DUSK = {0.95f, 0.5f, 0.25f}, NIGHT = {0.08f, 0.1f, 0.3f}, BLUE = {0.05f, 0.12f, 0.5f}, RED_BG = {0.45f, 0.06f, 0.08f},
            KITCHEN = {0.85f, 0.7f, 0.45f}, GREEN = {0.1f, 0.35f, 0.2f}, BLACK = {0.02f, 0.02f, 0.04f};
    static final String[] NONE = {};
    static final int[] NO_ANIM = {};

    final Beat[] beats = {
            new Beat(4.5f, DUSK, "Thanksgiving night. Juice's house.", null, null, new String[]{"face:2"}, new int[]{A_BOUNCE}).vo("narrator_01", 0.2f),
            new Beat(4.8f, KITCHEN, "Juice owns the finest candy, fresh herbs, and a loaf of Molly's legendary bread.", null, null,
                    new String[]{"face:2", "stash:0", "stash:1", "spr:loaf"}, new int[]{A_FLOAT, A_BOUNCE, A_BOUNCE, A_BOUNCE}).vo("narrator_02", 0.2f),
            new Beat(4.5f, KITCHEN, "He has never eaten dessert. Not once. He just... keeps it.", "?", GOLD, new String[]{"face:2"}, new int[]{A_ZOOM}).vo("narrator_03", 0.2f),
            new Beat(5f, BLUE, "Out past the county line, in a double-wide lit only by a blue bug zapper...", null, null,
                    new String[]{"spr:bigblue"}, new int[]{A_SLIDE_L}).vo("narrator_04", 0.2f),
            new Beat(4.4f, RED_BG, "BIG BLUE. Sunday dress. Curlers in. She was not invited to Thanksgiving.", "NOT INVITED", RED, new String[]{"face:5"}, new int[]{A_SHAKE}).snd("boss").vo("narrator_05", 0.5f),
            new Beat(4.6f, NIGHT, "Her husband GARY: \"Don't you worry, baby. I'll get you that bread.\"", null, null, new String[]{"spr:bigblue", "spr:gary"}, new int[]{A_FLOAT, A_BOUNCE}).snd("gary").vo("gary_01", 0.5f),
            new Beat(4.6f, NIGHT, "Gary called every cousin he has. Then their cousins.", null, null, new String[]{"crowd"}, new int[]{A_CROWD}).vo("narrator_06", 0.2f),
            // ---- the break-in
            new Beat(4.2f, NIGHT, "11:48 PM. Juice is counting the candy. Again.", null, null, NONE, NO_ANIM).scene(S_TRUCK).snd("engine").vo("narrator_07", 0.3f),
            new Beat(4.8f, BLACK, "", null, null, NONE, NO_ANIM).scene(S_KNOCK),
            new Beat(3.6f, RED_BG, "BIG BLUE: \"WHERE'S. THE. BREAD.\"", "WHERE'S THE BREAD?!", RED, new String[]{"face:5"}, new int[]{A_SHAKE}).vo("bigblue_01", 0.15f),
            new Beat(4.8f, BLACK, "Gary got stuck in the window. The cousins did not.   GARY: \"Baby? ...I'm stuck.\"", null, null, NONE, NO_ANIM).scene(S_STUCK).snd("gary").vo("narrator_08", 0.2f).vo("gary_02", 1.9f),
            new Beat(3.8f, KITCHEN, "JUICE: \"Not the candy.\"      MOLLY: \"Batter up.\"", null, null,
                    new String[]{"face:2", "stash:0", "face:3", "spr:loaf"}, new int[]{A_SHAKE, A_FLOAT, A_BOUNCE, A_POUNCE}).vo("juice_01", 0.2f).vo("molly_01", 2.5f),
            // ---- Left 4 Dead huddle
            new Beat(14.0f, BLACK, "", null, null, NONE, NO_ANIM).scene(S_GROUP)
                    .vo("jack_01", 0.4f).vo("sam_01", 4.4f).vo("molly_02", 5.9f).vo("juice_02", 9.6f),
            new Beat(9.5f, BLACK, "", "BIG BLUE'S REVENGE", GOLD, NONE, NO_ANIM),
    };
    static final String[] TAGLINES = {"Based on a true Thanksgiving.",
            "No loaves were harmed in the making of this game. Yet.",
            "Rated H for Hydrate."};
    int lastBeat = -1, typed;
    float prevBt;

    /** true once, on the frame the beat clock crosses `at` */
    boolean cue(float bt, float at) { return bt >= at && prevBt < at; }

    void cutscene(House h, float dt) {
        beginUI();
        float W = ui.getWorldWidth(), H = ui.getWorldHeight();
        float t = phaseT;
        int bi = 0;
        float acc = 0;
        while (bi < beats.length - 1 && t > acc + beats[bi].dur) { acc += beats[bi].dur; bi++; }
        Beat b = beats[bi];
        float bt = t - acc;
        if (bi != lastBeat) {
            lastBeat = bi; typed = 0; prevBt = -1;
            if (bi == beats.length - 1) { sfx.play("slam"); shake = 1; sfx.music("intro"); }
            else sfx.play("whoosh");
            if (b.sound != null) sfx.play(b.sound);
            if (b.big != null && bi != beats.length - 1 && b.sound == null) sfx.play("boss");
        }
        sceneCues(b.scene, bt);
        for (int i = 0; i < b.voices.size(); i++) if (cue(bt, b.voiceAt.get(i))) sfx.voice(b.voices.get(i));
        shake = Math.max(0, shake - dt * 1.5f);
        float sx = (MathUtils.random() - 0.5f) * shake * 30, sy = (MathUtils.random() - 0.5f) * shake * 30;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < 10; i++) {
            float k = i / 10f;
            shapes.setColor(b.bg[0] * (0.55f + k * 0.6f), b.bg[1] * (0.55f + k * 0.6f), b.bg[2] * (0.55f + k * 0.6f), 1);
            shapes.rect(0, H * k, W, H / 10f + 1);
        }
        if (b.scene == 0 && bi != beats.length - 1) { // comic speed lines
            shapes.setColor(1, 1, 1, 0.07f);
            for (int i = 0; i < 24; i++) {
                float a = i / 24f * MathUtils.PI2 + time * 0.2f;
                shapes.triangle(W / 2, H / 2 + 40, W / 2 + MathUtils.cos(a) * 1400, H / 2 + MathUtils.sin(a) * 1400,
                        W / 2 + MathUtils.cos(a + 0.08f) * 1400, H / 2 + MathUtils.sin(a + 0.08f) * 1400);
            }
        }
        if (b.scene != 0) sceneShapes(b.scene, bt, W, H, sx, sy);
        // letterbox
        shapes.setColor(0, 0, 0, 1);
        shapes.rect(0, 0, W, 120);
        shapes.rect(0, H - 50, W, 50);
        shapes.end();
        batch.begin();
        for (int i = 0; i < b.actors.length; i++) drawActor(b.actors[i], b.anims[i], i, b.actors.length, bt, b.dur, W, H, sx, sy);
        if (b.scene != 0) sceneBatch(b.scene, bt, W, H, sx, sy);
        if (b.big != null) {
            float pop = Math.min(1, bt * 3);
            float scale = bi == beats.length - 1 ? 0.6f + 0.4f * Interp(pop) : Interp(pop);
            BitmapFont f = f110;
            f.getData().setScale(scale * (b.big.length() > 12 ? 0.85f : 1f));
            f.setColor(b.bigCol);
            gl.setText(f, b.big);
            float yy = bi == beats.length - 1 ? H / 2 + 70 : H - 70;
            f.draw(batch, b.big, W / 2 - gl.width / 2 + sx, yy + sy);
            f.getData().setScale(1);
            if (bi == beats.length - 1 && bt > 1.2f) {
                f26.setColor(Color.WHITE);
                String sub = "Round 1. It's gonna be a long night.";
                gl.setText(f26, sub);
                f26.draw(batch, sub, W / 2 - gl.width / 2, H / 2 - 70);
            }
            if (bi == beats.length - 1) { // joke taglines fade in under the title
                for (int i = 0; i < TAGLINES.length; i++) {
                    float a = MathUtils.clamp((bt - 3.2f - i * 2.2f) * 1.5f, 0, 1);
                    if (a <= 0) continue;
                    f18.setColor(0.8f, 0.8f, 0.8f, a);
                    gl.setText(f18, TAGLINES[i]);
                    f18.draw(batch, TAGLINES[i], W / 2 - gl.width / 2, H / 2 - 125 - i * 34);
                }
            }
        }
        // typed caption
        int n = Math.min(b.text.length(), (int) (bt * 45));
        if (n > typed) { if ((n / 3) != (typed / 3)) sfx.play("type", 0.5f, 0, 1); typed = n; }
        f26.setColor(Color.WHITE);
        f26.draw(batch, b.text.substring(0, n), 80, 80, W - 160, Align.center, true);
        f18.setColor(new Color(1, 1, 1, 0.6f));
        String hint = skipSent ? (h.players.size() > 1 ? "Waiting for everyone to skip..." : "") : "SPACE / click to skip";
        f18.draw(batch, hint, W - 20 - 300, H - 18, 300, Align.right, false);
        batch.end();
        prevBt = bt;
    }

    // ---- break-in scenes ------------------------------------------------
    static final float KNOCK1 = 0.45f, KNOCK2 = 1.15f, BURST = 2.0f;
    static final float[][] GROUP_LINES = { // start time, character, line
            {0.4f, JACK}, {4.4f, SAM}, {5.9f, MOLLY}, {9.6f, JUICE}};
    static final String[] GROUP_TEXT = {"...So that was Big Blue.", "Welp.",
            "If anyone touches the bread, I'm not reviving them.", "Everybody hydrate. It's gonna be a long night."};

    void sceneCues(int scene, float bt) {
        switch (scene) {
            case S_TRUCK:
                if (cue(bt, 2.7f)) sfx.play("honk");
                break;
            case S_KNOCK:
                if (cue(bt, KNOCK1) || cue(bt, KNOCK2)) { sfx.play("knock"); shake = Math.max(shake, 0.25f); }
                if (cue(bt, BURST)) { sfx.play("explode"); sfx.play("board_break"); shake = 1.3f; }
                if (cue(bt, BURST + 0.7f)) sfx.play("boss");
                break;
            case S_STUCK:
                if (cue(bt, 1.6f)) sfx.play("groan1");
                if (cue(bt, 2.8f)) sfx.play("groan2");
                break;
            case S_GROUP:
                if (cue(bt, 9.6f)) sfx.play("reload");
                if (cue(bt, 12.0f)) sfx.play("round_start");
                break;
        }
    }

    void sceneShapes(int scene, float bt, float W, float H, float sx, float sy) {
        switch (scene) {
            case S_TRUCK: {
                // yard, house, lit windows, front door
                shapes.setColor(0.07f, 0.16f, 0.08f, 1); shapes.rect(0, 120, W, H * 0.22f);
                float hx = W * 0.46f, hy = 120 + H * 0.14f, hw = W * 0.5f, hh = H * 0.3f;
                shapes.setColor(0.42f, 0.36f, 0.3f, 1); shapes.rect(hx, hy, hw, hh);
                shapes.setColor(0.25f, 0.13f, 0.11f, 1); shapes.triangle(hx - 30, hy + hh, hx + hw + 30, hy + hh, hx + hw / 2, hy + hh + 120);
                float fl = 0.85f + 0.15f * MathUtils.sin(time * 9);
                shapes.setColor(1f * fl, 0.82f * fl, 0.4f * fl, 1);
                shapes.rect(hx + 40, hy + 70, 90, 70); shapes.rect(hx + hw - 130, hy + 70, 90, 70);
                shapes.setColor(0.35f, 0.2f, 0.1f, 1); shapes.rect(hx + hw / 2 - 40, hy, 80, 140);
                shapes.setColor(1, 0.95f, 0.6f, 0.9f); shapes.circle(hx + hw / 2 - 60, hy + 130, 7);
                // the truck rolls in and stops
                float k = Math.min(1, bt / 2.2f);
                k = 1 - (1 - k) * (1 - k) * (1 - k);
                float tx = -420 + k * (W * 0.06f + 420), ty = 150 + (k >= 1 ? MathUtils.sin(time * 40) * 1.5f : 0);
                shapes.setColor(1f, 0.95f, 0.6f, 0.16f);
                shapes.triangle(tx + 320, ty + 50, tx + 1000, ty - 30, tx + 1000, ty + 170);
                shapes.setColor(0.12f, 0.22f, 0.6f, 1);
                shapes.rect(tx, ty + 20, 330, 70);
                shapes.rect(tx + 170, ty + 90, 120, 65);
                shapes.setColor(0.6f, 0.75f, 0.9f, 1); shapes.rect(tx + 200, ty + 100, 70, 45);
                shapes.setColor(0.9f, 0.9f, 0.9f, 1); shapes.rect(tx + 320, ty + 30, 14, 40); // grille
                shapes.setColor(1f, 0.97f, 0.7f, 1); shapes.circle(tx + 330, ty + 70, 11);
                shapes.setColor(0.05f, 0.05f, 0.05f, 1); shapes.circle(tx + 70, ty + 20, 30); shapes.circle(tx + 255, ty + 20, 30);
                shapes.setColor(0.5f, 0.5f, 0.55f, 1); shapes.circle(tx + 70, ty + 20, 12); shapes.circle(tx + 255, ty + 20, 12);
                break;
            }
            case S_KNOCK: {
                // siding
                shapes.setColor(0.55f, 0.48f, 0.4f, 1); shapes.rect(0, 120, W, H - 170);
                shapes.setColor(0.45f, 0.39f, 0.32f, 1);
                for (float y = 140; y < H - 50; y += 34) shapes.rect(0, y, W, 4);
                float dx = W * 0.36f, dw = W * 0.28f, dy = 120, dh = H - 210;
                shapes.setColor(0.25f, 0.18f, 0.12f, 1); shapes.rect(dx - 22, dy, dw + 44, dh + 22); // frame
                // porch light
                shapes.setColor(1f, 0.85f, 0.4f, 0.12f); shapes.circle(dx - 90, dy + dh - 40, 120);
                shapes.setColor(1f, 0.9f, 0.55f, 1); shapes.circle(dx - 90, dy + dh - 40, 16);
                if (bt < BURST) {
                    float jig = 0;
                    if (bt > KNOCK1 && bt < KNOCK1 + 0.18f) jig = MathUtils.sin(bt * 140) * 6;
                    if (bt > KNOCK2 && bt < KNOCK2 + 0.18f) jig = MathUtils.sin(bt * 140) * 9;
                    shapes.setColor(0.42f, 0.24f, 0.12f, 1); shapes.rect(dx + jig, dy, dw, dh);
                    shapes.setColor(0.34f, 0.19f, 0.09f, 1);
                    shapes.rect(dx + jig + 30, dy + dh * 0.55f, dw - 60, dh * 0.38f);
                    shapes.rect(dx + jig + 30, dy + 30, dw - 60, dh * 0.42f);
                    shapes.setColor(0.95f, 0.78f, 0.3f, 1); shapes.circle(dx + jig + dw - 40, dy + dh * 0.48f, 12);
                } else {
                    // the doorway, blown open, headlights behind her
                    shapes.setColor(1f, 0.96f, 0.8f, 1); shapes.rect(dx, dy, dw, dh);
                    shapes.setColor(1f, 0.95f, 0.7f, 0.25f * Math.max(0, 1 - (bt - BURST)));
                    shapes.rect(0, 120, W, H - 170); // flash
                }
                break;
            }
            case S_STUCK: {
                shapes.setColor(0.7f, 0.58f, 0.42f, 1); shapes.rect(0, 120, W, H - 170); // living room wall
                shapes.setColor(0.42f, 0.27f, 0.15f, 1); shapes.rect(0, 120, W, 60); // floor
                float wx = W * 0.38f, wy = 300, ww = 380, wh = 270;
                shapes.setColor(0.04f, 0.06f, 0.16f, 1); shapes.rect(wx, wy, ww, wh); // night outside the window
                shapes.setColor(0.85f, 0.85f, 0.82f, 1); shapes.rect(wx - 18, wy + wh, ww + 36, 16);
                break;
            }
            case S_GROUP: {
                // dim living room, boarded window with moonlight behind the four of them
                shapes.setColor(0.28f, 0.2f, 0.15f, 1); shapes.rect(0, 120, W, H - 170);
                shapes.setColor(0.2f, 0.13f, 0.08f, 1); shapes.rect(0, 120, W, 70);
                float wx = W / 2 - 200, wy = 330;
                shapes.setColor(0.25f, 0.33f, 0.55f, 1); shapes.rect(wx, wy, 400, 230);
                shapes.setColor(0.5f, 0.6f, 0.85f, 0.10f); shapes.triangle(wx, wy, wx + 400, wy, W / 2, 120);
                shapes.setColor(0.5f, 0.33f, 0.16f, 1);
                for (int i = 0; i < 4; i++) shapes.rect(wx - 20, wy + 25 + i * 52, 220, 13, 440, 26, 1, 1, (i % 2 == 0 ? 4 : -5));
                float fl = 0.75f + 0.25f * MathUtils.sin(time * 13) * MathUtils.sin(time * 3.1f);
                shapes.setColor(1f, 0.75f, 0.35f, 0.10f * fl); shapes.circle(140, H - 160, 260);
                shapes.setColor(1f, 0.85f, 0.5f, fl); shapes.circle(140, H - 160, 14);
                break;
            }
        }
    }

    void wrect(float x, float y, float w, float h, Color c, float deg) {
        batch.setColor(c);
        batch.draw(whiteRegion(), x, y, w / 2, h / 2, w, h, 1, 1, deg);
        batch.setColor(Color.WHITE);
    }

    TextureRegion whiteTR;

    TextureRegion whiteRegion() {
        if (whiteTR == null || whiteTR.getTexture() != art.white) whiteTR = new TextureRegion(art.white);
        return whiteTR;
    }

    void sceneBatch(int scene, float bt, float W, float H, float sx, float sy) {
        switch (scene) {
            case S_KNOCK: {
                float dx = W * 0.36f, dw = W * 0.28f, dy = 120, dh = H - 210;
                f110.getData().setScale(0.9f);
                if (bt > KNOCK1 && bt < BURST) { f110.setColor(Color.WHITE); f110.draw(batch, "KNOCK", W * 0.05f + sx, H * 0.7f + sy); }
                if (bt > KNOCK2 && bt < BURST) { f110.setColor(Color.WHITE); f110.draw(batch, "KNOCK", W * 0.62f + sx, H * 0.45f + sy); }
                f110.getData().setScale(1);
                if (bt >= BURST) {
                    float e = bt - BURST;
                    // Big Blue fills the doorway: a silhouette first, then the dress shows
                    float pop = Interp(Math.min(1, e * 2.5f));
                    float c = Math.min(1, Math.max(0, (e - 0.35f) * 2.5f));
                    TextureRegion tr = art.region("bigblue" + ((int) (time * 3) % 2));
                    float hgt = (dh + 60) * pop, wdt = hgt * 0.75f;
                    batch.setColor(c, c, c, 1);
                    batch.draw(tr, dx + dw / 2 - wdt / 2 + sx, dy - 10 + sy, wdt, hgt);
                    batch.setColor(Color.WHITE);
                    // door chunks flying at the camera
                    for (int i = 0; i < 22; i++) {
                        float a = (i * 137.5f) % 360 * MathUtils.degRad, sp = 380 + (i * 53) % 420;
                        float px = dx + dw / 2 + MathUtils.cos(a) * sp * e, py = dy + dh / 2 + MathUtils.sin(a) * sp * e + 180 * e - 520 * e * e;
                        float sz = (30 + (i * 31) % 70) * (1 + e * 1.4f);
                        wrect(px + sx, py + sy, sz, sz * 0.35f, new Color(0.42f, 0.24f, 0.12f, 1), e * (200 + i * 40));
                    }
                }
                break;
            }
            case S_STUCK: {
                float wx = W * 0.38f, wy = 300, ww = 380;
                // Gary, wedged at the belly, wiggling
                float wig = MathUtils.sin(time * 9) * 5;
                TextureRegion gr = art.region("gary" + ((int) (time * 4) % 2));
                float gh = 430, gw = gh * 0.625f;
                batch.draw(gr, wx + ww / 2 - gw / 2 + wig + sx, wy - gh * 0.45f + sy, gw / 2, gh * 0.45f, gw, gh, 1, 1, wig * 0.8f);
                // wall and sill in front of his legs, broken planks
                Color wall = new Color(0.7f, 0.58f, 0.42f, 1);
                wrect(wx - 30, 180, ww + 60, wy - 180, wall, 0);
                wrect(wx - 18, wy - 14, ww + 36, 18, new Color(0.9f, 0.9f, 0.87f, 1), 0);
                wrect(wx + 10, wy + 180, 150, 22, new Color(0.55f, 0.36f, 0.18f, 1), 28);
                wrect(wx + ww - 150, wy + 120, 140, 22, new Color(0.55f, 0.36f, 0.18f, 1), -35);
                // cousins pouring past
                for (int i = 0; i < 9; i++) {
                    float x = W + 200 - ((bt * 520 + i * 250) % (W + 420));
                    float bob = Math.abs(MathUtils.sin(time * 9 + i)) * 10;
                    batch.draw(art.region("goon" + ((int) (time * 6 + i) % 2)), x + sx, 115 + bob + sy, 150, 300);
                }
                break;
            }
            case S_GROUP: {
                // the four of them, Left 4 Dead style, slow push-in
                float s = 1 + bt * 0.014f;
                int[] order = {MOLLY, JUICE, SAM, JACK};
                float[] tall = {0.94f, 1.07f, 0.98f, 1f};
                int speaking = -1;
                for (int i = 0; i < GROUP_LINES.length; i++) if (bt >= GROUP_LINES[i][0]) speaking = (int) GROUP_LINES[i][1];
                for (int i = 0; i < 4; i++) {
                    int c = order[i];
                    float hgt = 470 * s * tall[i], wdt = hgt * 0.5f;
                    float x = W / 2 + (i - 1.5f) * 270 * s - wdt / 2;
                    float y = 118 - (s - 1) * 260;
                    float bob = c == speaking ? Math.abs(MathUtils.sin(bt * 9)) * 7 : MathUtils.sin(time * 1.5f + i) * 2;
                    float lit = c == speaking ? 1f : 0.78f;
                    batch.setColor(lit, lit * 0.95f, lit * 0.9f, 1);
                    batch.draw(art.region(Art.CHAR_KEYS[c] + "0"), x + sx, y + bob + sy, wdt, hgt);
                }
                batch.setColor(Color.WHITE);
                // subtitles: NAME in their colour, then the line
                for (int i = GROUP_LINES.length - 1; i >= 0; i--) {
                    if (bt < GROUP_LINES[i][0]) continue;
                    int c = (int) GROUP_LINES[i][1];
                    String name = CHAR_NAMES[c].toUpperCase() + ":  ", line = GROUP_TEXT[i];
                    int n = Math.min(line.length(), (int) ((bt - GROUP_LINES[i][0]) * 40));
                    gl.setText(f26, name + line);
                    float x0 = W / 2 - gl.width / 2;
                    f26.setColor(Art.CHAR_COLORS[c]);
                    f26.draw(batch, name, x0, 78);
                    gl.setText(f26, name);
                    f26.setColor(Color.WHITE);
                    f26.draw(batch, line.substring(0, n), x0 + gl.width, 78);
                    break;
                }
                break;
            }
        }
    }

    static float Interp(float p) { // overshoot pop
        float s = 1.70158f * 1.5f;
        p -= 1;
        return p * p * ((s + 1) * p + s) + 1;
    }

    void drawActor(String a, int anim, int idx, int count, float bt, float dur, float W, float H, float sx, float sy) {
        float cx = W / 2 + (idx - (count - 1) / 2f) * 330, cy = H / 2 + 20;
        float size = 300;
        TextureRegion tr;
        if (a.startsWith("face:")) tr = new TextureRegion(art.faces[Integer.parseInt(a.substring(5))]);
        else if (a.startsWith("stash:")) { tr = art.region("dot"); size = 150; batch.setColor(Art.STASH_COLORS[Integer.parseInt(a.substring(6))]); }
        else if (a.equals("crowd")) {
            int n = Math.min(40, 1 + (int) (bt * 9));
            for (int i = 0; i < n; i++) {
                float x = (i * 137) % W, y = 120 + ((i * 71) % 220);
                batch.draw(art.region("goon" + ((int) (time * 4 + i) % 2)), x - 50 + sx, y + sy + MathUtils.sin(time * 6 + i) * 6, 100, 200);
            }
            batch.draw(art.region("gary" + ((int) (time * 4) % 2)), W / 2 - 80 + sx, 140 + sy, 160, 320);
            return;
        } else {
            String k = a.substring(4);
            boolean anim2 = k.equals("bigblue") || k.equals("gary") || k.equals("yuri");
            tr = art.region(anim2 ? k + ((int) (time * 3) % 2) : k);
            if (k.equals("bigblue")) size = 470;
            if (k.equals("loaf")) size = 220;
        }
        float w = size * tr.getRegionWidth() / (float) Math.max(tr.getRegionWidth(), tr.getRegionHeight());
        float h = size * tr.getRegionHeight() / (float) Math.max(tr.getRegionWidth(), tr.getRegionHeight());
        float x = cx, y = cy, sc = 1;
        switch (anim) {
            case A_BOUNCE: y += Math.abs(MathUtils.sin(bt * 5)) * 30; sc = Interp(Math.min(1, bt * 3)); break;
            case A_SHAKE: x += MathUtils.sin(bt * 60) * 10; y += MathUtils.cos(bt * 47) * 6; sc = 1 + bt * 0.06f; break;
            case A_SLIDE_L: x = W + 300 - Math.min(1, bt / 1.6f) * (W / 2 + 300); y -= 20; break;
            case A_SLIDE_R: x = -300 + Math.min(1, bt / 1.6f) * (W / 2 + 300); break;
            case A_ZOOM: sc = 0.7f + bt * 0.18f; break;
            case A_POUNCE: { float p = (bt % 1.2f) / 1.2f; x += (p - 0.5f) * 300; y += MathUtils.sin(p * MathUtils.PI) * 160 - 60; break; }
            case A_FLOAT: y += MathUtils.sin(bt * 2 + idx) * 14; break;
        }
        batch.draw(tr, x - w * sc / 2 + sx, y - h * sc / 2 + sy, w * sc, h * sc);
        batch.setColor(Color.WHITE);
    }

    // =================================================================== events -> juice
    void handleEvents(House h, Player me) {
        int myId = me.id;
        sfx.lx = me.x; sfx.lz = me.z; sfx.lyaw = yaw;
        for (Event e : h.events) {
            int pid = e.a / 16, sub = e.a % 16;
            switch (e.type) {
                case EV_SHOT:
                    if (pid == myId) { recoil = 1; sfx.play(gunSound(sub), 0.8f, 0, 1); }
                    else sfx.at(gunSound(sub), e.x, e.z, 0.7f);
                    break;
                case EV_BLOW: case EV_GLITTER:
                    if (pid == myId) recoil = Math.max(recoil, 0.4f);
                    if (pid == myId || Math.random() < 0.3) sfx.at(e.type == EV_BLOW ? "blower" : "glitter", e.x, e.z, 0.6f);
                    coneParticles(h, h.find(pid), e.type == EV_BLOW);
                    break;
                case EV_HIT:
                    burst(e.x, e.y, e.z, e.a == 1 ? 10 : 5, e.a == 1 ? GOLD : new Color(0.55f, 0.9f, 0.4f, 1), 2.5f, "star");
                    if (recoil > 0.3f || meleeAnim > 0) hitMarker = e.a == 1 ? 0.35f : 0.2f;
                    sfx.at(e.a == 1 ? "headshot" : e.a == 2 ? "melee" : "hit", e.x, e.z, 0.6f);
                    break;
                case EV_WALL_HIT: burst(e.x, e.y, e.z, 3, Art.WEAPON_COLORS[Math.min(8, e.a)], 1.5f, "dot"); break;
                case EV_KILL: {
                    Color col = e.a == E_BIGBLUE || e.a == E_BRUTE ? new Color(0.3f, 0.4f, 1f, 1) : e.a == E_SUGAR ? new Color(1f, 0.5f, 0.8f, 1)
                            : e.a == E_GARY ? new Color(0.6f, 0.4f, 0.2f, 1) : new Color(0.5f, 0.85f, 0.4f, 1);
                    burst(e.x, e.y, e.z, 18, col, 4f, "dot");
                    burst(e.x, e.y, e.z, 6, Color.WHITE, 3f, "star");
                    sfx.at("kill", e.x, e.z, 0.8f);
                    break;
                }
                case EV_HEADSHOT: if (e.a == myId) popup("HEADSHOT", GOLD); break;
                case EV_HURT:
                    if (e.a == myId) { hurtFlash = 1; shake = Math.max(shake, 0.45f); sfx.play("hurt"); }
                    break;
                case EV_DOWNED: {
                    Player p = h.find(e.a);
                    sfx.at("downed", e.x, e.z, 1);
                    if (e.a == myId) banner("YOU'RE DOWN", "Hold on. Someone hold E on you." , RED, 3);
                    else if (p != null) feed(p.name + " is down! Hold E on them to revive.");
                    break;
                }
                case EV_REVIVED: { Player p = h.find(e.a); sfx.at("revive", e.x, e.z, 1); if (p != null && e.a != myId) feed(p.name + " is back up"); break; }
                case EV_DEAD: { Player p = h.find(e.a); sfx.play("dead"); if (p != null) feed(p.name + " bled out. Back next round."); break; }
                case EV_BOARD_BREAK: burst(e.x, e.y, e.z, 6, new Color(0.65f, 0.45f, 0.22f, 1), 3, "splinter"); sfx.at("board_break", e.x, e.z, 0.8f); break;
                case EV_BOARD_FIX: sfx.at("board_fix", e.x, e.z, 0.8f); break;
                case EV_DOOR: {
                    sfx.at("door", e.x, e.z, 1);
                    House.Door d = null;
                    for (House.Door dd : h.doors) if (dd.id == e.a) d = dd;
                    if (d != null) banner(ROOM_NAMES[d.room].toUpperCase() + " OPEN", "More windows, more problems", Color.WHITE, 2.2f);
                    break;
                }
                case EV_BUY: if (pid == myId) { sfx.play("buy"); popup(W_NAME[sub], Color.WHITE); } break;
                case EV_NO_MONEY: if (e.a == myId) { sfx.play("nomoney"); popup("Not enough points", RED); } break;
                case EV_PERK: if (pid == myId) { sfx.play("perk"); banner(PERK_NAMES[sub].toUpperCase(), PERK_DESC[sub], Art.PERK_COLORS[sub], 2.5f); } break;
                case EV_OVEN: if (pid == myId) { sfx.play("oven"); banner("FRESHLY BAKED " + W_NAME[sub].toUpperCase(), "Double damage, bigger mag", GOLD, 2.8f); } break;
                case EV_BOX_OPEN: sfx.at("box_open", e.x, e.z, 1); break;
                case EV_BOX_RESULT: sfx.at("box_result", e.x, e.z, 1); break;
                case EV_BOX_TAKE: if (pid == myId) { sfx.play("buy"); banner(W_NAME[sub].toUpperCase(), "From the Mystery Box", Art.WEAPON_COLORS[sub], 2f); } break;
                case EV_BOX_MOVE: sfx.play("box_move"); banner("THE BOX GOT SCARED", "Big Blue hollered at it. It moved to another room. Refunded.", new Color(0.4f, 0.6f, 1, 1), 3); break;
                case EV_EXPLODE: {
                    boolean loaf = e.a == 2;
                    burst(e.x, e.y, e.z, 34, loaf ? new Color(0.9f, 0.7f, 0.4f, 1) : new Color(1f, 0.6f, 0.15f, 1), 7, "dot");
                    burst(e.x, e.y, e.z, 12, Color.WHITE, 5, "star");
                    float d = (float) Math.sqrt(dist2(me.x, me.z, e.x, e.z));
                    shake = Math.max(shake, Math.max(0, 1 - d / 14));
                    sfx.at(loaf ? "loaf_boom" : "explode", e.x, e.z, 1);
                    break;
                }
                case EV_PU_SPAWN: sfx.at("pu_spawn", e.x, e.z, 1); break;
                case EV_PU_GRAB: sfx.play("pu_grab"); banner(PU_NAMES[e.a], PU_DESC[e.a], Art.PU_COLORS[e.a].cpy().add(0.3f, 0.3f, 0.3f, 0), 2.5f); break;
                case EV_ROUND_START:
                    sfx.play("round_start");
                    if (e.a > 1) banner("ROUND " + e.a, roundFlavor(e.a), RED, 3);
                    break;
                case EV_ROUND_END: sfx.play("round_end"); feed("Round " + e.a + " cleared. Stashes restocked a little."); break;
                case EV_LOOT_STOLEN: sfx.play("loot_stolen"); banner("THEY GRABBED THE " + STASH_NAMES[e.a].toUpperCase() + "!", "Kill the thief before it reaches a window", Art.STASH_COLORS[e.a], 2.5f); break;
                case EV_LOOT_ESCAPED: sfx.play("loot_escaped"); feed("A thief escaped with the " + STASH_NAMES[e.a] + "."); break;
                case EV_LOOT_RETURNED: sfx.play("loot_returned"); popup(STASH_NAMES[e.a] + " recovered", Art.STASH_COLORS[e.a]); break;
                case EV_BOSS:
                    if (e.a == E_BIGBLUE) { sfx.play("boss"); banner(h.round % 10 == 0 ? "THE HAPPY COUPLE" : "BIG BLUE IS HERE", h.round % 10 == 0 ? "Big Blue AND Gary. Date night." : "She charges. Get out of the way.", new Color(0.3f, 0.5f, 1, 1), 3.5f); shake = 0.6f; }
                    else if (e.a == E_GARY) { sfx.play("gary"); if (h.round % 10 != 0) banner("GARY'S HERE", "Big Blue's husband. He's going for the stash.", new Color(0.85f, 0.3f, 0.25f, 1), 3.5f); }
                    else banner((e.a - 100 == E_BIGBLUE ? "BIG BLUE" : "GARY") + " DOWN", e.a - 100 == E_GARY ? "Big Blue is gonna be mad. +500 each" : "+500 for everyone", GOLD, 3);
                    break;
                case EV_POWER: {
                    int chr = e.a / 16, who = e.a % 16;
                    String[] snd = {"robot", "yuri", "heal", "loaf"};
                    sfx.at(snd[chr], e.x, e.z, 1);
                    if (chr == JUICE) burst(e.x, 1.2f, e.z, 30, new Color(0.4f, 1f, 0.6f, 1), 6, "star");
                    if (who == myId) banner(POWER_NAMES[chr].toUpperCase(), POWER_DESC[chr], Art.CHAR_COLORS[chr], 1.8f);
                    break;
                }
                case EV_CLAW: sfx.at("claw", e.x, e.z, 0.9f); burst(e.x, e.y, e.z, 8, Color.WHITE, 4, "splinter"); break;
                case EV_TURRET: sfx.at("turret", e.x, e.z, 0.5f); break;
                case EV_TRAP_PLACE: sfx.at(e.a == 2 ? "loaf" : "trap_place", e.x, e.z, 0.9f); break;
                case EV_TRAP_SNAP: sfx.at("trap_snap", e.x, e.z, 1); burst(e.x, 0.4f, e.z, 10, Color.YELLOW, 3, "star"); break;
                case EV_MELEE: if (e.a == myId) { meleeAnim = 1; sfx.play("whoosh", 0.5f, 0, 1.4f); } break;
                case EV_GROAN: {
                    String g = e.a == E_SUGAR ? "sugar" : e.a == E_GARY ? "gary" : e.a == E_BIGBLUE ? "charge" : "groan" + (1 + (int) (Math.random() * 3));
                    sfx.at(g, e.x, e.z, 0.6f);
                    break;
                }
                case EV_JUMP: if (e.a == myId) sfx.play("jump", 0.4f, 0, 1); break;
                case EV_ZAP: burst(e.x, e.y, e.z, 8, new Color(0.4f, 1f, 1f, 1), 3, "star"); sfx.at("zap", e.x, e.z, 0.5f); break;
                case EV_CHARGE: sfx.at("charge", e.x, e.z, 1); shake = Math.max(shake, 0.3f); break;
                case EV_RELOAD: if (pid == myId) sfx.play("reload"); break;
                case EV_EMPTY: if (e.a == myId) sfx.play("empty"); break;
                case EV_GAME_OVER: break;
            }
        }
        h.events.clear();
        if (lastPoints >= 0 && me.points != lastPoints) {
            int d = me.points - lastPoints;
            if (d > 0) popup("+" + d, GOLD);
        }
        lastPoints = me.points;
    }

    String roundFlavor(int r) {
        if (r % 10 == 0) return "Big Blue and Gary. Together.";
        if (r % 5 == 0) return "Big Blue's coming";
        if (r % 5 == 3) return "Gary's coming";
        String[] f = {"Gary's cousins brought their cousins", "Somebody check the windows", "Is that a truck bed full of cousins?", "Juice still hasn't eaten dessert",
                "The candy is not safe", "Molly is watching", "Yuri is hungry", "Big Blue is on the phone with somebody"};
        return f[r % f.length];
    }

    String gunSound(int w) { return new String[]{"sling", "nerf", "soaker", "paintball", "blower", "potato", "turkey", "zap", "glitter"}[Math.min(8, w)]; }

    void banner(String t, String sub, Color c, float dur) {
        Banner b = new Banner();
        b.text = t; b.sub = sub; b.col = c; b.t = 0; b.max = dur;
        if (banners.size() > 2) banners.remove(0);
        banners.add(b);
    }

    void popup(String t, Color c) {
        if (t.startsWith("+") && !popups.isEmpty()) {
            Popup last = popups.get(popups.size() - 1);
            if (last.text.startsWith("+") && last.t < 0.35f) {
                last.text = "+" + (Integer.parseInt(last.text.substring(1)) + Integer.parseInt(t.substring(1)));
                return;
            }
        }
        Popup p = new Popup();
        p.text = t; p.col = c; p.dx = MathUtils.random(-30, 30);
        popups.add(p);
        if (popups.size() > 8) popups.remove(0);
    }

    void feed(String s) {
        feed.add(s); feedT.add(6f);
        if (feed.size() > 5) { feed.remove(0); feedT.remove(0); }
    }

    void burst(float x, float y, float z, int n, Color c, float speed, String tex) {
        for (int i = 0; i < n; i++) {
            if (parts.size() > 600) parts.remove(0);
            Part p = new Part();
            p.x = x; p.y = y; p.z = z;
            p.vx = MathUtils.random(-1f, 1f) * speed; p.vy = MathUtils.random(0.2f, 1.2f) * speed; p.vz = MathUtils.random(-1f, 1f) * speed;
            p.life = p.max = MathUtils.random(0.4f, 0.9f);
            p.size = tex.equals("star") ? 0.22f : tex.equals("splinter") ? 0.35f : MathUtils.random(0.08f, 0.2f);
            p.grav = 9;
            p.col.set(c);
            p.tex = tex;
            parts.add(p);
        }
    }

    void coneParticles(House h, Player p, boolean blower) {
        if (p == null) return;
        float cp = MathUtils.cos(p.pitch);
        float dx = MathUtils.sin(p.yaw) * cp, dy = MathUtils.sin(p.pitch), dz = MathUtils.cos(p.yaw) * cp;
        for (int i = 0; i < (blower ? 3 : 14); i++) {
            Part q = new Part();
            q.x = p.x + dx * 0.6f; q.y = p.y + EYE - 0.25f; q.z = p.z + dz * 0.6f;
            float sp = blower ? 9 : 12;
            q.vx = (dx + MathUtils.random(-0.3f, 0.3f)) * sp; q.vy = (dy + MathUtils.random(-0.2f, 0.3f)) * sp; q.vz = (dz + MathUtils.random(-0.3f, 0.3f)) * sp;
            q.life = q.max = blower ? 0.5f : 0.7f;
            q.size = blower ? 0.12f : 0.07f;
            q.grav = blower ? 0 : 3;
            q.col.set(blower ? new Color(0.85f, 0.75f, 0.35f, 0.7f) : new Color(MathUtils.random(0.6f, 1), MathUtils.random(0.3f, 1), MathUtils.random(0.6f, 1), 1));
            q.tex = blower ? "dot" : "star";
            parts.add(q);
        }
    }

    // =================================================================== 3D
    final ArrayList<Decal> decalPool = new ArrayList<>();
    int decalIdx;
    final ArrayList<ModelInstance> dyn = new ArrayList<>();

    Decal decal(TextureRegion tr, float w, float h) {
        Decal d;
        if (decalIdx < decalPool.size()) {
            d = decalPool.get(decalIdx);
            d.setTextureRegion(tr);
            d.setDimensions(w, h);
        } else {
            d = Decal.newDecal(w, h, tr, true);
            decalPool.add(d);
        }
        decalIdx++;
        d.setColor(1, 1, 1, 1);
        d.setRotation(0, 0, 0);
        return d;
    }

    /** billboard around Y, base on the floor */
    void sprite(String key, float x, float y, float z, float height, Color tint) {
        TextureRegion tr = art.region(key);
        if (tr == null) return;
        float w = height * tr.getRegionWidth() / (float) tr.getRegionHeight();
        Decal d = decal(tr, w, height);
        d.setPosition(x, y + height / 2, z);
        float a = MathUtils.atan2(cam.position.x - x, cam.position.z - z) * MathUtils.radDeg;
        d.setRotationY(a);
        float dist = (float) Math.sqrt(dist2(cam.position.x, cam.position.z, x, z));
        float shade = 1 - Math.min(0.55f, dist / 50f);
        if (tint != null) d.setColor(tint.r * shade, tint.g * shade, tint.b * shade, tint.a);
        else d.setColor(shade, shade, shade, 1);
        decals.add(d);
    }

    void flat(String key, float x, float y, float z, float size, Color tint) {
        Decal d = decal(art.region(key), size, size);
        d.setPosition(x, y, z);
        d.setRotationX(90);
        if (tint != null) d.setColor(tint);
        decals.add(d);
    }

    float[] smooth(HashMap<Integer, float[]> map, int id, float x, float y, float z, float dt) {
        float[] s = map.get(id);
        if (s == null || dist2(s[0], s[2], x, z) > 9) { s = new float[]{x, y, z, 0}; map.put(id, s); }
        if (session instanceof Session.Local) { s[0] = x; s[1] = y; s[2] = z; }
        else {
            float k = Math.min(1, dt * 18);
            s[0] += (x - s[0]) * k; s[1] += (y - s[1]) * k; s[2] += (z - s[2]) * k;
        }
        s[3] = time;
        return s;
    }

    // ---- rigged characters
    static class Actor {
        ModelInstance inst;
        com.badlogic.gdx.graphics.g3d.utils.AnimationController ctl;
        Art.CharModel cm;
        String cur;
        float yaw, px, pz, deadT = -1, deathLen;
        boolean seen, once;
    }

    final HashMap<String, Actor> actors = new HashMap<>();
    final ArrayList<Actor> dying = new ArrayList<>();

    Actor actor(String id, Art.CharModel cm, float x, float z) {
        Actor a = actors.get(id);
        if (a == null || a.cm != cm) {
            a = new Actor();
            a.cm = cm;
            a.inst = new ModelInstance(cm.asset.scene.model);
            a.ctl = new com.badlogic.gdx.graphics.g3d.utils.AnimationController(a.inst);
            a.px = x; a.pz = z;
            actors.put(id, a);
        }
        a.seen = true;
        return a;
    }

    /** place an actor, turn it toward where it walks (or faceYaw), and blend to the wanted clip */
    void pose(Actor a, float x, float y, float z, Float faceYaw, String clip, boolean loop, float speed, float dt) {
        float dx = x - a.px, dz = z - a.pz;
        float want = a.yaw;
        if (faceYaw != null) want = faceYaw;
        else if (dx * dx + dz * dz > 0.0004f) want = MathUtils.atan2(dx, dz);
        float d = want - a.yaw;
        while (d > MathUtils.PI) d -= MathUtils.PI2;
        while (d < -MathUtils.PI) d += MathUtils.PI2;
        a.yaw += d * Math.min(1, dt * 10);
        a.px = x; a.pz = z;
        if (clip != null) {
            if (!clip.equals(a.cur)) {
                a.ctl.animate(clip, loop ? -1 : 1, speed, null, 0.2f);
                a.cur = clip;
                a.once = !loop;
            } else if (a.ctl.current != null) a.ctl.current.speed = speed;
            a.ctl.update(dt);
        }
        a.inst.transform.setToTranslation(x, y + a.cm.lift, z).rotate(0, 1, 0, a.yaw * MathUtils.radDeg + a.cm.yaw).scale(a.cm.scale, a.cm.scale, a.cm.scale);
    }

    void draw3D(House h, Player me, float dt) {
        // camera
        Player view = me;
        if (me.state == DEAD) for (Player p : h.players) if (p.state == ALIVE) { view = p; break; }
        float[] vp = smooth(smoothP, view.id, view.x, view.y, view.z, dt);
        float eye = view.state == DOWNED ? 0.55f : EYE;
        boolean moving = in.moveX != 0 || in.moveZ != 0;
        if (moving && view.onGround) bob += dt * (in.sprint ? 13 : 9);
        float bobY = view == me ? MathUtils.sin(bob) * 0.04f : 0;
        shake = Math.max(0, shake - dt * 2.2f);
        float sh = shake * shake * 0.25f;
        float vyaw = view == me ? yaw : view.yaw, vpitch = view == me ? pitch : view.pitch;
        cam.position.set(vp[0] + MathUtils.random(-sh, sh), vp[1] + eye + bobY + MathUtils.random(-sh, sh), vp[2]);
        float cp = MathUtils.cos(vpitch);
        cam.direction.set(MathUtils.sin(vyaw) * cp, MathUtils.sin(vpitch), MathUtils.cos(vyaw) * cp);
        cam.up.set(0, 1, 0);
        if (view.state == DOWNED) cam.up.set(0.25f, 1, 0).nor();
        boolean ads = Gdx.input.isButtonPressed(com.badlogic.gdx.Input.Buttons.RIGHT) && !paused && me.state == ALIVE;
        cam.fieldOfView = MathUtils.lerp(cam.fieldOfView, ads ? save.fov * 0.7f : save.fov, Math.min(1, dt * 12));
        cam.update();

        // models
        dyn.clear();
        for (House.Door d : h.doors) if (!d.open) dyn.add(art.doorInst.get(d.id));
        for (int i = 0; i < h.windows.size(); i++) {
            ModelInstance[] ps = art.planks.get(i);
            for (int k = 0; k < h.windows.get(i).boards; k++) dyn.add(ps[k]);
        }
        for (int i = 0; i < h.fixtures.size(); i++) if (art.fixtureInst.get(i) != null) dyn.add(art.fixtureInst.get(i));
        House.Fixture bs = h.boxSpots.get(h.boxSpot);
        for (ModelInstance m : art.boxSpotMarks) dyn.add(m);
        if (h.boxState != 3) {
            float rattle = h.boxState == 1 ? MathUtils.sin(time * 40) * 4 : 0;
            float hop = h.boxState == 1 ? Math.abs(MathUtils.sin(time * 14)) * 0.08f : 0;
            art.boxInst.transform.setToTranslation(bs.x, hop, bs.z).rotate(0, 1, 0, 90 + rattle).scale(1.7f, 1.7f, 1.7f);
            dyn.add(art.boxInst);
        }
        decalIdx = 0;
        for (int i = 0; i < 3; i++) {
            House.Stash st = h.stashes[i];
            float k = art.stashScale[i] * (0.35f + 0.65f * Math.max(0, st.amount) / 100f);
            art.stashInst.get(i).transform.setToTranslation(st.x, art.stashBaseY[i], st.z).scale(k, k, k);
            if (st.amount > 0) dyn.add(art.stashInst.get(i));
            Color rc = new Color(Art.STASH_COLORS[i]); rc.a = 0.55f + 0.25f * MathUtils.sin(time * 3 + i);
            flat("ring", st.x, art.stashBaseY[i] + 0.012f, st.z, 1.1f, rc);
        }

        // enemies: rigged model if assets/models/<key>.glb exists, cartoon sprite otherwise
        for (Actor a : actors.values()) a.seen = false;
        for (Enemy e : h.enemies) {
            float[] s = smooth(smoothE, e.id, e.x, e.y, e.z, dt);
            String key;
            switch (e.type) {
                case E_SUGAR: key = "sugar"; break;
                case E_GRABBER: key = "grabber"; break;
                case E_BRUTE: key = "brute"; break;
                case E_GARY: key = "gary"; break;
                case E_BIGBLUE: key = "bigblue"; break;
                default: key = "goon";
            }
            Art.CharModel cm = art.charModel(key, E_HEIGHT[e.type]);
            if (cm != null) {
                Actor a = actor("e" + e.id, cm, s[0], s[2]);
                Player near = null;
                float nd = 99;
                for (Player p : h.players) {
                    if (p.state != ALIVE) continue;
                    float d = (float) Math.sqrt(dist2(p.x, p.z, s[0], s[2]));
                    if (d < nd) { nd = d; near = p; }
                }
                float moved = (float) Math.sqrt(dist2(a.px, a.pz, s[0], s[2])) / Math.max(dt, 1e-4f);
                Float faceYaw = null;
                String clip;
                if (e.state == ES_WINDOW) {
                    faceYaw = MathUtils.atan2(House.W / 2f - s[0], House.H / 2f - s[2]);
                    clip = cm.clip("attack", "punch", "hit", "idle");
                } else if (e.state == ES_CLIMB) clip = cm.clip("climb", "jump", "walk");
                else if (e.stun > 0) clip = cm.clip("stun", "hit", "idle");
                else if (e.chargeT > 0) clip = cm.clip("charge", "run", "walk");
                else if (near != null && nd < REACH + E_RADIUS[e.type] + 0.3f && moved < 1f) {
                    faceYaw = MathUtils.atan2(near.x - s[0], near.z - s[2]);
                    clip = cm.clip("attack", "punch", "idle");
                } else if (moved > 2.6f) clip = cm.clip("run", "walk");
                else if (moved > 0.25f) clip = cm.clip("walk", "run");
                else clip = cm.clip("idle", "walk");
                float animSpeed = clip != null && clip.toLowerCase().contains("walk") && moved > 0.25f ? MathUtils.clamp(moved / 1.5f, 0.6f, 2.2f) : 1;
                pose(a, s[0], s[1], s[2], faceYaw, clip, true, animSpeed, dt);
                dyn.add(a.inst);
            } else {
                int frame = e.stun > 0 ? 0 : (int) ((time * (e.type == E_SUGAR ? 8 : 4) + e.id * 0.37f) % 2);
                Color tint = null;
                if (e.hurtT > 0) tint = new Color(1, 0.45f, 0.45f, 1);
                else if (e.chargeT > 0) tint = new Color(1, 0.6f, 0.6f, 1);
                else if (e.stun > 0) tint = new Color(1, 1, 0.6f, 1);
                sprite(key + frame, s[0], s[1], s[2], E_HEIGHT[e.type], tint);
            }
            if (e.carrying >= 0) sprite("dot", s[0], s[1] + E_HEIGHT[e.type] + 0.1f, s[2], 0.45f, Art.STASH_COLORS[e.carrying]);
            if (e.stun > 0) sprite("star", s[0] + MathUtils.sin(time * 8) * 0.3f, s[1] + E_HEIGHT[e.type] + 0.1f, s[2] + MathUtils.cos(time * 8) * 0.3f, 0.25f, Color.YELLOW);
            if ((e.type == E_BIGBLUE || e.type == E_GARY) && e.maxHp > 0) {
                // boss hp bar as two decals
                float f = Math.max(0, e.hp / e.maxHp);
                Decal bg = decal(art.region("dot"), 1.6f, 0.12f);
                bg.setTextureRegion(new TextureRegion(art.white));
                bg.setPosition(s[0], s[1] + E_HEIGHT[e.type] + 0.35f, s[2]);
                bg.setRotationY(MathUtils.atan2(cam.position.x - s[0], cam.position.z - s[2]) * MathUtils.radDeg);
                bg.setColor(0, 0, 0, 0.8f);
                decals.add(bg);
                Decal fg = decal(new TextureRegion(art.white), 1.56f * f, 0.08f);
                fg.setPosition(s[0], s[1] + E_HEIGHT[e.type] + 0.35f, s[2]);
                fg.setRotationY(MathUtils.atan2(cam.position.x - s[0], cam.position.z - s[2]) * MathUtils.radDeg);
                fg.translate(new Vector3(cam.direction).scl(-0.01f));
                fg.setColor(e.type == E_BIGBLUE ? 0.3f : 0.9f, 0.4f, e.type == E_BIGBLUE ? 1f : 0.2f, 1);
                decals.add(fg);
            }
        }
        // drop stale smoothing entries
        if ((int) (time * 2) % 10 == 0) smoothE.values().removeIf(v -> time - v[3] > 2);
        for (Player p : h.players) {
            if (p == view) continue;
            float[] s = smooth(smoothP, p.id, p.x, p.y, p.z, dt);
            if (p.state == DEAD) continue;
            int frame = (int) (time * 4 + p.id) % 2;
            Art.CharModel pcm = art.charModel(Art.CHAR_KEYS[p.chr], 1.8f);
            if (pcm != null) {
                Actor a = actor("p" + p.id, pcm, s[0], s[2]);
                float moved = (float) Math.sqrt(dist2(a.px, a.pz, s[0], s[2])) / Math.max(dt, 1e-4f);
                if (p.state == DOWNED) pose(a, s[0], 0, s[2], p.yaw, pcm.clip("downed", "death", "die", "idle"), false, 1, dt);
                else pose(a, s[0], s[1], s[2], p.yaw, moved > 5 ? pcm.clip("run", "walk") : moved > 0.3f ? pcm.clip("walk", "run") : pcm.clip("idle", "walk"), true, 1, dt);
                dyn.add(a.inst);
                if (p.state == DOWNED) sprite("ring", s[0], 0.05f + MathUtils.sin(time * 4) * 0.05f, s[2], 0.4f, RED);
                continue;
            }
            if (p.state == DOWNED) {
                Decal d = decal(art.region(Art.CHAR_KEYS[p.chr] + "0"), 0.8f, 1.6f);
                d.setPosition(s[0], 0.25f, s[2]);
                d.setRotationX(80);
                d.setColor(1, 0.6f, 0.6f, 1);
                decals.add(d);
                sprite("ring", s[0], 0.05f + MathUtils.sin(time * 4) * 0.05f, s[2], 0.4f, RED);
            } else sprite(Art.CHAR_KEYS[p.chr] + frame, s[0], s[1], s[2], 1.8f, null);
        }
        // enemies that vanished this frame play their death clip, then sink into the floor
        for (java.util.Iterator<java.util.Map.Entry<String, Actor>> it = actors.entrySet().iterator(); it.hasNext(); ) {
            java.util.Map.Entry<String, Actor> en = it.next();
            Actor a = en.getValue();
            if (a.seen) continue;
            it.remove();
            String death = a.cm.clip("death", "die", "dying");
            if (en.getKey().startsWith("e") && death != null && dying.size() < 24) {
                a.deadT = 0;
                a.ctl.setAnimation(death, 1, 1, null);
                a.deathLen = a.cm.duration(death);
                dying.add(a);
            }
        }
        for (int i = dying.size() - 1; i >= 0; i--) {
            Actor a = dying.get(i);
            a.deadT += dt;
            if (a.deadT < a.deathLen - 0.03f) a.ctl.update(dt);
            float sink = Math.max(0, a.deadT - 2.5f) * 0.8f;
            if (a.deadT > 3.6f) { dying.remove(i); continue; }
            a.inst.transform.setToTranslation(a.px, a.cm.lift - sink, a.pz).rotate(0, 1, 0, a.yaw * MathUtils.radDeg + a.cm.yaw).scale(a.cm.scale, a.cm.scale, a.cm.scale);
            dyn.add(a.inst);
        }
        mb.begin(cam);
        if (cache != null) mb.render(cache, env);
        mb.render(dyn, env);
        mb.end();

        for (Yuri y : h.yuris) sprite("yuri" + ((int) (time * 10) % 2), y.x, 0, y.z, 0.55f, null);
        for (Turret t : h.turrets) sprite("turret", t.x, 0, t.z, 1.0f, t.t < 3 && (int) (time * 6) % 2 == 0 ? new Color(1, 0.5f, 0.5f, 1) : null);
        for (Proj p : h.projs) {
            String k = p.kind == 0 ? "potato" : p.kind == 1 ? "turkey" : "loaf";
            float sz = p.kind == 2 ? 0.45f : 0.35f;
            if (p.kind == 2 && p.landed) {
                float pulse = 1 + MathUtils.sin(time * (8 + p.t * 3)) * 0.12f;
                sprite(k, p.x, 0.05f, p.z, sz * pulse, p.t > 4.5f ? new Color(1, 0.6f, 0.4f, 1) : null);
            } else sprite(k, p.x, p.y - sz / 2, p.z, sz, null);
        }
        for (Pickup pk : h.pickups) {
            float blink = pk.t < 5 && (int) (time * 8) % 2 == 0 ? 0.3f : 1;
            sprite("pu" + pk.type, pk.x, 0.5f + MathUtils.sin(time * 3) * 0.12f, pk.z, 0.8f, new Color(1, 1, 1, blink));
            sprite("dot", pk.x, 0.02f, pk.z, 0.25f, new Color(1, 1, 0.6f, 0.4f));
        }
        for (Trap t : h.traps) flat(t.type == 0 ? "lego" : "mousetrap", t.x, 0.03f, t.z, t.type == 0 ? 3f : 0.9f, null);
        // box weapon offer
        if (h.boxState == 1 || h.boxState == 2) {
            int w = h.boxState == 1 ? BOX_POOL[(int) (time * 12) % BOX_POOL.length] : h.boxWeapon;
            float rise = h.boxState == 1 ? Math.min(1, (3.2f - h.boxT) / 2f) : 1;
            sprite("star", bs.x, 0.8f + rise * 0.7f, bs.z, 0.7f, Art.WEAPON_COLORS[Math.max(0, w)]);
        }
        if (h.boxState == 3) sprite("bigblue" + ((int) (time * 4) % 2), bs.x, (5 - h.boxT) * 1.5f, bs.z, 1.6f, new Color(1, 1, 1, Math.max(0, h.boxT / 5)));
        // perk machine glow halos + oven
        for (House.Fixture f : h.fixtures) {
            if (f.type == FX_PERK) sprite("dot", f.x, 2.0f, f.z, 0.5f + MathUtils.sin(time * 3 + f.param) * 0.05f, Art.PERK_COLORS[f.param]);
            if (f.type == FX_OVEN) sprite("loaf", f.x, 1.25f, f.z, 0.35f, null);
        }
        // particles
        for (int i = parts.size() - 1; i >= 0; i--) {
            Part p = parts.get(i);
            p.life -= dt;
            if (p.life <= 0) { parts.remove(i); continue; }
            p.vy -= p.grav * dt;
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt;
            if (p.y < 0.02f) { p.y = 0.02f; p.vy *= -0.3f; p.vx *= 0.6f; p.vz *= 0.6f; }
            Color c = new Color(p.col);
            c.a *= Math.min(1, p.life / p.max * 2);
            sprite(p.tex, p.x, p.y, p.z, p.size, c);
        }
        Gdx.gl.glDepthMask(true);
        decals.flush();
    }

    // =================================================================== HUD
    void hud(House h, Player me, float dt) {
        beginUI();
        float W = ui.getWorldWidth(), H = ui.getWorldHeight();
        hurtFlash = Math.max(0, hurtFlash - dt * 1.8f);
        hitMarker = Math.max(0, hitMarker - dt);
        recoil = Math.max(0, recoil - dt * 6);
        meleeAnim = Math.max(0, meleeAnim - dt * 2.5f);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // damage vignette
        float low = me.state == ALIVE ? 1 - me.hp / me.maxHp : 0.6f;
        float vig = Math.max(hurtFlash * 0.6f, low * 0.55f);
        if (me.state == DOWNED) vig = 0.5f + MathUtils.sin(time * 4) * 0.1f;
        if (vig > 0.01f) {
            Color r0 = new Color(0.8f, 0, 0, vig), r1 = new Color(0.8f, 0, 0, 0);
            float e = 180;
            shapes.rect(0, 0, W, e, r0, r0, r1, r1);
            shapes.rect(0, H - e, W, e, r1, r1, r0, r0);
            shapes.rect(0, 0, e, H, r0, r1, r1, r0);
            shapes.rect(W - e, 0, e, H, r1, r0, r0, r1);
        }
        if (me.state == ALIVE && h.phase == PLAYING) viewmodel(me, W, H, dt);
        // crosshair
        if (me.state == ALIVE) {
            float sp = 8 + recoil * 10 + (in.moveX != 0 || in.moveZ != 0 ? 5 : 0);
            shapes.setColor(0, 0, 0, 0.8f);
            shapes.rect(W / 2 - 1.5f, H / 2 + sp - 1, 3, 12); shapes.rect(W / 2 - 1.5f, H / 2 - sp - 11, 3, 12);
            shapes.rect(W / 2 + sp - 1, H / 2 - 1.5f, 12, 3); shapes.rect(W / 2 - sp - 11, H / 2 - 1.5f, 12, 3);
            shapes.setColor(1, 1, 1, 0.95f);
            shapes.rect(W / 2 - 0.5f, H / 2 + sp, 1, 10); shapes.rect(W / 2 - 0.5f, H / 2 - sp - 10, 1, 10);
            shapes.rect(W / 2 + sp, H / 2 - 0.5f, 10, 1); shapes.rect(W / 2 - sp - 10, H / 2 - 0.5f, 10, 1);
            if (hitMarker > 0) {
                shapes.setColor(1, hitMarker > 0.25f ? 0.8f : 1, hitMarker > 0.25f ? 0.2f : 1, Math.min(1, hitMarker * 5));
                for (int k = 0; k < 4; k++) {
                    float a = 45 + k * 90;
                    shapes.rectLine(W / 2 + MathUtils.cosDeg(a) * 7, H / 2 + MathUtils.sinDeg(a) * 7, W / 2 + MathUtils.cosDeg(a) * 16, H / 2 + MathUtils.sinDeg(a) * 16, 3);
                }
            }
        }
        shapes.end();

        // minimap
        minimap(h, me, W - 210, H - 150, 5);

        // round counter
        qText(f110, "" + Math.max(1, h.round), 34, H - 22, new Color(0.85f, 0.12f, 0.1f, 1), Align.left);
        gl.setText(f110, "" + Math.max(1, h.round));
        float rw = gl.width;
        qText(f18, h.breakT > 0 ? "Next round in " + (int) Math.ceil(h.breakT) : h.enemiesLeft() + " left", 44 + rw, H - 52, Color.WHITE, Align.left);
        qText(f18, DIFF_NAMES[h.difficulty] + (h.mutators != 0 ? " + mods" : ""), 44 + rw, H - 78, new Color(1, 1, 1, 0.6f), Align.left);
        // timers
        float ty = H - 150;
        if (h.instaT > 0) { qText(f18, "GRANDMA'S SLIPPER " + (int) Math.ceil(h.instaT), W / 2, ty, new Color(1, 0.5f, 0.5f, 1), Align.center); ty -= 24; }
        if (h.doubleT > 0) { qText(f18, "BLACK FRIDAY x2 " + (int) Math.ceil(h.doubleT), W / 2, ty, GOLD, Align.center); }

        // stash meters under minimap
        for (int i = 0; i < 3; i++) {
            float x = W - 210, y = H - 212 - i * 28, w = 185;
            House.Stash st = h.stashes[i];
            boolean locked = !h.roomOpen[st.room];
            qRect(x - 2, y - 2, w + 4, 22, INK);
            qRect(x, y, w * st.amount / 100f, 18, locked ? new Color(0.4f, 0.4f, 0.4f, 1) : Art.STASH_COLORS[i]);
            qText(f18, (i == 2 ? "Bread" : STASH_NAMES[i]) + (locked ? " (locked)" : ""), x + 6, y + 16, Color.WHITE, Align.left);
        }
        // teammates
        float ty2 = H / 2 + 90;
        for (Player p : h.players) {
            if (p.id == me.id) continue;
            qImg(new TextureRegion(art.faces[p.chr]), 18, ty2 - 30, 40, 40, p.state == ALIVE ? null : new Color(1, 0.4f, 0.4f, 1));
            qRect(64, ty2 - 26, 120, 8, INK);
            qRect(64, ty2 - 26, 120 * Math.max(0, p.hp / p.maxHp), 8, p.state == ALIVE ? new Color(0.3f, 0.9f, 0.4f, 1) : RED);
            String st = p.state == DOWNED ? "DOWN " + (int) p.bleed + "s" : p.state == DEAD ? "dead" : p.points + "";
            qText(f18, p.name + "  " + st, 64, ty2, Color.WHITE, Align.left);
            ty2 -= 54;
        }
        // bottom-left: portrait, health, points, power, perks
        float px = 24, py = 24;
        qRect(px - 4, py - 4, 118, 118, Art.CHAR_COLORS[me.chr]);
        qImg(new TextureRegion(art.faces[me.chr]), px, py, 110, 110, me.state == ALIVE ? null : new Color(1, 0.4f, 0.4f, 1));
        qRect(px + 124, py + 6, 244, 24, INK);
        qRect(px + 126, py + 8, 240 * Math.max(0, me.hp / me.maxHp), 20, me.hp > me.maxHp * 0.35f ? new Color(0.3f, 0.9f, 0.4f, 1) : RED);
        qText(f18, (int) me.hp + " / " + (int) me.maxHp, px + 246, py + 25, Color.WHITE, Align.center);
        // power
        float pf = 1 - Math.max(0, me.powerCd) / POWER_CD[me.chr];
        boolean ready = me.powerCd <= 0;
        qRect(px + 124, py + 38, 244, 20, INK);
        qRect(px + 126, py + 40, 240 * pf, 16, ready ? (time % 0.6f < 0.3f ? GOLD : Color.WHITE) : Art.CHAR_COLORS[me.chr]);
        qText(f18, "Q  " + POWER_NAMES[me.chr] + (ready ? "  READY" : ""), px + 130, py + 82, ready ? GOLD : Color.WHITE, Align.left);
        qText(f46, "" + me.points, px + 124, py + 150, GOLD, Align.left);
        // perks
        int k = 0;
        for (int i = 0; i < 5; i++)
            if (me.has(i)) {
                qRect(px + k * 42 - 2, py + 168, 40, 40, INK);
                qRect(px + k * 42, py + 170, 36, 36, Art.PERK_COLORS[i]);
                qText(f18, PERK_NAMES[i].substring(0, 1), px + k * 42 + 18, py + 196, Color.WHITE, Align.center);
                k++;
            }
        // popups (points etc)
        for (int i = popups.size() - 1; i >= 0; i--) {
            Popup p = popups.get(i);
            p.t += dt;
            if (p.t > 1.2f) { popups.remove(i); continue; }
            Color c = new Color(p.col); c.a = 1 - p.t / 1.2f;
            qText(f26, p.text, px + 290 + p.dx, py + 140 + p.t * 60 + (popups.size() - i) * 4, c, Align.left);
        }
        // bottom-right: weapon + ammo
        if (me.state == ALIVE) {
            int w = me.weapon();
            if (w >= 0) {
                String name = (me.upg[me.cur] ? "Baked " : "") + W_NAME[w];
                qText(f26, name, W - 30, 120, me.upg[me.cur] ? GOLD : Color.WHITE, Align.right);
                qText(f46, me.mag[me.cur] + "", W - 150, 72, me.mag[me.cur] == 0 ? RED : Color.WHITE, Align.right);
                qText(f26, "/ " + me.res[me.cur], W - 30, 64, Color.WHITE, Align.right);
                if (me.reloadT > 0) qText(f26, "RELOADING", W / 2, H / 2 - 60, Color.WHITE, Align.center);
                else if (me.mag[me.cur] == 0 && me.res[me.cur] == 0) qText(f26, "NO AMMO  (buy at the wall, or swap)", W / 2, H / 2 - 60, RED, Align.center);
                else if (me.mag[me.cur] <= magOf(w, me.upg[me.cur]) / 4) qText(f18, "R to reload", W / 2, H / 2 - 60, GOLD, Align.center);
                // other slots
                int si = 0;
                for (int s = 0; s < me.slots(); s++) {
                    if (s == me.cur || me.weapons[s] < 0) continue;
                    qText(f18, (s + 1) + "  " + W_NAME[me.weapons[s]], W - 30, 160 + si * 24, new Color(1, 1, 1, 0.6f), Align.right);
                    si++;
                }
            }
            qText(f18, "Traps  T: Lego (" + LEGO_COST + ")   G: Mousetrap (" + MOUSE_COST + ")", W - 30, 22, new Color(1, 1, 1, 0.5f), Align.right);
        }
        // prompt
        String prompt = prompt(h, me);
        if (prompt != null) {
            gl.setText(f26, prompt);
            qRect(W / 2 - gl.width / 2 - 16, H / 2 - 150, gl.width + 32, 46, new Color(0, 0, 0, 0.6f));
            qText(f26, prompt, W / 2, H / 2 - 116, Color.WHITE, Align.center);
        }
        if (me.state == DOWNED && h.phase == PLAYING) {
            qText(f46, "DOWN", W / 2, H / 2 + 120, RED, Align.center);
            qText(f26, me.selfReviveT > 0 ? "Herb Tea kicking in..." : "Bleeding out: " + (int) me.bleed + "s   (a teammate holds E on you)", W / 2, H / 2 + 60, Color.WHITE, Align.center);
            if (me.reviveProg > 0) { qRect(W / 2 - 150, H / 2, 300, 16, INK); qRect(W / 2 - 148, H / 2 + 2, 296 * me.reviveProg, 12, new Color(0.3f, 0.9f, 0.4f, 1)); }
        }
        if (me.state == DEAD && h.phase == PLAYING) qText(f46, "SPECTATING - back next round", W / 2, H / 2 + 120, Color.WHITE, Align.center);
        // banners
        float by = H - 210;
        for (int i = banners.size() - 1; i >= 0; i--) {
            Banner b = banners.get(i);
            b.t += dt;
            if (b.t > b.max) { banners.remove(i); continue; }
            float a = Math.min(1, Math.min(b.t * 5, (b.max - b.t) * 3));
            float pop = Interp(Math.min(1, b.t * 4));
            Color c = new Color(b.col); c.a = a;
            BitmapFont f = b.text.length() > 22 ? f46 : f64;
            f.getData().setScale(1);
            gl.setText(f, b.text);
            float fit = Math.min(1, (W - 520) / gl.width);
            f.getData().setScale(pop * fit);
            qText(f, b.text, W / 2, by, c, Align.center);
            if (b.sub != null) qText(f18, b.sub, W / 2, by - (f == f64 ? 70 : 54), new Color(1, 1, 1, a), Align.center);
            by -= 110;
        }
        // feed
        for (int i = feed.size() - 1; i >= 0; i--) {
            feedT.set(i, feedT.get(i) - dt);
            if (feedT.get(i) <= 0) { feed.remove(i); feedT.remove(i); }
        }
        for (int i = 0; i < feed.size(); i++) qText(f18, feed.get(i), 24, 290 + (feed.size() - i) * 24, new Color(1, 1, 1, Math.min(1, feedT.get(i))), Align.left);
        if (showScores) scoreboard(h, W, H, false);
        // flush with fonts scaled for banners -> reset after
        flushUI();
        f64.getData().setScale(1);
        f46.getData().setScale(1);
    }

    String prompt(House h, Player me) {
        if (me.state != ALIVE || h.phase != PLAYING) return null;
        for (Player q : h.players)
            if (q != me && q.state == DOWNED && dist2(me.x, me.z, q.x, q.z) < 1.8f * 1.8f) return "Hold E to revive " + q.name;
        Object t = h.interactTarget(me);
        if (t instanceof House.Door) {
            House.Door d = (House.Door) t;
            return "E: open the " + ROOM_NAMES[d.room] + "  [" + d.cost + "]";
        }
        if (t instanceof House.Fixture) {
            House.Fixture f = (House.Fixture) t;
            switch (f.type) {
                case FX_WALL: {
                    int slot = -1;
                    for (int i = 0; i < 3; i++) if (me.weapons[i] == f.param) slot = i;
                    if (slot >= 0) return "E: ammo for " + W_NAME[f.param] + "  [" + (me.upg[slot] ? 4500 : Math.max(150, f.cost / 2)) + "]";
                    return "E: buy " + W_NAME[f.param] + "  [" + f.cost + "]";
                }
                case FX_PERK:
                    if (me.has(f.param)) return PERK_NAMES[f.param] + " (you have it)";
                    return "E: " + PERK_NAMES[f.param] + " - " + PERK_DESC[f.param] + "  [" + f.cost + "]";
                case FX_OVEN:
                    if (me.weapon() >= 0 && me.upg[me.cur]) return "Already baked";
                    return "E: bake your " + W_NAME[Math.max(0, me.weapon())] + " in Molly's Oven  [" + OVEN_COST + "]";
                case FX_BOX:
                    if (h.boxState == 0) return "E: Mystery Box  [" + BOX_COST + "]";
                    if (h.boxState == 2 && h.boxFor == me.id) return "E: take the " + W_NAME[Math.max(0, h.boxWeapon)];
                    return null;
            }
        }
        House.Window w = h.nearWindow(me);
        if (w != null && w.boards < BOARDS) return "Hold E to board up the window";
        return null;
    }

    void minimap(House h, Player me, float x0, float y0, float s) {
        float mw = W * s, mh = House.H * s;
        float top = y0 + mh;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0, 0, 0, 0.6f);
        shapes.rect(x0 - 4, y0 - 4, mw + 8, mh + 8);
        for (int z = 0; z < House.H; z++)
            for (int x = 0; x < House.W; x++) {
                int c = h.cell[x + z * House.W];
                int r = h.roomOf[x + z * House.W];
                if (c == C_FLOOR) {
                    if (r >= 0 && !h.roomOpen[r]) shapes.setColor(0.18f, 0.18f, 0.22f, 0.9f);
                    else shapes.setColor(0.55f, 0.55f, 0.6f, 0.9f);
                } else if (c == C_DOOR) shapes.setColor(0.6f, 0.4f, 0.2f, 1);
                else if (c == C_WINDOW) {
                    House.Window w = h.windowAt(x, z);
                    float f = w.boards / (float) BOARDS;
                    shapes.setColor(1 - f, f, 0.2f, 1);
                } else continue;
                shapes.rect(x0 + x * s, top - (z + 1) * s, s, s);
            }
        for (int i = 0; i < 3; i++) { shapes.setColor(Art.STASH_COLORS[i]); shapes.circle(x0 + h.stashes[i].x * s, top - h.stashes[i].z * s, 3.5f); }
        House.Fixture b = h.boxSpots.get(h.boxSpot);
        shapes.setColor(0.3f, 0.5f, 1, 1); shapes.rect(x0 + b.x * s - 3, top - b.z * s - 3, 6, 6);
        for (House.Fixture f : h.fixtures) {
            if (f.type == FX_PERK) { shapes.setColor(Art.PERK_COLORS[f.param]); shapes.rect(x0 + f.x * s - 2, top - f.z * s - 2, 4, 4); }
            if (f.type == FX_OVEN) { shapes.setColor(1, 0.5f, 0, 1); shapes.rect(x0 + f.x * s - 3, top - f.z * s - 3, 6, 6); }
        }
        for (Enemy e : h.enemies) {
            if (e.state == ES_OUTSIDE && (e.x < 0 || e.z < 0 || e.x > House.W || e.z > House.H)) continue;
            shapes.setColor(e.type == E_BIGBLUE ? new Color(0.3f, 0.5f, 1, 1) : e.type == E_GARY ? new Color(0.8f, 0.5f, 0.2f, 1) : RED);
            shapes.circle(x0 + e.x * s, top - e.z * s, e.type >= E_BRUTE ? 3 : 2);
        }
        for (Player p : h.players) {
            if (p.state == DEAD) continue;
            shapes.setColor(p.state == DOWNED ? RED : Art.CHAR_COLORS[p.chr]);
            shapes.circle(x0 + p.x * s, top - p.z * s, 3.5f);
        }
        // my view cone
        shapes.setColor(1, 1, 1, 0.9f);
        float mx = x0 + me.x * s, my = top - me.z * s;
        shapes.rectLine(mx, my, mx + MathUtils.sin(yaw) * 12, my - MathUtils.cos(yaw) * 12, 2);
        shapes.end();
        qText(f18, h.roomAt(me.x, me.z) >= 0 ? ROOM_NAMES[h.roomAt(me.x, me.z)] : "", x0 + mw / 2, y0 - 10, Color.WHITE, Align.center);
    }

    // ---- 2D Doom-style viewmodel
    void viewmodel(Player me, float W, float H, float dt) {
        int w = me.weapon();
        boolean moving = in.moveX != 0 || in.moveZ != 0;
        float bx = moving ? MathUtils.sin(bob * 0.5f) * 16 : MathUtils.sin(time * 1.5f) * 3;
        float by = moving ? Math.abs(MathUtils.cos(bob * 0.5f)) * 12 : MathUtils.sin(time * 2) * 3;
        float rl = me.reloadT > 0 ? Math.min(1, Math.min(me.reloadT, 0.4f) * 2.5f) : 0;
        float x = W * 0.66f + bx, y = -30 - by - recoil * 30 - rl * 160;
        float kick = recoil * 6;
        Color sleeve = Art.CHAR_COLORS[me.chr];
        Color skin = new Color(0.98f, 0.82f, 0.68f, 1);
        boolean baked = me.upg[me.cur];
        if (meleeAnim > 0) {
            float a = (1 - meleeAnim) * 140 - 40;
            orect(W * 0.5f + 60, 40, 30, 330, new Color(1f, 0.4f, 0.75f, 1), 30 - a);
            return;
        }
        // arm
        orect(x + 150, y, 90, 160, sleeve, 18);
        shapes.setColor(INK); shapes.circle(x + 160, y + 170, 42);
        shapes.setColor(skin); shapes.circle(x + 160, y + 170, 36);
        Color c = Art.WEAPON_COLORS[Math.max(0, w)];
        Color ink = INK;
        switch (w) {
            case 0: // slingshot
                orect(x + 140, y + 150, 26, 140, new Color(0.55f, 0.35f, 0.15f, 1), 0);
                orect(x + 104, y + 260, 22, 100, new Color(0.55f, 0.35f, 0.15f, 1), 22);
                orect(x + 180, y + 260, 22, 100, new Color(0.55f, 0.35f, 0.15f, 1), -22);
                shapes.setColor(0.9f, 0.2f, 0.2f, 1);
                shapes.rectLine(x + 100, y + 350, x + 150, y + 300 - kick * 3, 6);
                shapes.rectLine(x + 214, y + 350, x + 150, y + 300 - kick * 3, 6);
                break;
            case 1: // nerf
                orect(x + 40, y + 150, 260, 80, c, 8);
                orect(x + 10, y + 200, 90, 40, new Color(0.15f, 0.4f, 1, 1), 8);
                orect(x + 180, y + 110, 40, 70, new Color(1, 0.85f, 0.2f, 1), 0);
                orect(x - 20, y + 210, 60, 26, new Color(0.15f, 0.4f, 1, 1), 8);
                break;
            case 2: // soaker
                orect(x + 30, y + 150, 280, 70, new Color(1, 0.5f, 0.1f, 1), 6);
                shapes.setColor(ink); shapes.circle(x + 210, y + 260, 66);
                shapes.setColor(c); shapes.circle(x + 210, y + 260, 60);
                shapes.setColor(0.6f, 0.85f, 1, 1); shapes.circle(x + 190, y + 280, 22);
                orect(x - 10, y + 190, 70, 30, new Color(1, 0.85f, 0.2f, 1), 6);
                break;
            case 3: // paintball
                orect(x + 30, y + 150, 280, 66, c, 4);
                shapes.setColor(ink); shapes.circle(x + 190, y + 250, 50);
                shapes.setColor(0.2f, 0.2f, 0.25f, 1); shapes.circle(x + 190, y + 250, 44);
                for (int i = 0; i < 4; i++) { shapes.setColor(i % 2 == 0 ? Color.YELLOW : Color.MAGENTA); shapes.circle(x + 172 + i * 12, y + 252, 9); }
                orect(x - 30, y + 186, 80, 22, new Color(0.3f, 0.3f, 0.32f, 1), 4);
                break;
            case 4: // leaf blower
                orect(x + 120, y + 130, 180, 150, c, 0);
                orect(x - 60, y + 230, 220, 50, new Color(0.25f, 0.25f, 0.27f, 1), 14);
                shapes.setColor(0.2f, 0.2f, 0.2f, 1); shapes.circle(x + 210, y + 205, 36);
                break;
            case 5: // potato cannon
                orect(x - 20, y + 200, 330, 60, new Color(0.88f, 0.88f, 0.9f, 1), 12);
                orect(x + 200, y + 160, 120, 110, new Color(0.8f, 0.8f, 0.85f, 1), 12);
                shapes.setColor(0.65f, 0.48f, 0.3f, 1); shapes.circle(x + 10, y + 252, 20);
                break;
            case 6: // turkey launcher
                orect(x - 10, y + 190, 320, 80, new Color(0.25f, 0.45f, 0.25f, 1), 10);
                shapes.setColor(ink); shapes.circle(x + 20, y + 260, 42);
                shapes.setColor(c); shapes.circle(x + 20, y + 260, 36);
                break;
            case 7: // bug zapper
                orect(x + 140, y + 130, 30, 170, new Color(0.2f, 0.2f, 0.25f, 1), 10);
                shapes.setColor(ink); shapes.ellipse(x + 50, y + 270, 200, 150);
                shapes.setColor(0.15f, 0.3f, 0.5f, 1); shapes.ellipse(x + 58, y + 278, 184, 134);
                shapes.setColor(0.4f, 1, 1, 0.6f + MathUtils.sin(time * 30) * 0.3f);
                for (int i = 0; i < 6; i++) { shapes.rectLine(x + 70 + i * 30, y + 285, x + 70 + i * 30, y + 405, 2); shapes.rectLine(x + 62, y + 300 + i * 20, x + 238, y + 300 + i * 20, 2); }
                break;
            case 8: // glitter cannon
                orect(x + 40, y + 160, 240, 90, c, 6);
                shapes.setColor(ink); shapes.triangle(x - 40, y + 290, x - 40, y + 140, x + 80, y + 215);
                shapes.setColor(1, 0.7f, 0.95f, 1); shapes.triangle(x - 32, y + 280, x - 32, y + 150, x + 70, y + 215);
                for (int i = 0; i < 8; i++) { shapes.setColor(MathUtils.random(), MathUtils.random(), 1, 1); shapes.circle(x + 60 + i * 26, y + 200 + MathUtils.sin(time * 9 + i) * 20, 4); }
                break;
        }
        if (baked) { // crust glow
            shapes.setColor(1, 0.75f, 0.3f, 0.25f + MathUtils.sin(time * 4) * 0.1f);
            shapes.circle(x + 160, y + 220, 150);
        }
        if (recoil > 0.7f && W_KIND[Math.max(0, w)] != CONE) { // muzzle pop
            shapes.setColor(1, 0.95f, 0.5f, recoil);
            shapes.circle(x + (w == 0 ? 150 : -10), y + (w == 0 ? 330 : 230), 30 * recoil);
        }
    }

    void orect(float x, float y, float w, float h, Color c, float deg) {
        shapes.setColor(INK);
        shapes.rect(x - 5, y - 5, w / 2 + 5, h / 2 + 5, w + 10, h + 10, 1, 1, deg);
        shapes.setColor(c);
        shapes.rect(x, y, w / 2, h / 2, w, h, 1, 1, deg);
        shapes.setColor(Math.min(1, c.r + 0.15f), Math.min(1, c.g + 0.15f), Math.min(1, c.b + 0.15f), c.a);
        shapes.rect(x, y + h * 0.65f, w / 2, h / 2 - h * 0.65f, w, h * 0.3f, 1, 1, deg);
    }

    void scoreboard(House h, float W, float H, boolean over) {
        float pw = 820, ph = 90 + h.players.size() * 56;
        float x = W / 2 - pw / 2, y = over ? H / 2 - ph / 2 - 40 : H / 2 - ph / 2;
        panel(x, y, pw, ph);
        String[] cols = {"Player", "Points", "Kills", "Heads", "Downs", "Revives"};
        float[] cx = {x + 80, x + 380, x + 490, x + 590, x + 690, x + 790};
        for (int i = 0; i < cols.length; i++) qText(f18, cols[i], cx[i], y + ph - 24, GOLD, i == 0 ? Align.left : Align.right);
        for (int i = 0; i < h.players.size(); i++) {
            Player p = h.players.get(i);
            float ry = y + ph - 70 - i * 56;
            qImg(new TextureRegion(art.faces[p.chr]), x + 20, ry - 30, 44, 44, null);
            String[] v = {p.name + (p.bot ? " (bot)" : ""), "" + p.points, "" + p.kills, "" + p.headshots, "" + p.downs, "" + p.revives};
            for (int k = 0; k < v.length; k++) qText(f26, v[k], cx[k], ry, k == 0 ? Art.CHAR_COLORS[p.chr] : Color.WHITE, k == 0 ? Align.left : Align.right);
        }
    }

    void pauseMenu(House h, Session s) {
        Gdx.input.setCursorCatched(false);
        beginUI();
        float W = ui.getWorldWidth(), H = ui.getWorldHeight();
        qRect(0, 0, W, H, DIM);
        panel(W / 2 - 200, H / 2 - 170, 400, 340);
        qText(f46, "Paused", W / 2, H / 2 + 140, Color.WHITE, Align.center);
        if (s instanceof Session.Remote) qText(f18, "(the game keeps going online)", W / 2, H / 2 + 86, GOLD, Align.center);
        if (button("Resume", W / 2 - 150, H / 2 + 0, 300, 56)) paused = false;
        if (button("Settings", W / 2 - 150, H / 2 - 68, 300, 56)) { settingsBack = Scr.GAME; scr = Scr.SETTINGS; }
        if (button("Leave Game", W / 2 - 150, H / 2 - 136, 300, 56)) leaveGame();
        flushUI();
    }

    void overScreen(House h, Session s) {
        Gdx.input.setCursorCatched(false);
        beginUI();
        float W = ui.getWorldWidth(), H = ui.getWorldHeight();
        qRect(0, 0, W, H, new Color(0.1f, 0, 0, Math.min(0.75f, phaseT)));
        String why = h.overReason >= 0 && h.overReason < 3 ? "Gary's family stole all the " + STASH_NAMES[h.overReason] + "." : "Everyone went down.";
        qText(f110, "GAME OVER", W / 2, H - 60, RED, Align.center);
        qText(f26, why + "  You survived " + h.round + " round" + (h.round == 1 ? "" : "s") + ".", W / 2, H - 190, Color.WHITE, Align.center);
        qText(f18, h.round >= 10 ? "Big Blue says you can come to the next family reunion." : h.round >= 5 ? "Juice is proud. He still won't eat the candy." : "Molly is not happy about this.", W / 2, H - 226, GOLD, Align.center);
        scoreboard(h, W, H, true);
        if (s.isLeader()) { if (button("Play Again", W / 2 - 310, 50, 300, 60)) s.cmd(Net.CMD_RESTART, 0); }
        else qText(f18, "Waiting for the host to restart...", W / 2 - 160, 86, Color.WHITE, Align.center);
        if (button("Main Menu", W / 2 + 10, 50, 300, 60)) leaveGame();
        flushUI();
    }

    @Override
    public void dispose() {
        if (session != null) session.close();
        save.save();
        art.dispose();
        sfx.dispose();
        batch.dispose();
        shapes.dispose();
        mb.dispose();
        if (cache != null) cache.dispose();
        decals.dispose();
    }
}
