package com.saedarm.bigblue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;

/** Loads every wav in sfx/, plays with distance falloff + pan, throttles repeats, survives no audio device. */
public class Sfx implements Disposable {
    final HashMap<String, Sound> sounds = new HashMap<>();
    final HashMap<String, Long> last = new HashMap<>();
    final HashMap<String, Music> music = new HashMap<>();
    public float volume = 0.8f, musicVolume = 0.5f;
    public boolean musicOn = true;
    String want = null;
    Music playing;
    float fade = 1;
    public float lx, lz, lyaw;

    static final String[] NAMES = {"ominous", "sling", "nerf", "soaker", "paintball", "blower", "potato", "turkey", "zap", "glitter", "reload",
            "empty", "melee", "hit", "headshot", "kill", "groan1", "groan2", "groan3", "sugar", "boss", "charge", "gary", "hurt",
            "downed", "revive", "jump", "dead", "board_break", "board_fix", "door", "buy", "nomoney", "perk", "oven", "box_open",
            "box_result", "box_move", "explode", "pu_spawn", "pu_grab", "round_start", "round_end", "loot_stolen", "loot_escaped",
            "loot_returned", "gameover", "robot", "turret", "claw", "yuri", "heal", "loaf", "loaf_boom", "trap_place", "trap_snap",
            "lego", "click", "type", "slam", "whoosh", "honk", "knock", "engine"};

    public Sfx() {
        for (String n : NAMES) {
            try {
                FileHandle f = find("sfx/" + n + ".wav");
                if (f != null) sounds.put(n, Gdx.audio.newSound(f));
            } catch (Throwable ignored) {}
        }
        for (String n : new String[]{"menu", "game", "intro"}) {
            try {
                FileHandle f = find("music/" + n + ".wav");
                if (f != null) { Music m = Gdx.audio.newMusic(f); m.setLooping(true); music.put(n, m); }
            } catch (Throwable ignored) {}
        }
    }

    static FileHandle find(String path) {
        FileHandle f = Gdx.files.internal(path);
        if (f.exists()) return f;
        f = Gdx.files.local("assets/" + path);
        return f.exists() ? f : null;
    }

    public void play(String n) { play(n, 1, 0, 1); }

    public void play(String n, float vol, float pan, float pitch) {
        Sound s = sounds.get(n);
        if (s == null || volume <= 0) return;
        long now = System.currentTimeMillis();
        Long l = last.get(n);
        if (l != null && now - l < 40) return;
        last.put(n, now);
        try { s.play(Math.min(1, vol * volume), pitch, Math.max(-1, Math.min(1, pan))); } catch (Throwable ignored) {}
    }

    /** positional: falloff over ~30 m and stereo pan from the listener's yaw */
    public void at(String n, float x, float z, float vol) {
        float dx = x - lx, dz = z - lz;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        float v = vol / (1 + d * d * 0.012f);
        if (v < 0.02f) return;
        // listener right vector = (-cos yaw, sin yaw)
        float pan = d < 0.5f ? 0 : (dx * -(float) Math.cos(lyaw) + dz * (float) Math.sin(lyaw)) / d;
        play(n, v, pan * 0.8f, 0.95f + (float) Math.random() * 0.1f);
    }

    // ---- voice lines: voice/<id>.ogg|.wav|.mp3, loaded the first time they're needed, silent if missing
    final HashMap<String, Sound> voices = new HashMap<>();
    public float voiceVolume = 1f;

    public boolean voice(String id) {
        if (!voices.containsKey(id)) {
            Sound snd = null;
            for (String ext : new String[]{".ogg", ".wav", ".mp3"}) {
                try {
                    FileHandle f = find("voice/" + id + ext);
                    if (f != null) { snd = Gdx.audio.newSound(f); break; }
                } catch (Throwable ignored) {}
            }
            voices.put(id, snd);
        }
        Sound snd = voices.get(id);
        if (snd == null) return false;
        try { snd.play(Math.min(1, voiceVolume * Math.max(volume, 0.6f))); } catch (Throwable ignored) {}
        return true;
    }

    public void music(String n) { want = n; }

    public void update(float dt) {
        Music target = musicOn && want != null ? music.get(want) : null;
        try {
            if (playing != target) {
                fade -= dt * 1.5f;
                if (playing == null || fade <= 0) {
                    if (playing != null) playing.stop();
                    playing = target;
                    fade = 0;
                    if (playing != null) { playing.setVolume(0); playing.play(); }
                } else playing.setVolume(musicVolume * Math.max(0, fade));
            } else if (playing != null) {
                fade = Math.min(1, fade + dt * 1.5f);
                playing.setVolume(musicVolume * fade);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        for (Music m : music.values()) m.dispose();
        for (Sound v : voices.values()) if (v != null) v.dispose();
    }
}
