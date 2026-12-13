package com.saedarm.bigblue;

/** Scratch check for the online path: run with gradlew core:nettest */
public class NetTest {
    public static void main(String[] args) throws Exception {
        Net.Host host = new Net.Host(7791);
        Session.Remote a = new Session.Remote("127.0.0.1:7791", "Sam", 0, null);
        Thread.sleep(400);
        Session.Remote b = new Session.Remote("127.0.0.1:7791", "Jack", 1, null);
        Thread.sleep(600);
        check("A welcomed", a.myId() >= 0);
        check("B welcomed", b.myId() >= 0);
        check("A leads", a.isLeader());
        check("B does not lead", !b.isLeader());
        b.cmd(Net.CMD_ADD_BOT, 0); // ignored: not leader
        a.cmd(Net.CMD_ADD_BOT, 0);
        b.cmd(Net.CMD_CHAR, 2);
        a.cmd(Net.CMD_DIFF, 2);
        Thread.sleep(400);
        synchronized (a.house()) {
            check("3 seats", a.house().players.size() == 3);
            check("B is Juice", a.house().find(b.myId()).chr == House.JUICE);
            check("difficulty Hard", a.house().difficulty == 2);
        }
        a.cmd(Net.CMD_START, 0);
        Thread.sleep(400);
        synchronized (a.house()) { check("intro phase", a.house().phase == House.INTRO); }
        Session.Remote c = new Session.Remote("127.0.0.1:7791", "Late", 0, null);
        Thread.sleep(500);
        check("late join rejected: " + c.status(), !c.ok() && c.status().contains("progress"));
        // skip the intro
        for (int i = 0; i < 10; i++) {
            House.Input in = new House.Input();
            in.presses = House.P_SKIP;
            a.sendInput(in); b.sendInput(in);
            a.update(1 / 30f); b.update(1 / 30f);
            Thread.sleep(30);
        }
        Thread.sleep(400);
        synchronized (b.house()) { check("playing", b.house().phase == House.PLAYING && b.house().round == 1); }
        // walk forward as A and see position change on B's copy
        float z0;
        synchronized (b.house()) { z0 = b.house().find(a.myId()).z; }
        for (int i = 0; i < 40; i++) {
            House.Input in = new House.Input();
            in.moveZ = 1; in.yaw = 0;
            a.sendInput(in); a.update(1 / 30f);
            Thread.sleep(16);
        }
        Thread.sleep(300);
        synchronized (b.house()) { check("A moved (seen by B)", Math.abs(b.house().find(a.myId()).z - z0) > 0.5f); }
        int bid = b.myId();
        b.close();
        Thread.sleep(500);
        synchronized (a.house()) { check("B replaced by bot", a.house().find(bid) != null && a.house().find(bid).bot); }
        a.close();
        host.stop();
        System.out.println("NET TEST DONE");
        System.exit(0);
    }

    static void check(String what, boolean ok) {
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
    }
}
