package com.saedarm.bigblue;

import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.HashMap;

/** What the screen talks to: either rules running in-process or a socket to a host. */
public abstract class Session {
    public abstract House house();
    public abstract int myId();
    public abstract boolean isLeader();
    public abstract void sendInput(House.Input in);
    public abstract void cmd(int cmd, int arg);
    /** advance; local sessions step the rules here */
    public abstract void update(float dt);
    public abstract String status();
    public abstract boolean ok();
    public void close() {}
    public Object lock() { return house(); }

    // ================================================================== local
    public static class Local extends Session {
        House h;
        final HashMap<Integer, Bot> bots = new HashMap<>();
        final House.Input pendingIn = new House.Input();
        float acc;
        int me;
        public Bot autopilot;
        long seed;

        public Local(String name, int chr) {
            seed = System.nanoTime();
            h = new House(seed);
            me = h.addPlayer(name, chr, false).id;
        }

        public House house() { return h; }
        public int myId() { return me; }
        public boolean isLeader() { return true; }
        public void sendInput(House.Input in) {
            int pr = pendingIn.presses | in.presses;
            pendingIn.copyFrom(in);
            pendingIn.presses = pr;
        }
        public void cmd(int cmd, int arg) {
            if (cmd == Net.CMD_RESTART) {
                House old = h;
                h = new House(++seed);
                h.difficulty = old.difficulty; h.mutators = old.mutators;
                bots.clear();
                for (House.Player p : old.players) {
                    House.Player np = h.addPlayer(p.name, p.chr, p.bot);
                    if (p.bot) bots.put(np.id, new Bot(np.id, 0.75f, seed + np.id));
                    else me = np.id;
                }
                return;
            }
            Net.applyCommand(h, bots, me, true, cmd, arg, seed);
        }
        public void update(float dt) {
            acc += Math.min(dt, 0.1f);
            while (acc >= House.DT) {
                acc -= House.DT;
                House.Player p = h.find(me);
                if (p != null) {
                    if (autopilot != null) autopilot.update(h);
                    else {
                        int pr = pendingIn.presses;
                        pendingIn.presses = 0;
                        p.in.copyFrom(pendingIn);
                        p.in.presses |= pr;
                    }
                }
                for (Bot b : bots.values()) b.update(h);
                h.step();
            }
        }
        public String status() { return "Offline"; }
        public boolean ok() { return true; }
    }

    // ================================================================== remote
    public static class Remote extends Session {
        final House h = new House(0);
        Socket s;
        DataOutputStream out;
        volatile int me = -1, leader = -1;
        volatile String status = "Connecting...";
        volatile boolean ok = true, welcomed;
        public final Net.Host ownedHost;
        final House.Input pend = new House.Input();
        float sendT;

        public Remote(String address, String name, int chr, Net.Host owned) {
            ownedHost = owned;
            new Thread(() -> run(address, name, chr), "client").start();
        }

        void run(String address, String name, int chr) {
            try {
                String a = address.trim();
                boolean tls = a.contains(".fly.dev");
                if (a.startsWith("tls://")) { tls = true; a = a.substring(6); }
                if (a.startsWith("tcp://")) { tls = false; a = a.substring(6); }
                String host = a;
                int port = 7777;
                int colon = a.lastIndexOf(':');
                if (colon > 0) { host = a.substring(0, colon); port = Integer.parseInt(a.substring(colon + 1)); }
                if (tls) {
                    s = SSLSocketFactory.getDefault().createSocket();
                    s.connect(new InetSocketAddress(host, port), 8000);
                } else {
                    s = new Socket();
                    s.connect(new InetSocketAddress(host, port), 8000);
                }
                s.setTcpNoDelay(true);
                out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
                DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                Net.writeFrame(out, Net.HELLO, Net.payload(o -> { o.writeInt(House.PROTOCOL); o.writeUTF(name); o.writeByte(chr); }));
                status = "Waiting for host...";
                while (ok) {
                    int len = in.readInt();
                    if (len <= 0 || len > 1 << 22) throw new IOException("bad frame");
                    byte type = in.readByte();
                    byte[] p = new byte[len - 1];
                    in.readFully(p);
                    DataInputStream d = new DataInputStream(new ByteArrayInputStream(p));
                    if (type == Net.WELCOME) { me = d.readByte(); welcomed = true; status = "Connected"; }
                    else if (type == Net.REJECT) { status = d.readUTF(); ok = false; }
                    else if (type == Net.SNAP) {
                        synchronized (h) {
                            leader = d.readByte();
                            h.read(d);
                            h.readEvents(d);
                            while (h.events.size() > 400) h.events.remove(0);
                        }
                    }
                }
            } catch (Exception e) {
                if (ok) status = "Disconnected: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                ok = false;
            }
        }

        public House house() { return h; }
        public int myId() { return me; }
        public boolean isLeader() { return me >= 0 && me == leader; }
        public boolean ok() { return ok; }
        public String status() { return status; }

        public void sendInput(House.Input in) {
            int pr = pend.presses | in.presses;
            pend.copyFrom(in);
            pend.presses = pr;
        }

        public void cmd(int cmd, int arg) {
            if (out == null) return;
            try { Net.writeFrame(out, Net.CMD, Net.payload(o -> { o.writeByte(cmd); o.writeInt(arg); })); }
            catch (IOException e) { ok = false; }
        }

        public void update(float dt) {
            sendT -= dt;
            if (out == null || !welcomed || sendT > 0) return;
            sendT = 1 / 60f;
            try {
                final House.Input snap = new House.Input();
                snap.copyFrom(pend);
                snap.presses = pend.presses;
                pend.presses = 0;
                Net.writeFrame(out, Net.INPUT, Net.payload(snap::write));
            } catch (IOException e) { ok = false; status = "Disconnected"; }
        }

        public void close() {
            ok = false;
            try { if (s != null) s.close(); } catch (IOException ignored) {}
            if (ownedHost != null) ownedHost.stop();
        }
    }
}
