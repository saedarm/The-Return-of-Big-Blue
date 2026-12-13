package com.saedarm.bigblue;

import java.util.ArrayList;

/** Headless balance run: bots play full games, prints how far they get. */
public class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 40;
        run("idle solo (never shoots)", runs, 1, 1, -1f);
        run("solo bot skill 0.5", runs, 1, 1, 0.5f);
        run("solo bot skill 0.9", runs, 1, 1, 0.9f);
        run("4 bots skill 0.8", runs / 2, 4, 1, 0.8f);
        run("4 bots skill 0.8, Hard", runs / 2, 4, 2, 0.8f);
        run("solo bot 0.9, Easy", runs, 1, 0, 0.9f);
    }

    static void run(String label, int runs, int n, int diff, float skill) {
        long t0 = System.currentTimeMillis();
        int[] reasons = new int[5];
        float rounds = 0, kills = 0, minutes = 0, doors = 0;
        int best = 0;
        for (int r = 0; r < runs; r++) {
            House h = new House(1000 + r);
            h.difficulty = diff;
            ArrayList<Bot> bots = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                House.Player p = h.addPlayer("Bot" + i, i % 4, true);
                if (skill >= 0) bots.add(new Bot(p.id, skill, r * 31 + i));
            }
            h.start();
            int ticks = 0, cap = 60 * 60 * 90;
            while (h.phase != House.OVER && ticks < cap) {
                for (Bot b : bots) b.update(h);
                if (skill < 0) h.players.get(0).in.presses |= House.P_SKIP;
                h.step();
                h.events.clear();
                ticks++;
            }
            reasons[h.phase == House.OVER ? h.overReason : 4]++;
            rounds += h.round; kills += h.totalKills; minutes += ticks / 3600f;
            for (House.Door d : h.doors) if (d.open) doors++;
            best = Math.max(best, h.round);
        }
        System.out.printf("%-30s avg round %5.1f  best %3d  kills %6.0f  doors %.1f  min %5.1f  | lost: candy %d herbs %d bread %d wiped %d timeout %d  (%d ms)%n",
                label, rounds / runs, best, kills / runs, doors / runs, minutes / runs,
                reasons[0], reasons[1], reasons[2], reasons[3], reasons[4], System.currentTimeMillis() - t0);
    }
}
