package com.saedarm.bigblue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and best scores in libGDX Preferences. */
public class Save {
    final Preferences p;
    public float sfx, musicVol, sens, fov;
    public boolean music, fullscreen, showFps, intro, invertY;
    public String name, server;
    public int chr, difficulty, mutators, bestRound, bestKills;

    public Save() {
        p = Gdx.app.getPreferences("bigblues-revenge");
        sfx = p.getFloat("sfx", 0.8f);
        musicVol = p.getFloat("musicVol", 0.45f);
        music = p.getBoolean("music", true);
        sens = p.getFloat("sens", 1f);
        fov = p.getFloat("fov", 80);
        fullscreen = p.getBoolean("fullscreen", false);
        showFps = p.getBoolean("showFps", false);
        intro = p.getBoolean("intro", true);
        invertY = p.getBoolean("invertY", false);
        name = p.getString("name", "Sam");
        server = p.getString("server", "bigblues-revenge-sam.fly.dev:7777");
        chr = p.getInteger("chr", 0);
        difficulty = p.getInteger("difficulty", 1);
        mutators = p.getInteger("mutators", 0);
        bestRound = p.getInteger("bestRound", 0);
        bestKills = p.getInteger("bestKills", 0);
    }

    public void save() {
        p.putFloat("sfx", sfx); p.putFloat("musicVol", musicVol); p.putBoolean("music", music);
        p.putFloat("sens", sens); p.putFloat("fov", fov); p.putBoolean("fullscreen", fullscreen);
        p.putBoolean("showFps", showFps); p.putBoolean("intro", intro); p.putBoolean("invertY", invertY);
        p.putString("name", name); p.putString("server", server); p.putInteger("chr", chr);
        p.putInteger("difficulty", difficulty); p.putInteger("mutators", mutators);
        p.putInteger("bestRound", bestRound); p.putInteger("bestKills", bestKills);
        p.flush();
    }
}
