package com.saedarm.bigblue;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.LinkedBlockingDeque;

/** Server-authoritative co-op host. 60 Hz rules tick, 30 Hz snapshots. */
public class Net {
    // client -> host
    public static final byte HELLO = 1, INPUT = 2, CMD = 3;
    // host -> client
    public static final byte WELCOME = 10, REJECT = 11, SNAP = 12;
    // commands
    public static final int CMD_START = 1, CMD_ADD_BOT = 2, CMD_KICK_BOT = 3, CMD_DIFF = 4, CMD_MUT = 5, CMD_CHAR = 6, CMD_RESTART = 7;

    public static void writeFrame(DataOutputStream out, byte type, byte[] payload) throws IOException {
        synchronized (out) {
            out.writeInt(payload.length + 1);
            out.writeByte(type);
            out.write(payload);
            out.flush();
        }
    }

    public static byte[] payload(IOConsumer w) {
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(bo);
            w.accept(o);
            o.flush();
            return bo.toByteArray();
        } catch (IOException e) { throw new RuntimeException(e); }
    }

    public interface IOConsumer { void accept(DataOutputStream o) throws IOException; }

    /** Applies a lobby command to a house. Shared by Host and Session.Local. Returns false if not allowed. */
    public static void applyCommand(House h, HashMap<Integer, Bot> bots, int pid, boolean leader, int cmd, int arg, long seed) {
        House.Player me = h.find(pid);
        switch (cmd) {
            case CMD_CHAR:
                if (me != null && h.phase == House.LOBBY && arg >= 0 && arg < 4) me.chr = arg;
                break;
            case CMD_START:
                if (leader && h.phase == House.LOBBY) h.start();
                break;
            case CMD_ADD_BOT:
                if (leader && h.phase == House.LOBBY) {
                    boolean[] used = new boolean[4];
                    for (House.Player p : h.players) used[p.chr] = true;
                    int c = 0;
                    while (c < 3 && used[c]) c++;
                    House.Player b = h.addPlayer("Bot " + House.CHAR_NAMES[c], c, true);
                    if (b != null) bots.put(b.id, new Bot(b.id, 0.75f, seed + b.id));
                }
                break;
            case CMD_KICK_BOT:
                if (leader && h.phase == House.LOBBY)
                    for (int i = h.players.size() - 1; i >= 0; i--)
                        if (h.players.get(i).bot) { bots.remove(h.players.get(i).id); h.players.remove(i); break; }
                break;
            case CMD_DIFF:
                if (leader && h.phase == House.LOBBY && arg >= 0 && arg < 4) h.difficulty = arg;
                break;
            case CMD_MUT:
                if (leader && h.phase == House.LOBBY && arg >= 0 && arg < 8) h.mutators ^= 1 << arg;
                break;
        }
    }

    public static class Host {
        public final int port;
        ServerSocket ss;
        volatile boolean running = true;
        House h;
        final HashMap<Integer, Bot> bots = new HashMap<>();
        final ArrayList<Conn> conns = new ArrayList<>();
        final ArrayList<House.Event> pending = new ArrayList<>();
        long seed = System.nanoTime();
        public volatile String log = "";

        class Conn {
            final Socket s;
            final DataOutputStream out;
            final DataInputStream in;
            final LinkedBlockingDeque<byte[]> q = new LinkedBlockingDeque<>();
            int pid = -1;
            volatile boolean alive = true;
            final House.Input latest = new House.Input();

            Conn(Socket s) throws IOException {
                this.s = s;
                s.setTcpNoDelay(true);
                out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
                in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            }

            void send(byte type, byte[] p) {
                byte[] f = new byte[p.length + 1];
                f[0] = type;
                System.arraycopy(p, 0, f, 1, p.length);
                q.offer(f);
                while (q.size() > 12) q.pollFirst();
            }
        }

        public Host(int port) throws IOException {
            this.port = port;
            ss = new ServerSocket(port);
            h = new House(seed);
            new Thread(this::acceptLoop, "accept").start();
            Thread t = new Thread(this::tickLoop, "tick");
            t.setDaemon(false);
            t.start();
            log("Listening on " + port);
        }

        void log(String s) { log = s; System.out.println("[host] " + s); }

        public void stop() {
            running = false;
            try { ss.close(); } catch (IOException ignored) {}
            synchronized (conns) { for (Conn c : conns) close(c); }
        }

        void acceptLoop() {
            while (running) {
                try {
                    Socket s = ss.accept();
                    Conn c = new Conn(s);
                    new Thread(() -> readLoop(c), "read").start();
                    new Thread(() -> writeLoop(c), "write").start();
                } catch (IOException e) { if (!running) return; }
            }
        }

        void close(Conn c) {
            c.alive = false;
            try { c.s.close(); } catch (IOException ignored) {}
        }

        void writeLoop(Conn c) {
            try {
                while (c.alive) {
                    byte[] f = c.q.pollFirst(500, java.util.concurrent.TimeUnit.MILLISECONDS);
                    if (f == null) continue;
                    synchronized (c.out) {
                        c.out.writeInt(f.length);
                        c.out.write(f);
                        c.out.flush();
                    }
                }
            } catch (Exception e) { close(c); }
        }

        void readLoop(Conn c) {
            try {
                while (c.alive) {
                    int len = c.in.readInt();
                    if (len <= 0 || len > 1 << 16) throw new IOException("bad frame");
                    byte type = c.in.readByte();
                    byte[] p = new byte[len - 1];
                    c.in.readFully(p);
                    DataInputStream d = new DataInputStream(new ByteArrayInputStream(p));
                    if (type == HELLO) hello(c, d);
                    else if (type == INPUT && c.pid >= 0) {
                        synchronized (this) {
                            House.Input tmp = new House.Input();
                            tmp.read(d);
                            int keep = c.latest.presses;
                            c.latest.copyFrom(tmp);
                            c.latest.presses = keep | tmp.presses;
                        }
                    } else if (type == CMD && c.pid >= 0) {
                        int cmd = d.readByte(), arg = d.readInt();
                        synchronized (this) {
                            if (cmd == CMD_RESTART && isLeader(c) && h.phase == House.OVER) restart();
                            else applyCommand(h, bots, c.pid, isLeader(c), cmd, arg, seed);
                        }
                    }
                }
            } catch (IOException e) {
                // fall through
            }
            dropped(c);
        }

        boolean isLeader(Conn c) {
            synchronized (conns) {
                for (Conn o : conns) if (o.alive && o.pid >= 0) return o == c;
            }
            return false;
        }

        public int leaderPid() {
            synchronized (conns) {
                for (Conn o : conns) if (o.alive && o.pid >= 0) return o.pid;
            }
            return -1;
        }

        void hello(Conn c, DataInputStream d) throws IOException {
            int proto = d.readInt();
            String name = d.readUTF();
            int chr = d.readByte();
            String why = null;
            synchronized (this) {
                if (proto != House.PROTOCOL) why = "Version mismatch (server " + House.PROTOCOL + ", you " + proto + ")";
                else if (h.phase != House.LOBBY) why = "Game in progress";
                else if (h.players.size() >= House.MAX_PLAYERS) why = "House is full";
                if (why == null) {
                    House.Player p = h.addPlayer(name.isEmpty() ? "Player" : name.substring(0, Math.min(14, name.length())), Math.max(0, Math.min(3, chr)), false);
                    c.pid = p.id;
                    synchronized (conns) { conns.add(c); }
                    log(name + " joined");
                }
            }
            if (why != null) {
                final String w = why;
                Net.writeFrame(c.out, REJECT, payload(o -> o.writeUTF(w)));
                close(c);
                return;
            }
            final int id = c.pid;
            c.send(WELCOME, payload(o -> o.writeByte(id)));
        }

        void dropped(Conn c) {
            close(c);
            synchronized (this) {
                synchronized (conns) { conns.remove(c); }
                if (c.pid < 0) return;
                House.Player p = h.find(c.pid);
                if (p != null) {
                    if (h.phase == House.LOBBY) h.players.remove(p);
                    else { p.bot = true; p.connected = false; bots.put(p.id, new Bot(p.id, 0.75f, seed + p.id)); }
                    log(p.name + " left");
                }
                boolean anyHuman = false;
                synchronized (conns) { for (Conn o : conns) if (o.alive) anyHuman = true; }
                if (!anyHuman) { h = new House(++seed); bots.clear(); log("Everyone left: reset"); }
            }
        }

        void restart() {
            House old = h;
            h = new House(++seed);
            h.difficulty = old.difficulty;
            h.mutators = old.mutators;
            HashMap<Integer, Bot> nb = new HashMap<>();
            for (House.Player p : old.players) {
                boolean human = false;
                synchronized (conns) { for (Conn c : conns) if (c.pid == p.id && c.alive) human = true; }
                if (!human && !bots.containsKey(p.id)) continue;
                if (!human && !p.connected) continue; // dropped humans leave
                House.Player np = new House.Player();
                np.id = p.id; np.name = p.name; np.chr = p.chr; np.bot = !human;
                h.players.add(np);
                if (!human) nb.put(np.id, new Bot(np.id, 0.75f, seed + np.id));
            }
            bots.clear(); bots.putAll(nb);
        }

        void tickLoop() {
            long next = System.nanoTime();
            long stepNs = (long) (1e9 / 60);
            int tick = 0;
            while (running) {
                long now = System.nanoTime();
                if (now < next) {
                    try { Thread.sleep(Math.max(0, (next - now) / 1_000_000), (int) ((next - now) % 1_000_000)); } catch (InterruptedException ignored) {}
                    continue;
                }
                next += stepNs;
                if (now - next > 250_000_000L) next = now; // fell behind; don't spiral
                byte[] snap = null;
                synchronized (this) {
                    synchronized (conns) {
                        for (Conn c : conns) {
                            House.Player p = h.find(c.pid);
                            if (p == null || p.bot) continue;
                            int pr = c.latest.presses;
                            c.latest.presses = 0;
                            p.in.copyFrom(c.latest);
                            p.in.presses |= pr;
                        }
                    }
                    for (Bot b : bots.values()) b.update(h);
                    h.step();
                    pending.addAll(h.events);
                    h.events.clear();
                    tick++;
                    if (tick % 2 == 0) {
                        final House hh = h;
                        final ArrayList<House.Event> evs = new ArrayList<>(pending);
                        final int leader = leaderPid();
                        pending.clear();
                        snap = payload(o -> { o.writeByte(leader); hh.write(o); hh.writeEvents(o, evs); });
                    }
                }
                if (snap != null) synchronized (conns) { for (Conn c : conns) if (c.alive) c.send(SNAP, snap); }
            }
        }
    }
}
