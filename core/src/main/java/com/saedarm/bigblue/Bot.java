package com.saedarm.bigblue;

import java.util.Random;

import static com.saedarm.bigblue.House.*;

/** Fills a Player's Input the same way a human would. skill 0..1 controls aim and decisions. */
public class Bot {
    public final int pid;
    public float skill;
    final Random rng;
    float think, aimErrYaw, aimErrPitch, wpX = -1, wpZ, pathT;
    float goalX = -1, goalZ;
    Object shopTarget;
    int usePulse;
    boolean holdUse;
    float trapCd = 10;

    public Bot(int pid, float skill, long seed) {
        this.pid = pid;
        this.skill = skill;
        rng = new Random(seed);
    }

    public void update(House h) {
        Player p = h.find(pid);
        if (p == null) return;
        Input in = p.in;
        in.fire = false; in.use = false; in.sprint = false; in.moveX = 0; in.moveZ = 0;
        if (h.phase == INTRO) { in.presses |= P_SKIP; return; }
        if (h.phase != PLAYING || p.state != ALIVE) return;
        think -= DT; pathT -= DT; trapCd -= DT;

        // ---------------- target selection
        Enemy target = null;
        float best = 1e9f;
        for (Enemy e : h.enemies) {
            if (e.state == ES_OUTSIDE) continue;
            float d = dist2(p.x, p.z, e.x, e.z);
            if (d > 28 * 28) continue;
            float score = d;
            if (e.carrying >= 0) score *= 0.25f;
            if (e.type == E_BIGBLUE || e.type == E_GARY) score *= 0.7f;
            if (score < best && h.los(p.x, p.z, e.x, e.z)) { best = score; target = e; }
        }
        // ---------------- aim
        float wantYaw = in.yaw, wantPitch = 0;
        if (think <= 0) {
            think = 0.25f;
            float err = (1 - skill) * 0.25f;
            aimErrYaw = (rng.nextFloat() - 0.5f) * err;
            aimErrPitch = (rng.nextFloat() - 0.5f) * err * 0.6f;
        }
        float tdist = 99;
        if (target != null) {
            float dx = target.x - p.x, dz = target.z - p.z;
            float ty = target.y + E_HEIGHT[target.type] * (skill > 0.7f ? 0.82f : 0.6f) - (p.y + EYE);
            float horiz = (float) Math.sqrt(dx * dx + dz * dz);
            tdist = horiz;
            wantYaw = (float) Math.atan2(dx, dz) + aimErrYaw;
            wantPitch = (float) Math.atan2(ty, horiz) + aimErrPitch;
        }
        float turn = (3 + skill * 9) * DT;
        float dy = angDiff(wantYaw, in.yaw);
        in.yaw += Math.max(-turn, Math.min(turn, dy));
        in.pitch += Math.max(-turn, Math.min(turn, wantPitch - in.pitch));
        int w = p.weapon();
        if (target != null && Math.abs(dy) < 0.12f && p.mag[p.cur] > 0) {
            boolean inRange = W_KIND[w] != CONE || tdist < W_RANGE[w];
            if (W_KIND[w] == PROJ && tdist < 3.5f) inRange = false;
            if (inRange) in.fire = true;
        }
        if (p.mag[p.cur] == 0 || (target == null && p.mag[p.cur] < magOf(w, p.upg[p.cur]) / 2)) in.presses |= P_RELOAD;
        // swap to a better weapon if current is empty
        if (p.mag[p.cur] == 0 && p.res[p.cur] == 0) in.presses |= P_SWAP;
        if (target != null && tdist < 1.4f && (p.mag[p.cur] == 0 || p.reloadT > 0)) in.presses |= P_MELEE;

        // ---------------- power
        int nearCount = 0;
        for (Enemy e : h.enemies) if (e.state == ES_INSIDE && dist2(p.x, p.z, e.x, e.z) < 8 * 8) nearCount++;
        if (p.powerCd <= 0) {
            boolean use = nearCount >= 3;
            if (p.chr == JUICE) {
                use = p.hp < p.maxHp * 0.4f;
                for (Player q : h.players) if (q.state == DOWNED && dist2(p.x, p.z, q.x, q.z) < 11 * 11) use = true;
            }
            if (use) in.presses |= P_POWER;
        }
        if (trapCd <= 0 && nearCount >= 4 && p.points > 2000 && h.traps.size() < 4) { in.presses |= P_TRAP1; trapCd = 25; }

        // ---------------- movement goal
        float gx = -1, gz = 0;
        boolean wantUse = false;
        Player downed = null;
        for (Player q : h.players) if (q.state == DOWNED && (downed == null || dist2(p.x, p.z, q.x, q.z) < dist2(p.x, p.z, downed.x, downed.z))) downed = q;
        Enemy close = null;
        float closeR = p.hp < p.maxHp * 0.6f ? 4.5f : 2.8f;
        for (Enemy e : h.enemies) if (e.state != ES_OUTSIDE && dist2(p.x, p.z, e.x, e.z) < closeR * closeR) close = e;
        if (downed != null && (close == null || skill < 0.3f)) {
            gx = downed.x; gz = downed.z;
            if (dist2(p.x, p.z, downed.x, downed.z) < 1.5f * 1.5f) { wantUse = true; gx = -1; }
        } else if (close != null && W_KIND[w] != CONE) {
            // back away from the closest enemy
            float dx = p.x - close.x, dz = p.z - close.z, d = (float) Math.sqrt(dx * dx + dz * dz) + 1e-3f;
            gx = p.x + dx / d * 3; gz = p.z + dz / d * 3;
            if (h.cellAt(gx, gz) != C_FLOOR || !walkable(h, gx, gz)) { gx = p.x - dz / d * 3; gz = p.z + dx / d * 3; }
            wpX = -1;
            moveDirect(p, in, gx, gz);
            in.use = holdUse;
            return;
        } else {
            Pickup pk = null;
            for (Pickup q : h.pickups) if (dist2(p.x, p.z, q.x, q.z) < 14 * 14) pk = q;
            if (pk != null) { gx = pk.x; gz = pk.z; }
            else {
                boolean calm = target == null || tdist > 9;
                if (calm) {
                    Object shop = pickShop(h, p);
                    if (shop != null) {
                        float[] pos = posOf(shop);
                        if (dist2(p.x, p.z, pos[0], pos[1]) < 1.6f * 1.6f) {
                            if (h.interactTarget(p) == shop && usePulse <= 0) { in.presses |= P_USE; usePulse = 20; }
                        } else { gx = pos[0]; gz = pos[1]; }
                    } else {
                        Window win = worstWindow(h, p);
                        if (win != null) {
                            if (dist2(p.x, p.z, win.inX, win.inZ) < 1.4f * 1.4f) wantUse = true;
                            else { gx = win.inX; gz = win.inZ; }
                        } else {
                            gx = 18.5f; gz = 18.5f;
                            if (dist2(p.x, p.z, gx, gz) < 4) gx = -1;
                        }
                    }
                } else {
                    Window win = h.nearWindow(p);
                    if (win != null && win.boards < BOARDS && tdist > 5 && p.hp > p.maxHp * 0.7f) wantUse = true;
                }
            }
        }
        if (usePulse > 0) usePulse--;
        in.use = wantUse;
        if (gx >= 0) {
            if (pathT <= 0 || wpX < 0 || dist2(p.x, p.z, wpX, wpZ) < 0.25f) {
                pathT = 0.25f;
                float[] wp = h.pathStep(p.x, p.z, gx, gz);
                if (wp != null) { wpX = wp[0]; wpZ = wp[1]; } else { wpX = gx; wpZ = gz; }
            }
            moveDirect(p, in, wpX, wpZ);
            if (target == null && dist2(p.x, p.z, gx, gz) > 25) in.sprint = true;
            if (target == null) {
                // look where we walk
                float dx = wpX - p.x, dz = wpZ - p.z;
                if (dx * dx + dz * dz > 0.01f) {
                    float d = angDiff((float) Math.atan2(dx, dz), in.yaw);
                    in.yaw += Math.max(-turn, Math.min(turn, d));
                }
            }
        }
    }

    boolean walkable(House h, float x, float z) { return h.walk((int) Math.floor(x), (int) Math.floor(z)); }

    void moveDirect(Player p, Input in, float tx, float tz) {
        float dx = tx - p.x, dz = tz - p.z, d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d < 0.05f) return;
        dx /= d; dz /= d;
        float s = (float) Math.sin(in.yaw), c = (float) Math.cos(in.yaw);
        in.moveZ = dx * s + dz * c;
        in.moveX = -dx * c + dz * s;
    }

    float[] posOf(Object o) {
        if (o instanceof Door) return new float[]{((Door) o).x, ((Door) o).z};
        Fixture f = (Fixture) o;
        return new float[]{f.x, f.z};
    }

    Window worstWindow(House h, Player p) {
        Window best = null;
        float bs = 1e9f;
        for (Window w : h.windows) {
            if (!h.roomOpen[w.room] || w.boards >= BOARDS) continue;
            boolean busy = false;
            for (Enemy e : h.enemies) if ((e.state == ES_WINDOW || e.state == ES_CLIMB) && h.windows.get(e.window) == w) busy = true;
            if (busy) continue;
            float s = dist2(p.x, p.z, w.inX, w.inZ) * (1 + w.boards);
            if (s < bs) { bs = s; best = w; }
        }
        if (best != null && bs > 400) return null;
        return best;
    }

    Object pickShop(House h, Player p) {
        int pts = p.points;
        // weapons first
        boolean onlySling = p.weapons[1] < 0 && p.weapons[0] == 0;
        if (h.boxState == 2 && h.boxFor == p.id) return h.boxSpots.get(h.boxSpot);
        for (Fixture f : h.fixtures) {
            if (!h.roomOpen[f.room]) continue;
            if (f.type == FX_WALL && onlySling && f.param > 0 && pts >= f.cost) return f;
        }
        for (Fixture f : h.fixtures) {
            if (!h.roomOpen[f.room]) continue;
            if (f.type == FX_PERK && !p.has(f.param) && pts >= f.cost + 600 && (f.param == PK_CHIA || f.param == PK_TEA || f.param == PK_BREW || skill > 0.9f)) return f;
        }
        for (Door d : h.doors) {
            if (d.open) continue;
            boolean reachable = false;
            for (int[] c : d.cells)
                for (int k = 0; k < 4; k++) if (h.walk(c[0] + DX8[k], c[1] + DZ8[k])) reachable = true;
            if (reachable && pts >= d.cost + 900 && h.round >= 2) return d;
        }
        Fixture box = h.boxSpots.get(h.boxSpot);
        boolean hasBoxGun = false;
        for (int wpn : p.weapons) if (wpn >= 5) hasBoxGun = true;
        if (h.roomOpen[box.room] && h.boxState == 0 && pts >= 2200 && !hasBoxGun) return box;
        for (Fixture f : h.fixtures)
            if (f.type == FX_OVEN && h.roomOpen[f.room] && !p.upg[p.cur] && pts >= OVEN_COST + 1500 && p.weapon() > 0) return f;
        // ammo top-up
        for (Fixture f : h.fixtures) {
            if (!h.roomOpen[f.room] || f.type != FX_WALL) continue;
            for (int s = 0; s < 3; s++)
                if (p.weapons[s] == f.param && !p.upg[s] && p.res[s] < W_RES[f.param] / 4 && pts >= f.cost / 2 + 300) return f;
        }
        return null;
    }

    static float angDiff(float a, float b) {
        float d = a - b;
        while (d > Math.PI) d -= Math.PI * 2;
        while (d < -Math.PI) d += Math.PI * 2;
        return d;
    }
}
