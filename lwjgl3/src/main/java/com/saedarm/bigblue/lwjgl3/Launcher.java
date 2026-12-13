package com.saedarm.bigblue.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.saedarm.bigblue.BigBlue;
import com.saedarm.bigblue.Server;

/**
 * Flags: --solo (straight into a game), --autoplay (a bot drives you), --char N (0 Sam, 1 Jack, 2 Juice, 3 Molly),
 * --shot file.png seconds (screenshot then exit), --server [port] (headless server from the desktop jar).
 */
public class Launcher {
    public static void main(String[] args) throws Exception {
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--server")) {
                Server.main(i + 1 < args.length ? new String[]{args[i + 1]} : new String[0]);
                return;
            }
        }
        BigBlue game = new BigBlue();
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo": game.argSolo = true; break;
                case "--setup": game.argSetup = true; break;
                case "--autoplay": game.argAutoplay = true; break;
                case "--char": game.argChar = Integer.parseInt(args[++i]); break;
                case "--shot": game.shotFile = args[++i]; game.shotTime = Float.parseFloat(args[++i]); break;
            }
        }
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Big Blue's Revenge");
        c.setWindowedMode(1280, 720);
        c.useVsync(true);
        c.setForegroundFPS(144);
        c.setBackBufferConfig(8, 8, 8, 8, 24, 0, 4);
        c.setWindowIcon();
        new Lwjgl3Application(game, c);
    }
}
